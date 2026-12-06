package com.vibenote.post.dto;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.post.domain.CommunityReportRow;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** 신고 대기열 한 행 (대상별, WP-13b AC24). */
@Schema(description = "신고 대기열 항목 (대상별로 묶음)")
public record CommunityReportResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "대상 종류",
                        allowableValues = {"POST", "COMMENT"},
                        example = "COMMENT")
                String targetType,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "대상 ID", example = "140")
                long targetId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "대상이 속한 글 ID (글이면 targetId와 같다)",
                        example = "12")
                long postId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "글이면 제목, 댓글이면 본문 앞 80자",
                        example = "광고 링크 ...")
                String excerpt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "작성자 ID (탈퇴한 회원이면 null)",
                        example = "44")
                Long authorId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "작성자 닉네임 (탈퇴한 회원이면 \"탈퇴한 사용자\")",
                        example = "홍보봇")
                String authorNickname,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "신고 수", example = "3")
                long reportCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "사유별 신고 수 (0인 사유는 빠진다)",
                        example = "{\"SPAM\": 2, \"ABUSE\": 1}")
                Map<String, Long> reasons,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "최근 신고 시각",
                        example = "2026-12-08T10:00:00+09:00")
                OffsetDateTime lastReportedAt) {

    public static CommunityReportResponse from(CommunityReportRow row) {
        Map<String, Long> reasons = new LinkedHashMap<>();
        putIfPositive(reasons, "SPAM", row.getSpamCount());
        putIfPositive(reasons, "ABUSE", row.getAbuseCount());
        putIfPositive(reasons, "PRIVACY", row.getPrivacyCount());
        putIfPositive(reasons, "OTHER", row.getOtherCount());
        boolean withdrawn = row.isAuthorWithdrawn();
        return new CommunityReportResponse(
                row.getTargetType(),
                row.getTargetId(),
                row.getPostId(),
                row.getExcerpt(),
                withdrawn ? null : row.getAuthorId(),
                withdrawn ? PostSummaryResponse.WITHDRAWN_NICKNAME : row.getAuthorNickname(),
                row.getReportCount(),
                reasons,
                row.getLastReportedAt().atZone(ClockConfig.ZONE).toOffsetDateTime());
    }

    private static void putIfPositive(Map<String, Long> map, String key, long value) {
        if (value > 0) map.put(key, value);
    }
}
