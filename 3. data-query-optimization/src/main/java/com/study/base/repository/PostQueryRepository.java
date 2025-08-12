package com.study.base.repository;

import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.study.base.dto.PostListDTO;
import com.study.base.entity.Post;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

import static com.study.base.entity.QPost.post;
import static com.study.base.entity.QComment.comment;
import static com.study.base.entity.QUser.user;
import static com.study.base.entity.QFile.file;

@Repository
@RequiredArgsConstructor
public class PostQueryRepository {

    private final JPAQueryFactory queryFactory;

    public List<Post> findAllWithFetchJoin(Pageable pageable) {
        return queryFactory
                .selectFrom(post)
                .distinct()
                .leftJoin(post.user, user).fetchJoin()
                .leftJoin(post.comments, comment).fetchJoin()
                .leftJoin(comment.user).fetchJoin()
                .leftJoin(post.files, file).fetchJoin()
                .leftJoin(comment.files).fetchJoin()
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }

    public List<Post> findAllWithFetchJoinByIds(List<Long> ids) {
        return queryFactory
                .selectFrom(post)
                .distinct()
                .leftJoin(post.user, user).fetchJoin()
                .leftJoin(post.comments, comment).fetchJoin()
                .leftJoin(comment.user).fetchJoin()
                .leftJoin(post.files, file).fetchJoin()
                .leftJoin(comment.files).fetchJoin()
                .where(post.id.in(ids))
                .fetch();
    }

    public List<PostListDTO> findAllAsDTO(Pageable pageable) {
        return queryFactory
                .select(Projections.constructor(PostListDTO.class,
                        post.id,
                        user.username,
                        post.title,
                        post.content,
                        post.createdAt,
                        comment.count().intValue()
                ))
                .from(post)
                .leftJoin(post.user, user)
                .leftJoin(post.comments, comment)
                .groupBy(post.id, user.username, post.title, post.content, post.createdAt)
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }

    public List<PostListDTO> findAllAsDTOWithSubquery(Pageable pageable) {
        return queryFactory
                .select(Projections.constructor(PostListDTO.class,
                        post.id,
                        user.username,
                        post.title,
                        post.content,
                        post.createdAt,
                        queryFactory
                                .select(comment.count().intValue())
                                .from(comment)
                                .where(comment.post.id.eq(post.id))
                ))
                .from(post)
                .leftJoin(post.user, user)
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }

    public List<Long> findAllIds(Pageable pageable) {
        return queryFactory
                .select(post.id)
                .from(post)
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }
}
