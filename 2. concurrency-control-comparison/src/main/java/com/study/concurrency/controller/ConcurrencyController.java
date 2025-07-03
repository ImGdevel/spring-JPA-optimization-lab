package com.study.concurrency.controller;

import com.study.concurrency.service.ConcurrencyTestService;
import com.study.concurrency.service.DataGenerationService;
import com.study.concurrency.service.LikeService;
import com.study.concurrency.service.ResultExportService;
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
    private final DataGenerationService dataGenerationService;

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
        @RequestParam(defaultValue = "100") int concurrentUsers,
        @RequestParam(defaultValue = "atomic") String method
    ) {
        log.info("조회수 동시성 테스트 요청: users={}, method={}", concurrentUsers, method);

        // postId는 서비스 레이어에서 동적으로 생성되므로 0L과 같은 임의의 값을 전달합니다.
        ConcurrencyTestService.ConcurrencyTestResult result =
            concurrencyTestService.testViewCountIncrement(concurrentUsers, method);

        return convertTestResultToMap(result);
    }

    /**
     * 좋아요 동시성 테스트 실행
     */
    @PostMapping("/test/like")
    public Map<String, Object> testLike(
        @RequestParam(defaultValue = "100") int concurrentUsers,
        @RequestParam(defaultValue = "atomic") String method
    ) {
        log.info("좋아요 동시성 테스트 요청: users={}, method={}", concurrentUsers, method);

        // postId는 서비스 레이어에서 동적으로 생성되므로 0L과 같은 임의의 값을 전달합니다.
        ConcurrencyTestService.ConcurrencyTestResult result =
            concurrencyTestService.testLikeAddition(0L, concurrentUsers, method);

        return convertTestResultToMap(result);
    }

    /**
     * 전체 동시성 테스트 실행 (3가지 방법 비교)
     */
    @PostMapping("/test/view-count/all")
    public Map<String, Object> testAllViewCountMethods(
        @RequestParam(defaultValue = "100") int concurrentUsers
    ) {
        log.info("전체 조회수 동시성 테스트 요청: users={}", concurrentUsers);

        Map<String, Object> results = new HashMap<>();

        // 각 방법별 테스트
        String[] methods = {"optimistic", "pessimistic", "atomic"};
        for (String method : methods) {
            try {
                // 초기화를 위한 대기
                Thread.sleep(1000);

                // postId는 서비스 레이어에서 동적으로 생성되므로 0L과 같은 임의의 값을 전달합니다.
                ConcurrencyTestService.ConcurrencyTestResult result =
                    concurrencyTestService.testViewCountIncrement(concurrentUsers, method);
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
        @RequestParam(defaultValue = "100") int concurrentUsers
    ) {
        log.info("전체 좋아요 동시성 테스트 요청: users={}", concurrentUsers);

        Map<String, Object> results = new HashMap<>();

        // 각 방법별 테스트
        String[] methods = {"optimistic", "pessimistic", "atomic"};
        for (String method : methods) {
            try {
                // 초기화를 위한 대기
                Thread.sleep(1000);

                // postId는 서비스 레이어에서 동적으로 생성되므로 0L과 같은 임의의 값을 전달합니다.
                ConcurrencyTestService.ConcurrencyTestResult result =
                    concurrencyTestService.testLikeAddition(0L, concurrentUsers, method);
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
     * 테스트 데이터 생성
     */
    @PostMapping("/generate-data")
    public Map<String, Object> generateTestData() {
        log.info("=== 동시성 테스트 데이터 생성 시작 ===");
        dataGenerationService.generateLargeDataSet();

        long userCount = dataGenerationService.getUserCount();
        long postCount = dataGenerationService.getPostCount();
        long commentCount = dataGenerationService.getCommentCount();

        log.info("=== 생성 완료 - 사용자: {}명, 게시글: {}개, 댓글: {}개 ===", userCount, postCount, commentCount);

        return Map.of(
            "message", "동시성 테스트 데이터 생성 완료 (1000명 사용자가 10개 게시글에 대해 동시 요청)",
            "users", userCount,
            "posts", postCount,
            "comments", commentCount,
            "description", "postId=1에 대해 concurrentUsers명이 동시에 조회수/좋아요를 증가시키는 테스트"
        );
    }

    /**
     * 테스트 데이터 삭제
     */
    @DeleteMapping("/clear-data")
    public Map<String, String> clearTestData() {
        log.info("테스트 데이터 삭제 시작");
        dataGenerationService.clearAllData();
        return Map.of("message", "모든 테스트 데이터 삭제 완료");
    }

    /**
     * 데이터 통계 조회
     */
    @GetMapping("/data-stats")
    public Map<String, Object> getDataStats() {
        return Map.of(
            "users", dataGenerationService.getUserCount(),
            "posts", dataGenerationService.getPostCount(),
            "comments", dataGenerationService.getCommentCount()
        );
    }

    /**
     * 전체 벤치마크 실행 (조회수 + 좋아요, 모든 방법)
     */
    @PostMapping("/run-all-benchmarks")
    public Map<String, Object> runAllBenchmarks(
        @RequestParam(defaultValue = "100") int concurrentUsers
    ) {
        log.info("========================================");
        log.info("=== 전체 벤치마크 실행 시작 ===");
        log.info("동시 요청 수: {}", concurrentUsers);
        log.info("========================================");

        Map<String, Object> allResults = new HashMap<>();

        // 조회수 테스트
        log.info("");
        log.info(">>> 조회수 동시성 테스트 시작");
        Map<String, Object> viewCountResults = new HashMap<>();
        String[] methods = {"atomic", "pessimistic", "optimistic"};

        for (String method : methods) {
            try {
                Thread.sleep(1000);  // 각 테스트 간 대기
                log.info("  [{}] 조회수 테스트 시작...", method.toUpperCase());

                // postId는 서비스 레이어에서 동적으로 생성되므로 0L과 같은 임의의 값을 전달합니다.
                ConcurrencyTestService.ConcurrencyTestResult result =
                    concurrencyTestService.testViewCountIncrement(concurrentUsers, method);

                log.info("  [{}] 완료 - 실행시간: {}ms, 성공률: {}, 정합성: {}",
                    method.toUpperCase(),
                    result.getExecutionTimeMs(),
                    String.format("%.2f%%", result.getSuccessRate()),
                    result.isDataIntegrity() ? "OK" : "FAIL");

                viewCountResults.put(method, convertTestResultToMap(result));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("  [{}] 테스트 중단", method.toUpperCase());
                viewCountResults.put(method, Map.of("error", "Test interrupted"));
            }
        }
        allResults.put("viewCount", viewCountResults);

        // 좋아요 테스트
        log.info("");
        log.info(">>> 좋아요 동시성 테스트 시작");
        Map<String, Object> likeResults = new HashMap<>();

        for (String method : methods) {
            try {
                Thread.sleep(1000);  // 각 테스트 간 대기
                log.info("  [{}] 좋아요 테스트 시작...", method.toUpperCase());

                // postId는 서비스 레이어에서 동적으로 생성되므로 0L과 같은 임의의 값을 전달합니다.
                ConcurrencyTestService.ConcurrencyTestResult result =
                    concurrencyTestService.testLikeAddition(0L, concurrentUsers, method);

                log.info("  [{}] 완료 - 실행시간: {}ms, 성공률: {}, 정합성: {}",
                    method.toUpperCase(),
                    result.getExecutionTimeMs(),
                    String.format("%.2f%%", result.getSuccessRate()),
                    result.isDataIntegrity() ? "OK" : "FAIL");

                likeResults.put(method, convertTestResultToMap(result));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("  [{}] 테스트 중단", method.toUpperCase());
                likeResults.put(method, Map.of("error", "Test interrupted"));
            }
        }
        allResults.put("like", likeResults);

        // 결과 저장
        log.info("");
        log.info(">>> 결과 저장 중...");
        ResultExportService.saveConcurrencyBenchmarkResults(allResults);
        log.info(">>> 결과 저장 완료: benchmark_results 디렉토리 확인");

        log.info("");
        log.info("========================================");
        log.info("=== 전체 벤치마크 완료 ===");
        log.info("========================================");

        return allResults;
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