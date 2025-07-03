package com.study.concurrency.service;

import com.study.concurrency.entity.Post;
import com.study.concurrency.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ViewCountService {

    private final PostRepository postRepository;
    private static final int MAX_RETRY = 5;

    /**
     * Optimistic Lock을 사용한 조회수 증가
     * - @Version 필드를 사용하여 동시성 제어
     * - 충돌 시 OptimisticLockException 발생
     * - 재시도 로직 포함
     */
    @Transactional
    public boolean incrementViewCountWithOptimisticLock(Long postId) {
        int retryCount = 0;

        while (retryCount < MAX_RETRY) {
            try {
                Post post = postRepository.findById(postId)
                    .orElseThrow(() -> new IllegalArgumentException("Post not found: " + postId));

                post.setViewCount(post.getViewCount() + 1);
                postRepository.save(post);

                log.debug("Optimistic Lock - 조회수 증가 성공: postId={}, 재시도={}", postId, retryCount);
                return true;

            } catch (ObjectOptimisticLockingFailureException e) {
                retryCount++;
                log.warn("Optimistic Lock 충돌 발생: postId={}, 재시도={}/{}", postId, retryCount, MAX_RETRY);

                if (retryCount >= MAX_RETRY) {
                    log.error("Optimistic Lock - 최대 재시도 횟수 초과: postId={}", postId);
                    return false;
                }

                // 짧은 대기 후 재시도
                try {
                    Thread.sleep(10);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }

        return false;
    }

    /**
     * Pessimistic Lock을 사용한 조회수 증가
     * - PESSIMISTIC_WRITE Lock 사용
     * - 트랜잭션이 커밋될 때까지 다른 트랜잭션은 대기
     * - 데드락 위험 있음
     */
    @Transactional
    public boolean incrementViewCountWithPessimisticLock(Long postId) {
        try {
            Post post = postRepository.findByIdWithPessimisticLock(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found: " + postId));

            post.setViewCount(post.getViewCount() + 1);
            postRepository.save(post);

            log.debug("Pessimistic Lock - 조회수 증가 성공: postId={}", postId);
            return true;

        } catch (Exception e) {
            log.error("Pessimistic Lock - 조회수 증가 실패: postId={}, error={}", postId, e.getMessage());
            return false;
        }
    }

    /**
     * 원자적 업데이트를 사용한 조회수 증가
     * - DB 단일 UPDATE 쿼리로 처리
     * - 애플리케이션 레벨 락 불필요
     * - 가장 빠르고 안전한 방법
     */
    @Transactional
    public boolean incrementViewCountWithAtomicUpdate(Long postId) {
        try {
            int updated = postRepository.incrementViewCount(postId);

            if (updated > 0) {
                log.debug("Atomic Update - 조회수 증가 성공: postId={}", postId);
                return true;
            } else {
                log.warn("Atomic Update - 조회수 증가 실패 (Post 없음): postId={}", postId);
                return false;
            }

        } catch (Exception e) {
            log.error("Atomic Update - 조회수 증가 실패: postId={}, error={}", postId, e.getMessage());
            return false;
        }
    }

    /**
     * 현재 조회수 조회
     */
    @Transactional(readOnly = true)
    public Long getViewCount(Long postId) {
        return postRepository.findById(postId)
            .map(Post::getViewCount)
            .orElse(0L);
    }
}
