package com.study.base.repository;

import com.study.base.entity.CommentFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentFileRepository extends JpaRepository<CommentFile, Long> {

    List<CommentFile> findByCommentId(Long commentId);

    @Query("SELECT cf FROM CommentFile cf WHERE cf.comment.id IN :commentIds")
    List<CommentFile> findByCommentIds(@Param("commentIds") List<Long> commentIds);
}
