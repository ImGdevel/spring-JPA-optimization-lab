package com.study.base.repository;

import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.study.base.dto.CommentListDTO;
import com.study.base.entity.Comment;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

import static com.study.base.entity.QComment.comment;
import static com.study.base.entity.QUser.user;
import static com.study.base.entity.QCommentFile.commentFile;

@Repository
@RequiredArgsConstructor
public class CommentQueryRepository {

    private final JPAQueryFactory queryFactory;

    public List<Comment> findByPostIdWithFetchJoin(Long postId, Pageable pageable) {
        var query = queryFactory
                .selectFrom(comment)
                .distinct()
                .leftJoin(comment.user, user).fetchJoin()
                .leftJoin(comment.commentFiles, commentFile).fetchJoin()
                .where(comment.post.id.eq(postId));

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset())
                 .limit(pageable.getPageSize());
        }

        return query.fetch();
    }

    public List<Comment> findByPostIdWithFetchJoinByIds(List<Long> ids) {
        return queryFactory
                .selectFrom(comment)
                .distinct()
                .leftJoin(comment.user, user).fetchJoin()
                .leftJoin(comment.commentFiles, commentFile).fetchJoin()
                .where(comment.id.in(ids))
                .fetch();
    }

    public List<CommentListDTO> findByPostIdAsDTO(Long postId, Pageable pageable) {
        var query = queryFactory
                .select(Projections.constructor(CommentListDTO.class,
                        comment.id,
                        user.username,
                        comment.content,
                        comment.createdAt,
                        commentFile.count().intValue()
                ))
                .from(comment)
                .leftJoin(comment.user, user)
                .leftJoin(comment.commentFiles, commentFile)
                .where(comment.post.id.eq(postId))
                .groupBy(comment.id, user.username, comment.content, comment.createdAt);

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset())
                 .limit(pageable.getPageSize());
        }

        return query.fetch();
    }

    public List<Long> findIdsByPostId(Long postId, Pageable pageable) {
        var query = queryFactory
                .select(comment.id)
                .from(comment)
                .where(comment.post.id.eq(postId));

        if (pageable.isPaged()) {
            query.offset(pageable.getOffset())
                 .limit(pageable.getPageSize());
        }

        return query.fetch();
    }
}
