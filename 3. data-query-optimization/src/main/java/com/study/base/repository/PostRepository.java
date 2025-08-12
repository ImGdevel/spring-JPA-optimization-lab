package com.study.base.repository;

import com.study.base.entity.Post;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {

    @Query("SELECT p FROM Post p JOIN FETCH p.user")
    List<Post> findAllWithUser();

    @Query("SELECT DISTINCT p FROM Post p JOIN FETCH p.user LEFT JOIN FETCH p.comments c LEFT JOIN FETCH c.user WHERE p.id IN :ids")
    List<Post> findAllWithUserAndCommentsByIds(java.util.List<Long> ids);

    @Query("SELECT DISTINCT p FROM Post p JOIN FETCH p.user LEFT JOIN FETCH p.comments")
    List<Post> findAllWithUserAndComments();

    @Query("SELECT p FROM Post p JOIN FETCH p.user")
    List<Post> findAllWithUserPaginated(org.springframework.data.domain.Pageable pageable);

    @EntityGraph(attributePaths = {"user", "comments", "comments.user", "files", "comments.files"})
    @Query("SELECT DISTINCT p FROM Post p WHERE p.id IN :ids")
    List<Post> findAllWithEntityGraphByIds(java.util.List<Long> ids);

    List<Post> findByUserId(Long userId);
}
