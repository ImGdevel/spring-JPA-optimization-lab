package com.study.concurrency.controller;

import com.study.concurrency.dto.PostWithCommentsDTO;
import com.study.concurrency.service.BenchmarkService;
import com.study.concurrency.service.DataGenerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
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
            "posts", dataGenerationService.getPostCount(),
            "comments", dataGenerationService.getCommentCount()
        );
    }

    @DeleteMapping("/clear-data")
    public Map<String, String> clearTestData() {
        dataGenerationService.clearAllData();
        return Map.of("message", "모든 테스트 데이터 삭제 완료");
    }

    @GetMapping("/posts/n-plus-one")
    public Map<String, Object> getPostsWithNPlusOneProblem(@RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.benchmarkNPlusOneProblem(limit);
    }

    @GetMapping("/posts/fetch-join")
    public Map<String, Object> getPostsWithFetchJoin(@RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.benchmarkFetchJoin(limit);
    }

    @GetMapping("/posts/entity-graph")
    public Map<String, Object> getPostsWithEntityGraph(@RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.benchmarkEntityGraph(limit);
    }

    @GetMapping("/posts/batch-size")
    public Map<String, Object> getPostsWithBatchSize(@RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.benchmarkBatchSize(limit);
    }

    @GetMapping("/run-all-benchmarks")
    public Map<String, Object> runAllBenchmarks(@RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.runAllBenchmarks(limit);
    }

    @GetMapping("/data-stats")
    public Map<String, Object> getDataStats() {
        return Map.of(
            "users", dataGenerationService.getUserCount(),
            "posts", dataGenerationService.getPostCount(),
            "comments", dataGenerationService.getCommentCount()
        );
    }
}