package com.study.base.service;

import com.study.base.entity.Order;
import com.study.base.entity.Payment;
import com.study.base.entity.User;
import com.study.base.repository.OrderRepository;
import com.study.base.repository.PaymentRepository;
import com.study.base.repository.UserRepository;
import jakarta.persistence.OptimisticLockException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class BenchmarkService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final PerformanceMonitor performanceMonitor;
    private final TransactionTemplate transactionTemplate;
    private final UserRepository userRepository;

    @Value("${spring.profiles.active:mysql}")
    private String activeProfile;

    @Transactional(readOnly = true)
    public Map<String, Object> benchmarkRecentOrders(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            List<Order> orders = orderRepository.findByStatusOrderByCreatedAtDesc("PAID", pageable);
            return orders.size();
        });
        return createBenchmarkResult("order_paging_paid", result);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> benchmarkHotWindowOrders(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            LocalDateTime since = LocalDateTime.now().minusDays(7);
            List<Order> orders = orderRepository.findByCreatedAtAfterOrderByCreatedAtDesc(since, pageable);
            return orders.size();
        });
        return createBenchmarkResult("order_hot_window", result);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> benchmarkPaymentMetadataSearch(String keyword) {
        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            List<Payment> payments = paymentRepository.findAll();
            long matched = payments.stream()
                    .filter(p -> p.getMetadata() != null && p.getMetadata().values().stream()
                            .anyMatch(val -> val != null && val.toString().contains(keyword)))
                    .count();
            return matched;
        });
        return createBenchmarkResult("payment_metadata_search", result);
    }

    public Map<String, Object> runAll(int limit, String keyword) {
        Map<String, Object> results = new HashMap<>();
        results.put("order_paging_paid", benchmarkRecentOrders(limit));
        results.put("order_hot_window", benchmarkHotWindowOrders(limit));
        results.put("payment_metadata_search", benchmarkPaymentMetadataSearch(keyword));
        ResultExportService.saveBenchmarkResults(results);
        return results;
    }

    /**
     * 낙관락 충돌 시나리오
     */
    public Map<String, Object> benchmarkOptimisticLock() {
        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Order order = createOrderForLockTest();
            int threadCount = 2;
            CountDownLatch startLatch = new CountDownLatch(1);
            ExecutorService executor = Executors.newFixedThreadPool(threadCount);
            List<Future<Boolean>> futures = new ArrayList<>();

            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(updateOrderOptimistically(order.getId(), startLatch, "PAID")));
            }
            startLatch.countDown();

            int success = 0;
            int conflicts = 0;
            for (Future<Boolean> f : futures) {
                try {
                    if (Boolean.TRUE.equals(f.get(5, TimeUnit.SECONDS))) {
                        success++;
                    } else {
                        conflicts++;
                    }
                } catch (Exception e) {
                    conflicts++;
                }
            }
            executor.shutdownNow();
            return Map.of("success", success, "conflicts", conflicts);
        });
        Map<String, Object> out = createBenchmarkResult("optimistic_lock", result);
        out.put("conflicts", ((Map<?, ?>) result.getResult()).get("conflicts"));
        out.put("success", ((Map<?, ?>) result.getResult()).get("success"));
        persistLockResult("optimistic", out);
        return out;
    }

    /**
     * 비관락 시나리오 (PESSIMISTIC_WRITE)
     */
    public Map<String, Object> benchmarkPessimisticLock() {
        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Order order = createOrderForLockTest();
            CountDownLatch startLatch = new CountDownLatch(1);
            ExecutorService executor = Executors.newFixedThreadPool(2);
            List<Future<Long>> futures = new ArrayList<>();

            futures.add(executor.submit(updateOrderWithPessimisticLock(order.getId(), startLatch, 500)));
            futures.add(executor.submit(updateOrderWithPessimisticLock(order.getId(), startLatch, 0)));
            startLatch.countDown();

            List<Long> waits = new ArrayList<>();
            for (Future<Long> f : futures) {
                try {
                    waits.add(f.get(10, TimeUnit.SECONDS));
                } catch (Exception e) {
                    waits.add(-1L);
                }
            }
            executor.shutdownNow();
            return Map.of("waitTimesMs", waits);
        });
        Map<String, Object> out = createBenchmarkResult("pessimistic_lock", result);
        out.put("waitTimesMs", ((Map<?, ?>) result.getResult()).get("waitTimesMs"));
        persistLockResult("pessimistic", out);
        return out;
    }

    private Map<String, Object> createBenchmarkResult(String method, PerformanceResult result) {
        Map<String, Object> benchmark = new HashMap<>();
        benchmark.put("method", method);
        benchmark.put("executionTimeMs", result.getExecutionTime());
        benchmark.put("memoryUsedMB", result.getMemoryUsed());
        benchmark.put("dataSize", result.getDataSize());
        benchmark.put("timestamp", System.currentTimeMillis());
        benchmark.put("queryCount", result.getQueryCount());
        benchmark.put("selectCount", result.getSelectCount());
        benchmark.put("insertCount", result.getInsertCount());
        benchmark.put("updateCount", result.getUpdateCount());
        benchmark.put("deleteCount", result.getDeleteCount());
        return benchmark;
    }

    private Order createOrderForLockTest() {
        User user = userRepository.save(User.builder()
                .externalId(java.util.UUID.randomUUID())
                .email("lock-user-" + java.util.UUID.randomUUID() + "@example.com")
                .status("ACTIVE")
                .createdAt(LocalDateTime.now())
                .build());

        Order order = Order.builder()
                .externalId(java.util.UUID.randomUUID())
                .user(user)
                .status("PENDING")
                .totalAmount(java.math.BigDecimal.valueOf(100))
                .currency("USD")
                .metadata(Map.of("source", "lock-test"))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return orderRepository.save(order);
    }

    private Callable<Boolean> updateOrderOptimistically(Long orderId, CountDownLatch latch, String nextStatus) {
        return () -> {
            latch.await();
            try {
                return transactionTemplate.execute(status -> {
                    Order order = orderRepository.findById(orderId).orElseThrow();
                    order.setStatus(nextStatus);
                    order.setUpdatedAt(LocalDateTime.now());
                    orderRepository.save(order);
                    return Boolean.TRUE;
                });
            } catch (OptimisticLockException e) {
                log.info("Optimistic lock conflict: {}", e.getMessage());
                return Boolean.FALSE;
            }
        };
    }

    private Callable<Long> updateOrderWithPessimisticLock(Long orderId, CountDownLatch latch, long sleepMs) {
        return () -> {
            latch.await();
            long start = System.currentTimeMillis();
            return transactionTemplate.execute(status -> {
                Order order = orderRepository.findByIdForUpdate(orderId).orElseThrow();
                if (sleepMs > 0) {
                    try {
                        Thread.sleep(sleepMs);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                order.setStatus("PAID");
                order.setUpdatedAt(LocalDateTime.now());
                orderRepository.save(order);
                return System.currentTimeMillis() - start;
            });
        };
    }

    private void persistLockResult(String scenario, Map<String, Object> result) {
        try {
            var mapper = new com.fasterxml.jackson.databind.ObjectMapper().writerWithDefaultPrettyPrinter();

            // build/reports/db-comparison
            java.nio.file.Path reportDir = java.nio.file.Paths.get("build", "reports", "db-comparison");
            java.nio.file.Files.createDirectories(reportDir);
            java.nio.file.Path reportFile = reportDir.resolve("lock-" + activeProfile + ".json");

            // benchmark_results/db-comparison
            java.nio.file.Path benchDir = java.nio.file.Paths.get("benchmark_results", "db-comparison");
            java.nio.file.Files.createDirectories(benchDir);
            java.nio.file.Path benchFile = benchDir.resolve("lock-" + activeProfile + ".json");

            for (java.nio.file.Path file : new java.nio.file.Path[]{reportFile, benchFile}) {
                Map<String, Object> existing = new java.util.HashMap<>();
                if (java.nio.file.Files.exists(file)) {
                    try {
                        existing.putAll(new com.fasterxml.jackson.databind.ObjectMapper().readValue(file.toFile(), Map.class));
                    } catch (Exception ignore) {
                        // 기존 파일 파싱 실패 시 덮어씌움
                    }
                }
                existing.put(scenario, result);
                mapper.writeValue(file.toFile(), existing);
                log.info("락 시나리오 결과 저장: {}", file.toAbsolutePath());
            }
        } catch (Exception e) {
            log.error("락 결과 저장 실패", e);
        }
    }
}
