package com.study.concurrency.service;

import com.study.concurrency.dto.CommentDTO;
import com.study.concurrency.dto.PostWithCommentsDTO;
import com.study.concurrency.entity.Comment;
import com.study.concurrency.entity.Post;
import com.study.concurrency.repository.CommentRepository;
import com.study.concurrency.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BenchmarkService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PerformanceMonitor performanceMonitor;

    @Transactional(readOnly = true)
    public Map<String, Object> benchmarkNPlusOneProblem(int limit) {
        log.info("N+1 문제 벤치마크 시작 - limit: {}", limit);
        
        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            List<Post> posts = postRepository.findAll(pageable).getContent();
            
            List<PostWithCommentsDTO> dtos = new ArrayList<>();
            for (Post post : posts) {
                List<Comment> comments = commentRepository.findByPostId(post.getId());
                
                List<CommentDTO> commentDTOs = comments.stream()
                    .map(comment -> CommentDTO.builder()
                        .id(comment.getId())
                        .username(comment.getUser().getUsername())
                        .content(comment.getContent())
                        .createdAt(comment.getCreatedAt())
                        .build())
                    .collect(Collectors.toList());
                
                PostWithCommentsDTO dto = PostWithCommentsDTO.builder()
                    .id(post.getId())
                    .username(post.getUser().getUsername())
                    .title(post.getTitle())
                    .content(post.getContent())
                    .createdAt(post.getCreatedAt())
                    .commentCount(commentDTOs.size())
                    .comments(commentDTOs)
                    .build();
                
                dtos.add(dto);
            }
            return dtos;
        });
        
        return createBenchmarkResult("N+1 Problem", result);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> benchmarkFetchJoin(int limit) {
        log.info("Fetch Join 벤치마크 시작 - limit: {}", limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            // 먼저 Post ID만 pagination으로 가져오기
            Pageable pageable = PageRequest.of(0, limit);
            List<Long> postIds = postRepository.findAll(pageable)
                .stream()
                .map(Post::getId)
                .collect(Collectors.toList());

            // 해당 ID들에 대해 Fetch Join으로 한번에 가져오기
            List<Post> posts = postRepository.findAllWithUserAndCommentsByIds(postIds);

            List<PostWithCommentsDTO> dtos = posts.stream()
                .map(post -> {
                    List<CommentDTO> commentDTOs = post.getComments().stream()
                        .map(comment -> CommentDTO.builder()
                            .id(comment.getId())
                            .username(comment.getUser().getUsername())
                            .content(comment.getContent())
                            .createdAt(comment.getCreatedAt())
                            .build())
                        .collect(Collectors.toList());

                    return PostWithCommentsDTO.builder()
                        .id(post.getId())
                        .username(post.getUser().getUsername())
                        .title(post.getTitle())
                        .content(post.getContent())
                        .createdAt(post.getCreatedAt())
                        .commentCount(commentDTOs.size())
                        .comments(commentDTOs)
                        .build();
                })
                .collect(Collectors.toList());

            return dtos;
        });

        return createBenchmarkResult("Fetch Join", result);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> benchmarkEntityGraph(int limit) {
        log.info("Entity Graph 벤치마크 시작 - limit: {}", limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            // 먼저 Post ID만 pagination으로 가져오기
            Pageable pageable = PageRequest.of(0, limit);
            List<Long> postIds = postRepository.findAll(pageable)
                .stream()
                .map(Post::getId)
                .collect(Collectors.toList());

            // 해당 ID들에 대해 Entity Graph로 한번에 가져오기
            List<Post> posts = postRepository.findAllWithEntityGraphByIds(postIds);

            List<PostWithCommentsDTO> dtos = posts.stream()
                .map(post -> {
                    List<CommentDTO> commentDTOs = post.getComments().stream()
                        .map(comment -> CommentDTO.builder()
                            .id(comment.getId())
                            .username(comment.getUser().getUsername())
                            .content(comment.getContent())
                            .createdAt(comment.getCreatedAt())
                            .build())
                        .collect(Collectors.toList());

                    return PostWithCommentsDTO.builder()
                        .id(post.getId())
                        .username(post.getUser().getUsername())
                        .title(post.getTitle())
                        .content(post.getContent())
                        .createdAt(post.getCreatedAt())
                        .commentCount(commentDTOs.size())
                        .comments(commentDTOs)
                        .build();
                })
                .collect(Collectors.toList());

            return dtos;
        });

        return createBenchmarkResult("Entity Graph", result);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> benchmarkBatchSize(int limit) {
        log.info("Batch Size 벤치마크 시작 - limit: {}", limit);

        PerformanceResult result = performanceMonitor.measurePerformance(() -> {
            Pageable pageable = PageRequest.of(0, limit);
            List<Post> posts = postRepository.findAllWithUserPaginated(pageable);
            
            List<PostWithCommentsDTO> dtos = new ArrayList<>();
            for (Post post : posts) {
                List<Comment> comments = commentRepository.findByPostIdWithUser(post.getId());
                
                List<CommentDTO> commentDTOs = comments.stream()
                    .map(comment -> CommentDTO.builder()
                        .id(comment.getId())
                        .username(comment.getUser().getUsername())
                        .content(comment.getContent())
                        .createdAt(comment.getCreatedAt())
                        .build())
                    .collect(Collectors.toList());
                
                PostWithCommentsDTO dto = PostWithCommentsDTO.builder()
                    .id(post.getId())
                    .username(post.getUser().getUsername())
                    .title(post.getTitle())
                    .content(post.getContent())
                    .createdAt(post.getCreatedAt())
                    .commentCount(commentDTOs.size())
                    .comments(commentDTOs)
                    .build();
                
                dtos.add(dto);
            }
            return dtos;
        });
        
        return createBenchmarkResult("Batch Size", result);
    }

    public Map<String, Object> runAllBenchmarks(int limit) {
        log.info("전체 벤치마크 실행 시작 - limit: {}", limit);
        
        Map<String, Object> results = new HashMap<>();
        
        for (int i = 0; i < 3; i++) {
            System.gc();
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        results.put("nPlusOne", benchmarkNPlusOneProblem(limit));
        results.put("fetchJoin", benchmarkFetchJoin(limit));
        results.put("entityGraph", benchmarkEntityGraph(limit));
        results.put("batchSize", benchmarkBatchSize(limit));
        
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

        // JVM 메트릭 추가
        benchmark.put("heapUsedBeforeMB", result.getHeapUsedBefore());
        benchmark.put("heapUsedAfterMB", result.getHeapUsedAfter());
        benchmark.put("heapMaxMB", result.getHeapMax());
        benchmark.put("heapCommittedMB", result.getHeapCommitted());
        benchmark.put("gcCount", result.getGcCount());
        benchmark.put("gcTimeMs", result.getGcTime());

        // 스레드 메트릭 추가
        benchmark.put("threadCount", result.getThreadCount());
        benchmark.put("peakThreadCount", result.getPeakThreadCount());
        benchmark.put("poolSize", result.getPoolSize());
        benchmark.put("activePoolThreads", result.getActivePoolThreads());
        benchmark.put("queuedTasks", result.getQueuedTasks());

        // 쿼리 메트릭 추가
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