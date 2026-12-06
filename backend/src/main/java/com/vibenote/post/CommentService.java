package com.vibenote.post;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.notification.NotificationService;
import com.vibenote.notification.NotificationType;
import com.vibenote.post.domain.Comment;
import com.vibenote.post.domain.Post;
import com.vibenote.post.dto.CommentListResponse;
import com.vibenote.post.dto.CommentRequest;
import com.vibenote.post.dto.CommentResponse;
import com.vibenote.user.UserService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 커뮤니티 댓글 (F-18). 쓰기는 모두 활성 회원인지 먼저 본다 (탈퇴 전에 받은 Access 토큰은 여기서 AUTH_401). 수정·삭제의 판단 순서는
 * 글(POST_404) → 그 글의 댓글(POST_003) → 작성자(POST_004) → 형식 검증(400)이다. 피드 활동은 남기지 않고, 최상위 댓글은 글쓴이에게(NT-1
 * AC10), 답글은 답을 받은 댓글 작성자에게(REPLY, WP-13b AC9) 알린다. 답글은 1단계라 답글에 답하면 그 답글의 최상위 아래에 붙는다 (AC7). 답글이
 * 남은 최상위 댓글을 지우면 자리표시로 남기고, 그 마지막 답글이 지워지면 자리표시도 지운다 (AC10).
 */
@Service
public class CommentService {

    /** 목록 응답 크기 안전장치 (spec AC2). 더 많으면 최근 것만 보내고 total로 알린다 (#208: 새 댓글이 보여야 한다). */
    static final int MAX_COMMENTS = 200;

    private final CommentMapper commentMapper;
    private final CommunityReportMapper reportMapper;
    private final UserService userService;
    private final NotificationService notificationService;
    private final Validator validator;
    private final Clock clock;

