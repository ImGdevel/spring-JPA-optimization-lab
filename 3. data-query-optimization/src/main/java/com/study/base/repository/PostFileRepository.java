package com.study.base.repository;

import com.study.base.entity.PostFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostFileRepository extends JpaRepository<PostFile, Long> {

    List<PostFile> findByPostId(Long postId);

    @Query("SELECT pf FROM PostFile pf WHERE pf.post.id IN :postIds")
    List<PostFile> findByPostIds(@Param("postIds") List<Long> postIds);
}
