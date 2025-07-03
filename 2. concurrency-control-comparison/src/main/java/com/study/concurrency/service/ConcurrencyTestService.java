package com.study.concurrency.service;

import com.study.concurrency.entity.Post;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 동시성 테스트를 위한 서비스
 * Spring의 @Async를 활용하여 실무 환경과 유사한 동시 요청 시뮬레이션
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ConcurrencyTestService {

    private final ViewCountService viewCountService;
    private final LikeService likeService;
    private final DataGenerationService dataGenerationService;

    /**
     * 조회수 증가 동시성 테스트
     *
     * @param concurrentUsers 동시 요청 수
     * @param method 테스트할 방법 (optimistic, pessimistic, atomic)
     * @return 테스트 결과
     */
    public ConcurrencyTestResult testViewCountIncrement(int concurrentUsers, String method) {
        Post testPost = dataGenerationService.createTestPost();
        final Long testPostId = testPost.getId();

        log.info("=== 조회수 동시성 테스트 시작 (새로운 Post 사용) ===");
        log.info("새로운 테스트 포스트 ID: {}, 동시 요청 수: {}, 방법: {}", testPostId, concurrentUsers, method);

        // 초기 조회수
        Long initialCount = viewCountService.getViewCount(testPostId);
        log.info("초기 조회수: {}", initialCount);

        // 동시 요청 실행
        long startTime = System.currentTimeMillis();
        List<CompletableFuture<Boolean>> futures = new ArrayList<>();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < concurrentUsers; i++) {
            CompletableFuture<Boolean> future = executeViewCountIncrement(testPostId, method);
            future.thenAccept(success -> {
                if (success) {
                    successCount.incrementAndGet();
                } else {
                    failureCount.incrementAndGet();
                }
            });
            futures.add(future);
        }

        // 모든 요청 완료 대기
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        long endTime = System.currentTimeMillis();

        // 최종 조회수
        Long finalCount = viewCountService.getViewCount(testPostId);
        long actualIncrement = finalCount - initialCount;

        // 결과 생성
        ConcurrencyTestResult result = ConcurrencyTestResult.builder()
            .testName("조회수 증가 - " + method)
            .method(method)
            .concurrentUsers(concurrentUsers)
            .expectedIncrement((long) concurrentUsers)
            .actualIncrement(actualIncrement)
            .successCount(successCount.get())
            .failureCount(failureCount.get())
            .executionTimeMs(endTime - startTime)
            .dataIntegrity(actualIncrement == concurrentUsers)
            .build();

        logTestResult(result);
        return result;
    }

    /**
     * 좋아요 추가 동시성 테스트
     *
     * @param postId 컨트롤러에서 받은 포스트 ID (무시됨)
     * @param concurrentUsers 동시 요청 수
     * @param method 테스트할 방법 (optimistic, pessimistic, atomic)
     * @return 테스트 결과
     */
    public ConcurrencyTestResult testLikeAddition(Long postId, int concurrentUsers, String method) {
        Post testPost = dataGenerationService.createTestPost();
        final Long testPostId = testPost.getId();

        log.info("=== 좋아요 추가 동시성 테스트 시작 (새로운 Post 사용) ===");
        log.info("기존 포스트 ID 무시: {}, 새로운 테스트 포스트 ID: {}, 동시 요청 수: {}, 방법: {}", postId, testPostId, concurrentUsers, method);

        // 초기 좋아요 수
        Long initialCount = likeService.getLikeCount(testPostId);
        log.info("초기 좋아요 수: {}", initialCount);

        // 동시 요청 실행
        long startTime = System.currentTimeMillis();
        List<CompletableFuture<Boolean>> futures = new ArrayList<>();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < concurrentUsers; i++) {
            Long userId = (long) (i + 1);
            CompletableFuture<Boolean> future = executeLikeAddition(userId, testPostId, method);
            future.thenAccept(success -> {
                if (success) {
                    successCount.incrementAndGet();
                } else {
                    failureCount.incrementAndGet();
                }
            });
            futures.add(future);
        }

        // 모든 요청 완료 대기
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        long endTime = System.currentTimeMillis();

        // 최종 좋아요 수
        Long finalCount = likeService.getLikeCount(testPostId);
        long actualIncrement = finalCount - initialCount;

        // 데이터 정합성 검증
        boolean isIntegrity = likeService.verifyLikeCountIntegrity(testPostId);

        // 결과 생성
        ConcurrencyTestResult result = ConcurrencyTestResult.builder()
            .testName("좋아요 추가 - " + method)
            .method(method)
            .concurrentUsers(concurrentUsers)
            .expectedIncrement((long) successCount.get())
            .actualIncrement(actualIncrement)
            .successCount(successCount.get())
            .failureCount(failureCount.get())
            .executionTimeMs(endTime - startTime)
            .dataIntegrity(isIntegrity && actualIncrement == successCount.get())
            .build();

        logTestResult(result);
        return result;
    }

    /**
     * 조회수 증가 실행 (비동기)
     */
    @Async
    public CompletableFuture<Boolean> executeViewCountIncrement(Long postId, String method) {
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
                throw new IllegalArgumentException("Unknown method: " + method);
        }

        return CompletableFuture.completedFuture(success);
    }

    /**
     * 좋아요 추가 실행 (비동기)
     */
    @Async
    public CompletableFuture<Boolean> executeLikeAddition(Long userId, Long postId, String method) {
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
                throw new IllegalArgumentException("Unknown method: " + method);
        }

        return CompletableFuture.completedFuture(success);
    }

    /**
     * 테스트 결과 로깅
     */
    private void logTestResult(ConcurrencyTestResult result) {
        log.info("=== 테스트 결과 ===");
        log.info("테스트: {}", result.getTestName());
        log.info("동시 요청 수: {}", result.getConcurrentUsers());
        log.info("예상 증가: {}", result.getExpectedIncrement());
        log.info("실제 증가: {}", result.getActualIncrement());
        log.info("성공: {}, 실패: {}", result.getSuccessCount(), result.getFailureCount());
        log.info("실행 시간: {}ms", result.getExecutionTimeMs());
        log.info("데이터 정합성: {}", result.isDataIntegrity() ? "OK" : "FAIL");
        log.info("==================");
    }

    /**
     * 동시성 테스트 결과 DTO
     */
    @lombok.Builder
    @lombok.Getter
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class ConcurrencyTestResult {
        private String testName;
        private String method;
        private int concurrentUsers;
        private Long expectedIncrement;
        private Long actualIncrement;
        private int successCount;
        private int failureCount;
        private long executionTimeMs;
        private boolean dataIntegrity;

        public double getSuccessRate() {
            return concurrentUsers > 0 ? (double) successCount / concurrentUsers * 100 : 0;
        }

        public double getThroughput() {
            return executionTimeMs > 0 ? (double) concurrentUsers / executionTimeMs * 1000 : 0;
        }

        /**
         * 성능 지표 계산
         * - 처리량 (50%): 초당 처리 가능한 요청 수
         * - 응답 시간 (30%): 평균 응답 시간 (낮을수록 좋음)
         * - 성공률 (20%): 성공한 요청 비율
         *
         * 정규화: 각 항목을 0~100 범위로 변환하여 가중 평균
         * 최종 점수: 0~100점 (높을수록 우수)
         */
        public double getPerformanceScore(double maxThroughput, double minResponseTime) {
            // 1. 처리량 점수 (0~100): 현재 처리량 / 최대 처리량 * 100
            double throughputScore = maxThroughput > 0 ? (getThroughput() / maxThroughput * 100) : 0;

            // 2. 응답 시간 점수 (0~100): (1 - (현재 응답시간 - 최소 응답시간) / 현재 응답시간) * 100
            double avgResponseTime = concurrentUsers > 0 ? (double) executionTimeMs / concurrentUsers : executionTimeMs;
            double responseTimeScore = avgResponseTime > 0 ? ((1 - (avgResponseTime - minResponseTime) / avgResponseTime) * 100) : 100;
            responseTimeScore = Math.max(0, Math.min(100, responseTimeScore)); // 0~100 범위로 제한

            // 3. 성공률 점수 (0~100): 이미 퍼센트로 계산됨
            double successRateScore = getSuccessRate();

            // 가중 평균 계산
            double weightedScore = (throughputScore * 0.50) +
                                   (responseTimeScore * 0.30) +
                                   (successRateScore * 0.20);

            // 데이터 정합성 실패 시 페널티 (50% 감점)
            if (!dataIntegrity) {
                weightedScore *= 0.5;
            }

            return Math.round(weightedScore * 100.0) / 100.0; // 소수점 2자리
        }
    }
}