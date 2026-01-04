package com.study.base.service;

import com.study.base.entity.Order;
import com.study.base.entity.Payment;
import com.study.base.repository.OrderRepository;
import com.study.base.repository.PaymentRepository;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BenchmarkService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final PerformanceMonitor performanceMonitor;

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
}
