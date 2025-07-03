package com.study.concurrency.service;

import com.study.concurrency.entity.Post;
import com.study.concurrency.entity.PostLike;
import com.study.concurrency.entity.User;
import com.study.concurrency.repository.PostLikeRepository;
import com.study.concurrency.repository.PostRepository;
import com.study.concurrency.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
public class LikeService {

    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final UserRepository userRepository;
    private static final int MAX_RETRY = 3; // 재시도 횟수

    public LikeService(PostRepository postRepository, PostLikeRepository postLikeRepository,
                       UserRepository userRepository) {
        this.postRepository = postRepository;
        this.postLikeRepository = postLikeRepository;
        this.userRepository = userRepository;
    }

    /**
     * Optimistic Lock을 사용한 좋아요 추가
     * - Post의 @Version 필드를 사용하여 동시성 제어
     * - PostLike 엔티티 생성 + Post.likeCount 증가
     * - 충돌 시 재시도
     */
    @Transactional
    public boolean addLikeWithOptimisticLock(Long userId, Long postId) {
        int retryCount = 0;

        while (retryCount < MAX_RETRY) {
            try {
                User user = userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

                Post post = postRepository.findById(postId)
                    .orElseThrow(() -> new IllegalArgumentException("Post not found: " + postId));

                // PostLike 엔티티 생성 - DB 유니크 제약에 의존
                PostLike postLike = PostLike.builder()
                    .user(user)
                    .post(post)
                    .createdAt(LocalDateTime.now())
                    .build();

                // INSERT 시도 - 유니크 제약으로 중복 방지
                postLikeRepository.saveAndFlush(postLike);

                // Post의 likeCount 증가
                post.setLikeCount(post.getLikeCount() + 1);
                postRepository.save(post);

                log.debug("Optimistic Lock - 좋아요 추가 성공: userId={}, postId={}, retryCount={}", userId, postId, retryCount);
                return true;

            } catch (ObjectOptimisticLockingFailureException e) {
                retryCount++;
                log.warn("Optimistic Lock 충돌 발생: userId={}, postId={}, retry={}/{}", userId, postId, retryCount, MAX_RETRY);

                if (retryCount >= MAX_RETRY) {
                    log.error("Optimistic Lock - 최대 재시도 횟수 초과: userId={}, postId={}", userId, postId);
                    return false;
                }

                try {
                    Thread.sleep(50);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            } catch (DataIntegrityViolationException e) {
                // 유니크 제약 위반 (동시에 같은 좋아요 추가 시도)
                log.warn("Optimistic Lock - 유니크 제약 위반 (중복 좋아요): userId={}, postId={}", userId, postId);
                return false;
            }
        }

        return false;
    }

    /**
     * Pessimistic Lock을 사용한 좋아요 추가
     * - Post에 PESSIMISTIC_WRITE Lock 적용
     * - 트랜잭션이 완료될 때까지 다른 트랜잭션 대기
     */
    @Transactional
    public boolean addLikeWithPessimisticLock(Long userId, Long postId) {
        try {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

            Post post = postRepository.findByIdWithPessimisticLock(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found: " + postId));

            // PostLike 엔티티 생성 - DB 유니크 제약에 의존
            PostLike postLike = PostLike.builder()
                .user(user)
                .post(post)
                .createdAt(LocalDateTime.now())
                .build();

            // INSERT 시도 - 유니크 제약으로 중복 방지
            postLikeRepository.saveAndFlush(postLike);

            // Post의 likeCount 증가
            post.setLikeCount(post.getLikeCount() + 1);
            postRepository.save(post);

            log.debug("Pessimistic Lock - 좋아요 추가 성공: userId={}, postId={}", userId, postId);
            return true;

        } catch (DataIntegrityViolationException e) {
            log.warn("Pessimistic Lock - 유니크 제약 위반: userId={}, postId={}", userId, postId);
            // 예외를 잡아서 false 반환 - 트랜잭션은 정상적으로 롤백됨
            return false;
        } catch (Exception e) {
            log.error("Pessimistic Lock - 좋아요 추가 실패: userId={}, postId={}, error={}", userId, postId, e.getMessage());
            return false;
        }
    }

    /**
     * 원자적 업데이트를 사용한 좋아요 추가
     * - PostLike INSERT (유니크 제약으로 중복 방지)
     * - Post.likeCount를 DB 단일 UPDATE로 증가
     * - 가장 빠르고 안전한 방법
     */
    @Transactional
    public boolean addLikeWithAtomicUpdate(Long userId, Long postId) {
        try {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

            Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found: " + postId));

            // PostLike 엔티티 생성 - DB 유니크 제약에 의존
            PostLike postLike = PostLike.builder()
                .user(user)
                .post(post)
                .createdAt(LocalDateTime.now())
                .build();

            // INSERT 시도 - 유니크 제약으로 중복 방지
            postLikeRepository.saveAndFlush(postLike);

            // Post의 likeCount를 원자적으로 증가
            int updated = postRepository.incrementLikeCount(postId);

            if (updated > 0) {
                log.debug("Atomic Update - 좋아요 추가 성공: userId={}, postId={}", userId, postId);
                return true;
            } else {
                log.warn("Atomic Update - likeCount 증가 실패: userId={}, postId={}", userId, postId);
                // PostLike는 추가되었지만 카운트가 증가하지 않은 경우, 데이터 불일치가 발생하므로 예외를 던져 롤백시킵니다.
                throw new IllegalStateException("likeCount update failed but PostLike was created. Transaction will be rolled back.");
            }

        } catch (DataIntegrityViolationException e) {
            log.warn("Atomic Update - 유니크 제약 위반 (중복 좋아요): userId={}, postId={}", userId, postId);
            return false;
        } catch (Exception e) {
            log.error("Atomic Update - 좋아요 추가 실패: userId={}, postId={}, error={}", userId, postId, e.getMessage());
            return false;
        }
    }

    /**
     * 좋아요 취소 (Optimistic Lock)
     */
    @Transactional
    public boolean removeLikeWithOptimisticLock(Long userId, Long postId) {
        int retryCount = 0;

        while (retryCount < MAX_RETRY) {
            try {
                PostLike postLike = postLikeRepository.findByUserIdAndPostId(userId, postId)
                    .orElse(null);

                if (postLike == null) {
                    log.debug("Optimistic Lock - 좋아요 없음: userId={}, postId={}", userId, postId);
                    return false;
                }

                Post post = postRepository.findById(postId)
                    .orElseThrow(() -> new IllegalArgumentException("Post not found: " + postId));

                postLikeRepository.delete(postLike);
                post.setLikeCount(Math.max(0, post.getLikeCount() - 1));
                postRepository.save(post);

                log.debug("Optimistic Lock - 좋아요 취소 성공: userId={}, postId={}", userId, postId);
                return true;

            } catch (ObjectOptimisticLockingFailureException e) {
                retryCount++;
                log.warn("Optimistic Lock 충돌: userId={}, postId={}, retry={}/{}", userId, postId, retryCount, MAX_RETRY);

                if (retryCount >= MAX_RETRY) {
                    return false;
                }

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
     * 현재 좋아요 수 조회
     */
    @Transactional(readOnly = true)
    public Long getLikeCount(Long postId) {
        return postRepository.findById(postId)
            .map(Post::getLikeCount)
            .orElse(0L);
    }

    /**
     * 데이터 정합성 검증 (likeCount == 실제 PostLike 개수)
     */
    @Transactional(readOnly = true)
    public boolean verifyLikeCountIntegrity(Long postId) {
        Post post = postRepository.findById(postId).orElse(null);
        if (post == null) {
            return false;
        }

        long actualCount = postLikeRepository.countByPostId(postId);
        boolean isValid = post.getLikeCount().equals(actualCount);

        if (!isValid) {
            log.error("좋아요 수 불일치: postId={}, likeCount={}, actual={}", postId, post.getLikeCount(), actualCount);
        }

        return isValid;
    }
}