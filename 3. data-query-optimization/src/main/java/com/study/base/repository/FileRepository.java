package com.study.base.repository;

import com.study.base.entity.File;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FileRepository extends JpaRepository<File, Long> {

    List<File> findByPostId(Long postId);

    List<File> findByCommentId(Long commentId);

    @Query("SELECT f FROM File f WHERE f.post.id IN :postIds")
    List<File> findByPostIds(@Param("postIds") List<Long> postIds);

    @Query("SELECT f FROM File f WHERE f.comment.id IN :commentIds")
    List<File> findByCommentIds(@Param("commentIds") List<Long> commentIds);
}
