package com.study.base.repository;

import com.study.base.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByPostId(Long postId);

    Page<Comment> findByPostId(Long postId, Pageable pageable);

    @Query("SELECT c FROM Comment c JOIN FETCH c.user WHERE c.post.id = :postId")
    List<Comment> findByPostIdWithUser(@Param("postId") Long postId);

    @Query("SELECT DISTINCT c FROM Comment c JOIN FETCH c.user LEFT JOIN FETCH c.commentFiles WHERE c.post.id = :postId")
    List<Comment> findByPostIdWithUserAndFiles(@Param("postId") Long postId);

    @Query("SELECT c FROM Comment c JOIN FETCH c.user WHERE c.post.id = :postId")
    List<Comment> findByPostIdSimple(@Param("postId") Long postId);

    @EntityGraph(attributePaths = {"user", "commentFiles"})
    @Query("SELECT c FROM Comment c WHERE c.id IN :ids")
    List<Comment> findAllWithEntityGraphByIds(@Param("ids") List<Long> ids);

    @Query("SELECT c FROM Comment c WHERE c.post.id IN :postIds")
    List<Comment> findByPostIdIn(@Param("postIds") List<Long> postIds);

    long countByPostId(Long postId);
}