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
import static com.study.base.entity.QFile.file;

@Repository
@RequiredArgsConstructor
public class CommentQueryRepository {

    private final JPAQueryFactory queryFactory;

    public List<Comment> findByPostIdWithFetchJoin(Long postId, Pageable pageable) {
        return queryFactory
                .selectFrom(comment)
                .distinct()
                .leftJoin(comment.user, user).fetchJoin()
                .leftJoin(comment.files, file).fetchJoin()
                .where(comment.post.id.eq(postId))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }

    public List<Comment> findByPostIdWithFetchJoinByIds(List<Long> ids) {
        return queryFactory
                .selectFrom(comment)
                .distinct()
                .leftJoin(comment.user, user).fetchJoin()
                .leftJoin(comment.files, file).fetchJoin()
                .where(comment.id.in(ids))
                .fetch();
    }

    public List<CommentListDTO> findByPostIdAsDTO(Long postId, Pageable pageable) {
        return queryFactory
                .select(Projections.constructor(CommentListDTO.class,
                        comment.id,
                        user.username,
                        comment.content,
                        comment.createdAt,
                        file.count().intValue()
                ))
                .from(comment)
                .leftJoin(comment.user, user)
                .leftJoin(comment.files, file)
                .where(comment.post.id.eq(postId))
                .groupBy(comment.id, user.username, comment.content, comment.createdAt)
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }

    public List<Long> findIdsByPostId(Long postId, Pageable pageable) {
        return queryFactory
                .select(comment.id)
                .from(comment)
                .where(comment.post.id.eq(postId))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }
}
