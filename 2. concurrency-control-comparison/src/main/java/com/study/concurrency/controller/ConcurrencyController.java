package com.study.concurrency.controller;

import com.study.concurrency.service.ConcurrencyTestService;
import com.study.concurrency.service.LikeService;
import com.study.concurrency.service.ViewCountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/concurrency")
@RequiredArgsConstructor
@Slf4j
public class ConcurrencyController {

    private final ViewCountService viewCountService;
    private final LikeService likeService;
    private final ConcurrencyTestService concurrencyTestService;

    /**
     * 조회수 증가 (단일 요청)
     */
    @PostMapping("/posts/{postId}/view")
    public Map<String, Object> incrementViewCount(
        @PathVariable Long postId,
        @RequestParam(defaultValue = "atomic") String method
    ) {
        boolean success;

        switch (method.toLowerCase()) {
            case "optimistic":
                success = viewCountService.incrementViewCountWithOptimisticLock(postId);
                break;
            case "pessimistic":
                success = viewCountService.incrementViewCountWithPessimisticLock(postId);
                break;
            case "atomic":
                success = viewCountService.incrementViewCountWithAtomicUpdate(postId);
                break;
            default:
                return Map.of("error", "Unknown method: " + method);
        }

        return Map.of(
            "success", success,
            "method", method,
            "viewCount", viewCountService.getViewCount(postId)
        );
    }

    /**
     * 좋아요 추가 (단일 요청)
     */
    @PostMapping("/posts/{postId}/like")
    public Map<String, Object> addLike(
        @PathVariable Long postId,
        @RequestParam Long userId,
        @RequestParam(defaultValue = "atomic") String method
    ) {
        boolean success;

        switch (method.toLowerCase()) {
            case "optimistic":
                success = likeService.addLikeWithOptimisticLock(userId, postId);
                break;
            case "pessimistic":
                success = likeService.addLikeWithPessimisticLock(userId, postId);
                break;
            case "atomic":
                success = likeService.addLikeWithAtomicUpdate(userId, postId);
                break;
            default:
                return Map.of("error", "Unknown method: " + method);
        }

        return Map.of(
            "success", success,
            "method", method,
            "likeCount", likeService.getLikeCount(postId)
        );
    }

    /**
     * 조회수 동시성 테스트 실행
     */
    @PostMapping("/test/view-count")
    public Map<String, Object> testViewCount(
        @RequestParam Long postId,
        @RequestParam(defaultValue = "100") int concurrentUsers,
        @RequestParam(defaultValue = "atomic") String method
    ) {
        log.info("조회수 동시성 테스트 요청: postId={}, users={}, method={}", postId, concurrentUsers, method);

        ConcurrencyTestService.ConcurrencyTestResult result =
            concurrencyTestService.testViewCountIncrement(postId, concurrentUsers, method);

        return convertTestResultToMap(result);
    }

    /**
     * 좋아요 동시성 테스트 실행
     */
    @PostMapping("/test/like")
    public Map<String, Object> testLike(
        @RequestParam Long postId,
        @RequestParam(defaultValue = "100") int concurrentUsers,
        @RequestParam(defaultValue = "atomic") String method
    ) {
        log.info("좋아요 동시성 테스트 요청: postId={}, users={}, method={}", postId, concurrentUsers, method);

        ConcurrencyTestService.ConcurrencyTestResult result =
            concurrencyTestService.testLikeAddition(postId, concurrentUsers, method);

        return convertTestResultToMap(result);
    }

    /**
     * 전체 동시성 테스트 실행 (3가지 방법 비교)
     */
    @PostMapping("/test/view-count/all")
    public Map<String, Object> testAllViewCountMethods(
        @RequestParam Long postId,
        @RequestParam(defaultValue = "100") int concurrentUsers
    ) {
        log.info("전체 조회수 동시성 테스트 요청: postId={}, users={}", postId, concurrentUsers);

        Map<String, Object> results = new HashMap<>();

        // 각 방법별 테스트
        String[] methods = {"optimistic", "pessimistic", "atomic"};
        for (String method : methods) {
            try {
                // 초기화를 위한 대기
                Thread.sleep(1000);

                ConcurrencyTestService.ConcurrencyTestResult result =
                    concurrencyTestService.testViewCountIncrement(postId, concurrentUsers, method);
                results.put(method, convertTestResultToMap(result));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                results.put(method, Map.of("error", "Test interrupted"));
            }
        }

        return results;
    }

    /**
     * 전체 좋아요 동시성 테스트 실행 (3가지 방법 비교)
     */
    @PostMapping("/test/like/all")
    public Map<String, Object> testAllLikeMethods(
        @RequestParam Long postId,
        @RequestParam(defaultValue = "100") int concurrentUsers
    ) {
        log.info("전체 좋아요 동시성 테스트 요청: postId={}, users={}", postId, concurrentUsers);

        Map<String, Object> results = new HashMap<>();

        // 각 방법별 테스트
        String[] methods = {"optimistic", "pessimistic", "atomic"};
        for (String method : methods) {
            try {
                // 초기화를 위한 대기
                Thread.sleep(1000);

                ConcurrencyTestService.ConcurrencyTestResult result =
                    concurrencyTestService.testLikeAddition(postId, concurrentUsers, method);
                results.put(method, convertTestResultToMap(result));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                results.put(method, Map.of("error", "Test interrupted"));
            }
        }

        return results;
    }

    /**
     * 현재 조회수 조회
     */
    @GetMapping("/posts/{postId}/view-count")
    public Map<String, Object> getViewCount(@PathVariable Long postId) {
        return Map.of(
            "postId", postId,
            "viewCount", viewCountService.getViewCount(postId)
        );
    }

    /**
     * 현재 좋아요 수 조회
     */
    @GetMapping("/posts/{postId}/like-count")
    public Map<String, Object> getLikeCount(@PathVariable Long postId) {
        boolean integrity = likeService.verifyLikeCountIntegrity(postId);
        return Map.of(
            "postId", postId,
            "likeCount", likeService.getLikeCount(postId),
            "dataIntegrity", integrity
        );
    }

    /**
     * 테스트 결과를 Map으로 변환
     */
    private Map<String, Object> convertTestResultToMap(ConcurrencyTestService.ConcurrencyTestResult result) {
        Map<String, Object> map = new HashMap<>();
        map.put("testName", result.getTestName());
        map.put("method", result.getMethod());
        map.put("concurrentUsers", result.getConcurrentUsers());
        map.put("expectedIncrement", result.getExpectedIncrement());
        map.put("actualIncrement", result.getActualIncrement());
        map.put("successCount", result.getSuccessCount());
        map.put("failureCount", result.getFailureCount());
        map.put("successRate", String.format("%.2f%%", result.getSuccessRate()));
        map.put("executionTimeMs", result.getExecutionTimeMs());
        map.put("throughput", String.format("%.2f req/s", result.getThroughput()));
        map.put("dataIntegrity", result.isDataIntegrity() ? "OK" : "FAIL");
        return map;
    }
}
