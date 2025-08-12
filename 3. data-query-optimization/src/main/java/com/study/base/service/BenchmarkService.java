package com.study.base.service;

import com.study.base.dto.CommentListDTO;
import com.study.base.dto.FileDTO;
import com.study.base.dto.PostListDTO;
import com.study.base.entity.Comment;
import com.study.base.entity.CommentFile;
import com.study.base.entity.Post;
import com.study.base.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BenchmarkService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final CommentFileRepository commentFileRepository;
    private final PostQueryRepository postQueryRepository;
    private final CommentQueryRepository commentQueryRepository;
    private final PerformanceMonitor performanceMonitor;

    // ===== 시나리오 1: Post 리스트 조회 (댓글 수 포함) =====

    // 1. Fetch Join + Pagination
    @Transactional(readOnly = true)
    public Map<String, Object> scenario1_FetchJoinWithPagination(int limit) {
        log.info("시나리오1 - Fetch Join + Pagination 시작 - limit: {}", limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            List<Long> postIds = postQueryRepository.findAllIds(pageable);
            List<Post> posts = postQueryRepository.findAllWithFetchJoinByIds(postIds);

            return posts.stream()
                    .map(post -> PostListDTO.builder()
                            .id(post.getId())
                            .username(post.getUser().getUsername())
                            .title(post.getTitle())
                            .content(post.getContent())
                            .createdAt(post.getCreatedAt())
                            .commentCount(post.getComments().size())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario1_FetchJoin_Pagination", result);
    }

    // 2. Entity Graph + Pagination
    @Transactional(readOnly = true)
    public Map<String, Object> scenario1_EntityGraphWithPagination(int limit) {
        log.info("시나리오1 - Entity Graph + Pagination 시작 - limit: {}", limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            List<Long> postIds = postQueryRepository.findAllIds(pageable);
            List<Post> posts = postRepository.findAllWithEntityGraphByIds(postIds);

            return posts.stream()
                    .map(post -> PostListDTO.builder()
                            .id(post.getId())
                            .username(post.getUser().getUsername())
                            .title(post.getTitle())
                            .content(post.getContent())
                            .createdAt(post.getCreatedAt())
                            .commentCount(post.getComments().size())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario1_EntityGraph_Pagination", result);
    }

    // 3. DTO Projection + Pagination (QueryDSL)
    @Transactional(readOnly = true)
    public Map<String, Object> scenario1_DtoProjectionWithPagination(int limit) {
        log.info("시나리오1 - DTO Projection + Pagination 시작 - limit: {}", limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            return postQueryRepository.findAllAsDTO(pageable);
        });

        return createBenchmarkResult("Scenario1_DtoProjection_Pagination", result);
    }

    // 4. QueryDSL FetchJoin + Pagination
    @Transactional(readOnly = true)
    public Map<String, Object> scenario1_QueryDslFetchJoinWithPagination(int limit) {
        log.info("시나리오1 - QueryDSL FetchJoin + Pagination 시작 - limit: {}", limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            List<Post> posts = postQueryRepository.findAllWithFetchJoin(pageable);

            return posts.stream()
                    .map(post -> PostListDTO.builder()
                            .id(post.getId())
                            .username(post.getUser().getUsername())
                            .title(post.getTitle())
                            .content(post.getContent())
                            .createdAt(post.getCreatedAt())
                            .commentCount(post.getComments().size())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario1_QueryDslFetchJoin_Pagination", result);
    }

    // 5. Subquery + Pagination
    @Transactional(readOnly = true)
    public Map<String, Object> scenario1_SubqueryWithPagination(int limit) {
        log.info("시나리오1 - Subquery + Pagination 시작 - limit: {}", limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            return postQueryRepository.findAllAsDTOWithSubquery(pageable);
        });

        return createBenchmarkResult("Scenario1_Subquery_Pagination", result);
    }

    // 6. Fetch Join (전체 조회)
    @Transactional(readOnly = true)
    public Map<String, Object> scenario1_FetchJoinWithoutPagination() {
        log.info("시나리오1 - Fetch Join 전체 조회 시작");

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            List<Post> posts = postRepository.findAllWithUserAndComments();

            return posts.stream()
                    .map(post -> PostListDTO.builder()
                            .id(post.getId())
                            .username(post.getUser().getUsername())
                            .title(post.getTitle())
                            .content(post.getContent())
                            .createdAt(post.getCreatedAt())
                            .commentCount(post.getComments().size())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario1_FetchJoin_All", result);
    }

    // 6-2. In Memory Join + Pagination (최적화)
    @Transactional(readOnly = true)
    public Map<String, Object> scenario1_InMemoryJoinWithPagination(int limit) {
        log.info("시나리오1 - In Memory Join + Pagination 시작 - limit: {}", limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            List<Post> posts = postRepository.findAllWithUserPaginated(pageable);

            List<Long> postIds = posts.stream()
                    .map(Post::getId)
                    .collect(Collectors.toList());
            List<Comment> comments = commentRepository.findByPostIdIn(postIds);

            Map<Long, Long> commentCountMap = comments.stream()
                    .collect(Collectors.groupingBy(c -> c.getPost().getId(), Collectors.counting()));

            return posts.stream()
                    .map(post -> PostListDTO.builder()
                            .id(post.getId())
                            .username(post.getUser().getUsername())
                            .title(post.getTitle())
                            .content(post.getContent())
                            .createdAt(post.getCreatedAt())
                            .commentCount(commentCountMap.getOrDefault(post.getId(), 0L).intValue())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario1_InMemoryJoin_Pagination", result);
    }

    // 7. In Memory Join (전체 조회)
    @Transactional(readOnly = true)
    public Map<String, Object> scenario1_InMemoryJoin() {
        log.info("시나리오1 - In Memory Join 전체 조회 시작");

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            List<Post> posts = postRepository.findAll();
            List<Comment> allComments = commentRepository.findAll();

            Map<Long, Long> commentCountMap = allComments.stream()
                    .collect(Collectors.groupingBy(c -> c.getPost().getId(), Collectors.counting()));

            return posts.stream()
                    .map(post -> PostListDTO.builder()
                            .id(post.getId())
                            .username(post.getUser().getUsername())
                            .title(post.getTitle())
                            .content(post.getContent())
                            .createdAt(post.getCreatedAt())
                            .commentCount(commentCountMap.getOrDefault(post.getId(), 0L).intValue())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario1_InMemoryJoin_All", result);
    }

    // 8. QueryDSL DTO (전체 조회)
    @Transactional(readOnly = true)
    public Map<String, Object> scenario1_QueryDslDtoWithoutPagination() {
        log.info("시나리오1 - QueryDSL DTO 전체 조회 시작");

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable unpaged = Pageable.unpaged();
            return postQueryRepository.findAllAsDTO(unpaged);
        });

        return createBenchmarkResult("Scenario1_QueryDslDto_All", result);
    }

    // ===== 시나리오 2: 특정 Post의 Comment 리스트 조회 =====

    // 9. Fetch Join + Pagination
    @Transactional(readOnly = true)
    public Map<String, Object> scenario2_FetchJoinWithPagination(Long postId, int limit) {
        log.info("시나리오2 - Fetch Join + Pagination 시작 - postId: {}, limit: {}", postId, limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            List<Long> commentIds = commentQueryRepository.findIdsByPostId(postId, pageable);
            List<Comment> comments = commentQueryRepository.findByPostIdWithFetchJoinByIds(commentIds);

            return comments.stream()
                    .map(comment -> CommentListDTO.builder()
                            .id(comment.getId())
                            .username(comment.getUser().getUsername())
                            .content(comment.getContent())
                            .createdAt(comment.getCreatedAt())
                            .fileCount(comment.getCommentFiles().size())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario2_FetchJoin_Pagination", result);
    }

    // 10. Entity Graph + Pagination
    @Transactional(readOnly = true)
    public Map<String, Object> scenario2_EntityGraphWithPagination(Long postId, int limit) {
        log.info("시나리오2 - Entity Graph + Pagination 시작 - postId: {}, limit: {}", postId, limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            List<Long> commentIds = commentQueryRepository.findIdsByPostId(postId, pageable);
            List<Comment> comments = commentRepository.findAllWithEntityGraphByIds(commentIds);

            return comments.stream()
                    .map(comment -> CommentListDTO.builder()
                            .id(comment.getId())
                            .username(comment.getUser().getUsername())
                            .content(comment.getContent())
                            .createdAt(comment.getCreatedAt())
                            .fileCount(comment.getCommentFiles().size())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario2_EntityGraph_Pagination", result);
    }

    // 11. QueryDSL DTO + Pagination
    @Transactional(readOnly = true)
    public Map<String, Object> scenario2_QueryDslDtoWithPagination(Long postId, int limit) {
        log.info("시나리오2 - QueryDSL DTO + Pagination 시작 - postId: {}, limit: {}", postId, limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            return commentQueryRepository.findByPostIdAsDTO(postId, pageable);
        });

        return createBenchmarkResult("Scenario2_QueryDslDto_Pagination", result);
    }

    // 12. Batch Size + Pagination
    @Transactional(readOnly = true)
    public Map<String, Object> scenario2_BatchSizeWithPagination(Long postId, int limit) {
        log.info("시나리오2 - Batch Size + Pagination 시작 - postId: {}, limit: {}", postId, limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            List<Comment> comments = commentRepository.findByPostId(postId, pageable).getContent();

            return comments.stream()
                    .map(comment -> {
                        comment.getUser().getUsername(); // Lazy loading trigger
                        comment.getCommentFiles().size(); // Lazy loading trigger
                        return CommentListDTO.builder()
                                .id(comment.getId())
                                .username(comment.getUser().getUsername())
                                .content(comment.getContent())
                                .createdAt(comment.getCreatedAt())
                                .fileCount(comment.getCommentFiles().size())
                                .build();
                    })
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario2_BatchSize_Pagination", result);
    }

    // 13. Fetch Join (전체 댓글)
    @Transactional(readOnly = true)
    public Map<String, Object> scenario2_FetchJoinWithoutPagination(Long postId) {
        log.info("시나리오2 - Fetch Join 전체 조회 시작 - postId: {}", postId);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            List<Comment> comments = commentRepository.findByPostIdWithUserAndFiles(postId);

            return comments.stream()
                    .map(comment -> CommentListDTO.builder()
                            .id(comment.getId())
                            .username(comment.getUser().getUsername())
                            .content(comment.getContent())
                            .createdAt(comment.getCreatedAt())
                            .fileCount(comment.getCommentFiles().size())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario2_FetchJoin_All", result);
    }

    // 14. DTO Projection (전체 댓글)
    @Transactional(readOnly = true)
    public Map<String, Object> scenario2_DtoProjectionWithoutPagination(Long postId) {
        log.info("시나리오2 - DTO Projection 전체 조회 시작 - postId: {}", postId);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable unpaged = Pageable.unpaged();
            return commentQueryRepository.findByPostIdAsDTO(postId, unpaged);
        });

        return createBenchmarkResult("Scenario2_DtoProjection_All", result);
    }

    // 15. In Memory Join (전체 댓글)
    @Transactional(readOnly = true)
    public Map<String, Object> scenario2_InMemoryJoin(Long postId) {
        log.info("시나리오2 - In Memory Join 시작 - postId: {}", postId);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            List<Comment> comments = commentRepository.findByPostIdSimple(postId);
            List<Long> commentIds = comments.stream()
                    .map(Comment::getId)
                    .collect(Collectors.toList());
            List<CommentFile> files = commentFileRepository.findByCommentIds(commentIds);

            Map<Long, Long> fileCountMap = files.stream()
                    .collect(Collectors.groupingBy(f -> f.getComment().getId(), Collectors.counting()));

            return comments.stream()
                    .map(comment -> CommentListDTO.builder()
                            .id(comment.getId())
                            .username(comment.getUser().getUsername())
                            .content(comment.getContent())
                            .createdAt(comment.getCreatedAt())
                            .fileCount(fileCountMap.getOrDefault(comment.getId(), 0L).intValue())
                            .build())
                    .collect(Collectors.toList());
        });

        return createBenchmarkResult("Scenario2_InMemoryJoin_All", result);
    }

    // ===== 통합 벤치마크 실행 =====

    public Map<String, Object> runAllScenario1Benchmarks(int limit) {
        log.info("시나리오1 전체 벤치마크 실행 시작 - limit: {}", limit);

        Map<String, Object> results = new HashMap<>();

        warmup();

        results.put("s1_fetchJoin_pagination", scenario1_FetchJoinWithPagination(limit));
        results.put("s1_entityGraph_pagination", scenario1_EntityGraphWithPagination(limit));
        results.put("s1_dtoProjection_pagination", scenario1_DtoProjectionWithPagination(limit));
        results.put("s1_querydslFetchJoin_pagination", scenario1_QueryDslFetchJoinWithPagination(limit));
        results.put("s1_subquery_pagination", scenario1_SubqueryWithPagination(limit));
        results.put("s1_inMemoryJoin_pagination", scenario1_InMemoryJoinWithPagination(limit));
        results.put("s1_fetchJoin_all", scenario1_FetchJoinWithoutPagination());
        results.put("s1_inMemoryJoin_all", scenario1_InMemoryJoin());
        results.put("s1_querydslDto_all", scenario1_QueryDslDtoWithoutPagination());

        ResultExportService.saveBenchmarkResults(results);

        return results;
    }

    public Map<String, Object> runAllScenario2Benchmarks(Long postId, int limit) {
        log.info("시나리오2 전체 벤치마크 실행 시작 - postId: {}, limit: {}", postId, limit);

        Map<String, Object> results = new HashMap<>();

        warmup();

        results.put("s2_fetchJoin_pagination", scenario2_FetchJoinWithPagination(postId, limit));
        results.put("s2_entityGraph_pagination", scenario2_EntityGraphWithPagination(postId, limit));
        results.put("s2_querydslDto_pagination", scenario2_QueryDslDtoWithPagination(postId, limit));
        results.put("s2_batchSize_pagination", scenario2_BatchSizeWithPagination(postId, limit));
        results.put("s2_fetchJoin_all", scenario2_FetchJoinWithoutPagination(postId));
        results.put("s2_dtoProjection_all", scenario2_DtoProjectionWithoutPagination(postId));
        results.put("s2_inMemoryJoin_all", scenario2_InMemoryJoin(postId));

        ResultExportService.saveBenchmarkResults(results);

        return results;
    }

    private void warmup() {
        for (int i = 0; i < 3; i++) {
            System.gc();
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private Map<String, Object> createBenchmarkResult(String method, PerformanceResult result) {
        Map<String, Object> benchmark = new HashMap<>();
        benchmark.put("method", method);
        benchmark.put("executionTimeMs", result.getExecutionTime());
        benchmark.put("memoryUsedMB", result.getMemoryUsed());
        benchmark.put("dataSize", result.getDataSize());
        benchmark.put("timestamp", System.currentTimeMillis());

        benchmark.put("heapUsedBeforeMB", result.getHeapUsedBefore());
        benchmark.put("heapUsedAfterMB", result.getHeapUsedAfter());
        benchmark.put("heapMaxMB", result.getHeapMax());
        benchmark.put("heapCommittedMB", result.getHeapCommitted());
        benchmark.put("gcCount", result.getGcCount());
        benchmark.put("gcTimeMs", result.getGcTime());

        benchmark.put("threadCount", result.getThreadCount());
        benchmark.put("peakThreadCount", result.getPeakThreadCount());
        benchmark.put("poolSize", result.getPoolSize());
        benchmark.put("activePoolThreads", result.getActivePoolThreads());
        benchmark.put("queuedTasks", result.getQueuedTasks());

        benchmark.put("queryCount", result.getQueryCount());
        benchmark.put("selectCount", result.getSelectCount());
        benchmark.put("insertCount", result.getInsertCount());
        benchmark.put("updateCount", result.getUpdateCount());
        benchmark.put("deleteCount", result.getDeleteCount());

        log.info("{} - 실행시간: {}ms, 메모리: {}MB, 쿼리: {}개 (SELECT: {}), 데이터 크기: {}",
                method, result.getExecutionTime(), result.getMemoryUsed(),
                result.getQueryCount(), result.getSelectCount(), result.getDataSize());

        return benchmark;
    }
}
