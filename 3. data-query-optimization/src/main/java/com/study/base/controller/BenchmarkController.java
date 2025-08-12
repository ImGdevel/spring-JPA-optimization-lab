package com.study.base.controller;

import com.study.base.service.BenchmarkService;
import com.study.base.service.DataGenerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/benchmark")
@RequiredArgsConstructor
@Slf4j
public class BenchmarkController {

    private final BenchmarkService benchmarkService;
    private final DataGenerationService dataGenerationService;

    // ===== 데이터 관리 =====

    @PostMapping("/generate-data")
    public Map<String, Object> generateTestData() {
        dataGenerationService.generateLargeDataSet();

        return Map.of(
                "message", "테스트 데이터 생성 완료",
                "users", dataGenerationService.getUserCount(),
                "posts", dataGenerationService.getPostCount(),
                "comments", dataGenerationService.getCommentCount(),
                "postFiles", dataGenerationService.getPostFileCount(),
                "commentFiles", dataGenerationService.getCommentFileCount()
        );
    }

    @DeleteMapping("/clear-data")
    public Map<String, String> clearTestData() {
        dataGenerationService.clearAllData();
        return Map.of("message", "모든 테스트 데이터 삭제 완료");
    }

    @GetMapping("/data-stats")
    public Map<String, Object> getDataStats() {
        return Map.of(
                "users", dataGenerationService.getUserCount(),
                "posts", dataGenerationService.getPostCount(),
                "comments", dataGenerationService.getCommentCount(),
                "postFiles", dataGenerationService.getPostFileCount(),
                "commentFiles", dataGenerationService.getCommentFileCount()
        );
    }

    // ===== 시나리오 1: Post 리스트 조회 =====

    @GetMapping("/scenario1/fetch-join-pagination")
    public Map<String, Object> scenario1_FetchJoinWithPagination(
            @RequestParam(defaultValue = "1000") int limit) {
        return benchmarkService.scenario1_FetchJoinWithPagination(limit);
    }

    @GetMapping("/scenario1/entity-graph-pagination")
    public Map<String, Object> scenario1_EntityGraphWithPagination(
            @RequestParam(defaultValue = "1000") int limit) {
        return benchmarkService.scenario1_EntityGraphWithPagination(limit);
    }

    @GetMapping("/scenario1/dto-projection-pagination")
    public Map<String, Object> scenario1_DtoProjectionWithPagination(
            @RequestParam(defaultValue = "1000") int limit) {
        return benchmarkService.scenario1_DtoProjectionWithPagination(limit);
    }

    @GetMapping("/scenario1/querydsl-fetchjoin-pagination")
    public Map<String, Object> scenario1_QueryDslFetchJoinWithPagination(
            @RequestParam(defaultValue = "1000") int limit) {
        return benchmarkService.scenario1_QueryDslFetchJoinWithPagination(limit);
    }

    @GetMapping("/scenario1/subquery-pagination")
    public Map<String, Object> scenario1_SubqueryWithPagination(
            @RequestParam(defaultValue = "1000") int limit) {
        return benchmarkService.scenario1_SubqueryWithPagination(limit);
    }

    @GetMapping("/scenario1/in-memory-join-pagination")
    public Map<String, Object> scenario1_InMemoryJoinWithPagination(
            @RequestParam(defaultValue = "1000") int limit) {
        return benchmarkService.scenario1_InMemoryJoinWithPagination(limit);
    }

    @GetMapping("/scenario1/fetch-join-all")
    public Map<String, Object> scenario1_FetchJoinWithoutPagination() {
        return benchmarkService.scenario1_FetchJoinWithoutPagination();
    }

    @GetMapping("/scenario1/in-memory-join-all")
    public Map<String, Object> scenario1_InMemoryJoin() {
        return benchmarkService.scenario1_InMemoryJoin();
    }

    @GetMapping("/scenario1/querydsl-dto-all")
    public Map<String, Object> scenario1_QueryDslDtoWithoutPagination() {
        return benchmarkService.scenario1_QueryDslDtoWithoutPagination();
    }

    @GetMapping("/scenario1/run-all")
    public Map<String, Object> runAllScenario1Benchmarks(
            @RequestParam(defaultValue = "1000") int limit) {
        return benchmarkService.runAllScenario1Benchmarks(limit);
    }

    // ===== 시나리오 2: 특정 Post의 Comment 리스트 조회 =====

    @GetMapping("/scenario2/fetch-join-pagination")
    public Map<String, Object> scenario2_FetchJoinWithPagination(
            @RequestParam Long postId,
            @RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.scenario2_FetchJoinWithPagination(postId, limit);
    }

    @GetMapping("/scenario2/entity-graph-pagination")
    public Map<String, Object> scenario2_EntityGraphWithPagination(
            @RequestParam Long postId,
            @RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.scenario2_EntityGraphWithPagination(postId, limit);
    }

    @GetMapping("/scenario2/querydsl-dto-pagination")
    public Map<String, Object> scenario2_QueryDslDtoWithPagination(
            @RequestParam Long postId,
            @RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.scenario2_QueryDslDtoWithPagination(postId, limit);
    }

    @GetMapping("/scenario2/batch-size-pagination")
    public Map<String, Object> scenario2_BatchSizeWithPagination(
            @RequestParam Long postId,
            @RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.scenario2_BatchSizeWithPagination(postId, limit);
    }

    @GetMapping("/scenario2/fetch-join-all")
    public Map<String, Object> scenario2_FetchJoinWithoutPagination(
            @RequestParam Long postId) {
        return benchmarkService.scenario2_FetchJoinWithoutPagination(postId);
    }

    @GetMapping("/scenario2/dto-projection-all")
    public Map<String, Object> scenario2_DtoProjectionWithoutPagination(
            @RequestParam Long postId) {
        return benchmarkService.scenario2_DtoProjectionWithoutPagination(postId);
    }

    @GetMapping("/scenario2/in-memory-join-all")
    public Map<String, Object> scenario2_InMemoryJoin(
            @RequestParam Long postId) {
        return benchmarkService.scenario2_InMemoryJoin(postId);
    }

    @GetMapping("/scenario2/run-all")
    public Map<String, Object> runAllScenario2Benchmarks(
            @RequestParam Long postId,
            @RequestParam(defaultValue = "100") int limit) {
        return benchmarkService.runAllScenario2Benchmarks(postId, limit);
    }
}
