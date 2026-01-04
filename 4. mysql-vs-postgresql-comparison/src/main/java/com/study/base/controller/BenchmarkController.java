package com.study.base.controller;

import com.study.base.service.BenchmarkService;
import com.study.base.service.DataGenerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
@RequestMapping("/api/benchmark")
@RequiredArgsConstructor
@Slf4j
public class BenchmarkController {

    private final BenchmarkService benchmarkService;
    private final DataGenerationService dataGenerationService;

    @PostMapping("/generate-data")
    public Map<String, Object> generateTestData() {
        dataGenerationService.generateLargeDataSet();
        return Map.of(
            "message", "테스트 데이터 생성 완료",
            "users", dataGenerationService.getUserCount(),
            "orders", dataGenerationService.getOrderCount(),
            "payments", dataGenerationService.getPaymentCount()
        );
    }

    @DeleteMapping("/clear-data")
    public Map<String, String> clearTestData() {
        dataGenerationService.clearAllData();
        return Map.of("message", "모든 테스트 데이터 삭제 완료");
    }

    @GetMapping("/orders/paging")
    public Map<String, Object> benchmarkOrderPaging(@RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.benchmarkRecentOrders(limit);
    }

    @GetMapping("/orders/hot-window")
    public Map<String, Object> benchmarkHotWindow(@RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.benchmarkHotWindowOrders(limit);
    }

    @GetMapping("/payments/metadata-search")
    public Map<String, Object> benchmarkPaymentMetadata(@RequestParam(defaultValue = "00") String keyword) {
        return benchmarkService.benchmarkPaymentMetadataSearch(keyword);
    }

    @GetMapping("/run-all")
    public Map<String, Object> runAll(@RequestParam(defaultValue = "100") int limit,
                                      @RequestParam(defaultValue = "00") String keyword) {
        return benchmarkService.runAll(limit, keyword);
    }

    @GetMapping("/locks/optimistic")
    public Map<String, Object> optimisticLock() {
        return benchmarkService.benchmarkOptimisticLock();
    }

    @GetMapping("/locks/pessimistic")
    public Map<String, Object> pessimisticLock() {
        return benchmarkService.benchmarkPessimisticLock();
    }

    @GetMapping("/data-stats")
    public Map<String, Object> getDataStats() {
        return Map.of(
            "users", dataGenerationService.getUserCount(),
            "orders", dataGenerationService.getOrderCount(),
            "payments", dataGenerationService.getPaymentCount()
        );
    }
}
