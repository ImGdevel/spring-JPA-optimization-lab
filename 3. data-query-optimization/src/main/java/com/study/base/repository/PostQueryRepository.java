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
import static com.study.base.entity.QPostFile.postFile;
import static com.study.base.entity.QCommentFile.commentFile;

@Repository
@RequiredArgsConstructor
public class PostQueryRepository {

    private final JPAQueryFactory queryFactory;

    public List<Post> findAllWithFetchJoin(Pageable pageable) {
        var query = queryFactory
                .selectFrom(post)
                .distinct()
                .leftJoin(post.user, user).fetchJoin()
                .leftJoin(post.comments, comment).fetchJoin()
                .leftJoin(comment.user).fetchJoin();

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset())
                 .limit(pageable.getPageSize());
        }

        return query.fetch();
    }

    public List<Post> findAllWithFetchJoinByIds(List<Long> ids) {
        return queryFactory
                .selectFrom(post)
                .distinct()
                .leftJoin(post.user, user).fetchJoin()
                .leftJoin(post.comments, comment).fetchJoin()
                .leftJoin(comment.user).fetchJoin()
                .where(post.id.in(ids))
                .fetch();
    }

    public List<PostListDTO> findAllAsDTO(Pageable pageable) {
        var query = queryFactory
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
                .groupBy(post.id, user.username, post.title, post.content, post.createdAt);

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset())
                 .limit(pageable.getPageSize());
        }

        return query.fetch();
    }

    public List<PostListDTO> findAllAsDTOWithSubquery(Pageable pageable) {
        var query = queryFactory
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
                .leftJoin(post.user, user);

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset())
                 .limit(pageable.getPageSize());
        }

        return query.fetch();
    }

    public List<Long> findAllIds(Pageable pageable) {
        var query = queryFactory
                .select(post.id)
                .from(post);

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset())
                 .limit(pageable.getPageSize());
        }

        return query.fetch();
    }
}
