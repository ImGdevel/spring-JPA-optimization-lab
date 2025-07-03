package com.study.concurrency.repository;

import com.study.concurrency.entity.Post;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {

    @Query("SELECT p FROM Post p JOIN FETCH p.user")
    List<Post> findAllWithUser();

    @Query("SELECT DISTINCT p FROM Post p JOIN FETCH p.user LEFT JOIN FETCH p.comments c LEFT JOIN FETCH c.user WHERE p.id IN :ids")
    List<Post> findAllWithUserAndCommentsByIds(java.util.List<Long> ids);

    @Query("SELECT p FROM Post p JOIN FETCH p.user")
    List<Post> findAllWithUserPaginated(org.springframework.data.domain.Pageable pageable);

    @EntityGraph(attributePaths = {"user", "comments", "comments.user"})
    @Query("SELECT p FROM Post p WHERE p.id IN :ids")
    List<Post> findAllWithEntityGraphByIds(java.util.List<Long> ids);

    List<Post> findByUserId(Long userId);

    // 동시성 제어를 위한 메서드들

    /**
     * Pessimistic Write Lock으로 Post 조회
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Post p WHERE p.id = :id")
    Optional<Post> findByIdWithPessimisticLock(@Param("id") Long id);

    /**
     * Pessimistic Read Lock으로 Post 조회
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT p FROM Post p WHERE p.id = :id")
    Optional<Post> findByIdWithPessimisticReadLock(@Param("id") Long id);

    /**
     * 조회수를 원자적으로 증가시키는 쿼리
     * clearAutomatically = true: 쿼리 실행 후 영속성 컨텍스트를 자동으로 clear
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Post p SET p.viewCount = p.viewCount + 1 WHERE p.id = :id")
    int incrementViewCount(@Param("id") Long id);

    /**
     * 좋아요 수를 원자적으로 증가시키는 쿼리
     * clearAutomatically = true: 쿼리 실행 후 영속성 컨텍스트를 자동으로 clear
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Post p SET p.likeCount = p.likeCount + 1 WHERE p.id = :id")
    int incrementLikeCount(@Param("id") Long id);

    /**
     * 좋아요 수를 원자적으로 감소시키는 쿼리
     * clearAutomatically = true: 쿼리 실행 후 영속성 컨텍스트를 자동으로 clear
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Post p SET p.likeCount = p.likeCount - 1 WHERE p.id = :id AND p.likeCount > 0")
    int decrementLikeCount(@Param("id") Long id);
}
