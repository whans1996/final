package com.vibenote.post;

import com.vibenote.post.domain.Comment;
import com.vibenote.post.domain.Post;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/post/CommentMapper.xml (F-18). */
@Mapper
public interface CommentMapper {

    boolean existsPost(@Param("postId") long postId);

    /** 글 행을 배타 잠금으로 잡는다 (같은 글의 댓글 작성·삭제·신고를 한 줄로 세움, 작성 중 글이 지워져 FK 오류가 나지 않게). 없으면 0. */
    int lockPost(@Param("postId") long postId);

    /** 알림(NT-1 AC10)에 쓸 글쓴이 id와 제목. id·userId·title만 채운다. */
    Post findPostHeader(@Param("postId") long postId);

    /** 가장 최근 limit개를 최상위 작성순 + 그 답글 작성순으로 (#208, WP-13b AC11). 작성자·답 받은 회원 닉네임·상태를 함께 읽는다. */
    List<Comment> findByPost(@Param("postId") long postId, @Param("limit") int limit);

    /** 자리표시를 뺀 댓글 수 (WP-13b AC10). */
    long countByPost(@Param("postId") long postId);

    /** 작성자 닉네임·상태를 함께 읽는다 (작성·수정 응답용). */
    Optional<Comment> findById(@Param("id") long id);

    /** 그 글에 속한 댓글을 배타 잠금으로 읽는다 (수정·삭제·답글이 겹치지 않게). 없거나 다른 글의 댓글이거나 자리표시면 empty. */
    Optional<Comment> findInPostForUpdate(
            @Param("postId") long postId, @Param("commentId") long commentId);

    /** id를 채운다 (useGeneratedKeys). */
    void insert(Comment comment);

    void updateContent(
            @Param("id") long id,
            @Param("content") String content,
            @Param("updatedAt") LocalDateTime updatedAt);

    void delete(@Param("id") long id);

    /** 행을 배타 잠금으로 잡는다 (자리표시 포함). 없으면 0. */
    int lockComment(@Param("id") long id);

    /** 잠금 읽기(FOR SHARE)라 지금 커밋된 답글을 본다. */
    boolean hasReplies(@Param("id") long id);

    /** 답글이 남은 최상위 댓글을 자리표시로 바꾼다 (WP-13b AC10). */
    void softDelete(@Param("id") long id, @Param("at") LocalDateTime at);

    /** 답글이 하나도 남지 않은 자리표시를 지운다. 자리표시가 아니면 아무것도 하지 않는다. */
    void deleteEmptyPlaceholder(@Param("id") long id);
}
