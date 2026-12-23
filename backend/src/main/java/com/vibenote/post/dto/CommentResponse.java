package com.vibenote.post.dto;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.post.domain.Comment;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 댓글 한 개 (F-18 AC1·AC3·AC5·AC7, WP-13b AC7·AC10·AC11 답글·자리표시). */
@Schema(description = "댓글")
public record CommentResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "댓글 ID", example = "101")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내용 (글자 그대로. 화면은 HTML로 해석하지 않는다. 자리표시면 빈 문자열)",
                        example = "같은 클래스 안에서 호출하면 프록시를 거치지 않아서 트랜잭션이 안 걸려요.\n별도 빈으로 빼 보세요.")
                String content,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "작성자 ID (탈퇴한 회원·자리표시면 null)",
                        example = "9")
                Long authorId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "작성자 현재 닉네임 (탈퇴한 회원이면 \"탈퇴한 사용자\", 자리표시면 null)",
                        example = "스프링러버")
                String authorNickname,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "수정한 적이 있는지 (updatedAt이 createdAt보다 뒤)",
                        example = "false")
                boolean edited,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "작성 시각",
                        example = "2026-11-20T14:10:05+09:00")
                OffsetDateTime createdAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "마지막 수정 시각 (수정한 적 없으면 작성 시각)",
                        example = "2026-11-20T14:10:05+09:00")
                OffsetDateTime updatedAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "최상위 댓글 ID (최상위 댓글이면 null). 답글은 한 단계만 있다",
                        example = "101")
                Long parentId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "답을 받은 회원 닉네임 (최상위 댓글·탈퇴한 상대면 null)",
                        example = "코딩새싹")
                String replyToNickname,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "답글이 남아 \"삭제된 댓글입니다\"로 보일 자리표시인지",
                        example = "false")
                boolean deleted) {

    public static CommentResponse from(Comment row) {
        String replyTo =
                row.getReplyToUserId() == null || row.isReplyToWithdrawn()
                        ? null
                        : row.getReplyToNickname();
        OffsetDateTime createdAt = row.getCreatedAt().atZone(ClockConfig.ZONE).toOffsetDateTime();
        OffsetDateTime updatedAt = row.getUpdatedAt().atZone(ClockConfig.ZONE).toOffsetDateTime();
        if (row.isDeleted()) {
            return new CommentResponse(
                    row.getId(),
                    "",
                    null,
                    null,
                    false,
                    createdAt,
                    updatedAt,
                    row.getParentId(),
                    replyTo,
                    true);
        }
        boolean withdrawn = row.isAuthorWithdrawn();
        return new CommentResponse(
                row.getId(),
                row.getContent(),
                withdrawn ? null : row.getUserId(),
                withdrawn ? PostSummaryResponse.WITHDRAWN_NICKNAME : row.getAuthorNickname(),
                row.isEdited(),
                createdAt,
                updatedAt,
                row.getParentId(),
                replyTo,
                false);
    }
}