    public CommentService(
            CommentMapper commentMapper,
            CommunityReportMapper reportMapper,
            UserService userService,
            NotificationService notificationService,
            Validator validator,
            Clock clock) {
        this.commentMapper = commentMapper;
        this.reportMapper = reportMapper;
        this.userService = userService;
        this.notificationService = notificationService;
        this.validator = validator;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CommentListResponse list(long postId) {
        if (!commentMapper.existsPost(postId)) {
            throw new BusinessException(ErrorCode.POST_404);
        }
        List<CommentResponse> items =
                commentMapper.findByPost(postId, MAX_COMMENTS).stream()
                        .map(CommentResponse::from)
                        .toList();
        return new CommentListResponse(items, commentMapper.countByPost(postId));
    }

    /** 글쓴이에게 댓글 알림 (NT-1 AC10). 자기 글이면 notify가 거른다. 글은 lockPost가 잠그고 있다. */
    private void notifyAuthor(long postId, long commenterId) {
        Post post = commentMapper.findPostHeader(postId);
        notificationService.notify(
                post.getUserId(),
                NotificationType.COMMENT,
                commenterId,
                "회원님의 글에 댓글을 남겼어요 · " + NotificationService.clip(post.getTitle(), 40),
                "/community/" + postId);
    }

    /** 답을 받은 댓글 작성자에게 REPLY 알림 (WP-13b AC9). 자기 댓글이면·REPLY를 껐으면 notify가 거른다. */
    private void notifyReplied(long postId, long replyId, long recipientId, long replierId) {
        Post post = commentMapper.findPostHeader(postId);
        notificationService.notify(
                recipientId,
                NotificationType.REPLY,
                replierId,
                "회원님의 댓글에 답글을 남겼어요 · " + NotificationService.clip(post.getTitle(), 40),
                "/community/" + postId + "#comment-" + replyId);
    }

    /**
     * 본문 형식은 Controller의 {@code @Valid}가 이미 검증했다. 남의 글·자기 글 모두 쓸 수 있다. parentId가 있으면 그 댓글(같은 글,
     * 자리표시 아님)을 잠가 읽고, 답글이면 그 최상위 아래에 붙인다 (WP-13b AC7·AC8).
     */
    @Transactional
    public CommentResponse create(long postId, long userId, CommentRequest request) {
        userService.getActiveMember(userId);
        if (commentMapper.lockPost(postId) == 0) {
            throw new BusinessException(ErrorCode.POST_404);
        }
        if (request.parentId() == null) {
            Comment comment = new Comment(postId, userId, request.content(), now());
            commentMapper.insert(comment);
            notifyAuthor(postId, userId);
            return getResponse(comment.getId());
        }
        Comment target =
                commentMapper
                        .findInPostForUpdate(postId, request.parentId())
                        .orElseThrow(() -> new BusinessException(ErrorCode.POST_003));
        long rootId = target.getParentId() != null ? target.getParentId() : target.getId();
        Comment reply =
                new Comment(postId, userId, request.content(), rootId, target.getUserId(), now());
        commentMapper.insert(reply);
        notifyReplied(postId, reply.getId(), target.getUserId(), userId);
        return getResponse(reply.getId());
    }

    /**
     * 남의 댓글에 잘못된 본문을 보내도 403이 먼저라, 형식 검증을 작성자 확인 뒤 여기서 한다. 내용이 같으면 바꾸지 않아 updated_at(edited)도 그대로다
     * (AC7). updated_at은 DB 세션 시간대와 무관하게 서비스 시각으로 채운다.
     */
    @Transactional
    public CommentResponse update(
            long postId, long commentId, long userId, CommentRequest request) {
        userService.getActiveMember(userId);
        Comment comment = getOwnComment(postId, commentId, userId);
        validate(request);
        if (!request.content().equals(comment.getContent())) {
            commentMapper.updateContent(commentId, request.content(), now());
        }
        return getResponse(commentId);
    }

    /**
     * 답글이 남은 최상위 댓글은 자리표시로 남기고, 그 밖에는 행을 지운다. 답글을 지우면 최상위를 먼저 잠그고, 그 최상위가 자리표시이고 남은 답글이 없으면 함께 지운다
     * (WP-13b AC10).
     */
    @Transactional
    public void delete(long postId, long commentId, long userId, boolean admin) {
        userService.getActiveMember(userId);
        // 글을 먼저 잠가 같은 글의 답글 작성과 한 줄로 세운다. 그래야 아래 hasReplies(잠금 읽기)가 방금 커밋된 답글을 보고,
        // 답글이 달린 댓글을 행째 지워 새 답글이 CASCADE로 사라지는 일이 없다 (PR 리뷰)
        if (commentMapper.lockPost(postId) == 0) {
            throw new BusinessException(ErrorCode.POST_404);
        }
        Comment comment = getOwnComment(postId, commentId, userId, admin);
        // 자리표시가 되든 행이 지워지든 그 댓글의 신고는 대기열에서 뺀다 (WP-13b AC25)
        reportMapper.deleteByTarget(CommunityReportService.COMMENT, commentId);
        Long parentId = comment.getParentId();
        if (parentId == null) {
            if (commentMapper.hasReplies(commentId)) {
                commentMapper.softDelete(commentId, now());
            } else {
                commentMapper.delete(commentId);
            }
            return;
        }
        commentMapper.lockComment(parentId);
        commentMapper.delete(commentId);
        commentMapper.deleteEmptyPlaceholder(parentId);
    }

    private Comment getOwnComment(long postId, long commentId, long userId) {
        return getOwnComment(postId, commentId, userId, false);
    }

    /** admin이면 남의 댓글도 통과한다 (WP-13b AC22, 삭제만). */
    private Comment getOwnComment(long postId, long commentId, long userId, boolean admin) {
        if (!commentMapper.existsPost(postId)) {
            throw new BusinessException(ErrorCode.POST_404);
        }
        Comment comment =
                commentMapper
                        .findInPostForUpdate(postId, commentId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.POST_003));
        if (comment.getUserId() != userId && !admin) {
            throw new BusinessException(ErrorCode.POST_004);
        }
        return comment;
    }

    /** {@code @Valid}와 같은 제약을 직접 검증하고 같은 형식({@code COMMON_400}, 필드별 details)으로 던진다. */
    private void validate(CommentRequest request) {
        Set<ConstraintViolation<CommentRequest>> violations = validator.validate(request);
        if (violations.isEmpty()) return;
        Map<String, String> details = new LinkedHashMap<>();
        violations.forEach(
                v -> details.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        throw new BusinessException(ErrorCode.COMMON_400, details);
    }

    private CommentResponse getResponse(long commentId) {
        return commentMapper
                .findById(commentId)
                .map(CommentResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_003));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
