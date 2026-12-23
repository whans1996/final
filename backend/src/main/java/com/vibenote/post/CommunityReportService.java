package com.vibenote.post;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.post.domain.Comment;
import com.vibenote.post.domain.Post;
import com.vibenote.post.dto.CommunityReportResponse;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 커뮤니티 글·댓글 신고와 관리자 대기열 (WP-13b A2 AC23~AC25). 판단 순서는 글(POST_404) → 그 글의 댓글(POST_003, 자리표시 포함) → 내
 * 것(POST_005). 대상이 지워지면 신고도 지워진다: 글은 post_id CASCADE, 댓글은 CommentService가 지운다.
 */
@Service
public class CommunityReportService {

    public static final String POST = "POST";
    public static final String COMMENT = "COMMENT";
    private static final Set<String> TARGET_TYPES = Set.of(POST, COMMENT);

    private final CommunityReportMapper reportMapper;
    private final CommentMapper commentMapper;
    private final UserService userService;
    private final Clock clock;

    public CommunityReportService(
            CommunityReportMapper reportMapper,
            CommentMapper commentMapper,
            UserService userService,
            Clock clock) {
        this.reportMapper = reportMapper;
        this.commentMapper = commentMapper;
        this.userService = userService;
        this.clock = clock;
    }

    @Transactional
    public void reportPost(long postId, long userId, String reason) {
        userService.getActiveMember(userId);
        // 글을 잠가 글 삭제와 겹쳐 FK 오류(500)가 나지 않게 한다 (PR 리뷰)
        if (commentMapper.lockPost(postId) == 0) {
            throw new BusinessException(ErrorCode.POST_404);
        }
        Post post = commentMapper.findPostHeader(postId);
        if (post.getUserId() == userId) {
            throw new BusinessException(ErrorCode.POST_005);
        }
        reportMapper.upsert(userId, POST, postId, postId, reason, now());
    }

    @Transactional
    public void reportComment(long postId, long commentId, long userId, String reason) {
        userService.getActiveMember(userId);
        // 댓글 삭제·자리표시 전환과 한 줄로 세운다. 그 뒤 신고가 다시 생겨 대기열에 지워진 대상이 남지 않게 (PR 리뷰)
        if (commentMapper.lockPost(postId) == 0) {
            throw new BusinessException(ErrorCode.POST_404);
        }
        Comment comment =
                commentMapper
                        .findInPostForUpdate(postId, commentId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.POST_003));
        if (comment.getUserId() == userId) {
            throw new BusinessException(ErrorCode.POST_005);
        }
        reportMapper.upsert(userId, COMMENT, commentId, postId, reason, now());
    }

    @Transactional(readOnly = true)
    public PageResponse<CommunityReportResponse> queue(PageQuery page) {
        long total = reportMapper.countQueue();
        List<CommunityReportResponse> items =
                total == 0
                        ? List.of()
                        : reportMapper.findQueue(page.size(), page.offset()).stream()
                                .map(CommunityReportResponse::from)
                                .toList();
        return PageResponse.of(items, page, total);
    }

    /** 대상의 신고를 모두 지운다 (무시). 없어도 그대로 끝난다 (AC25). */
    @Transactional
    public void dismiss(String targetType, long targetId) {
        if (targetType == null || !TARGET_TYPES.contains(targetType)) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("targetType", "대상 종류는 POST·COMMENT 중 하나예요."));
        }
        reportMapper.deleteByTarget(targetType, targetId);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
