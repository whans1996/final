package com.vibenote.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** 글·댓글 신고 요청 (WP-13b AC23). */
@Schema(description = "글·댓글 신고 요청")
public record CommunityReportRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "신고 사유",
                        allowableValues = {"SPAM", "ABUSE", "PRIVACY", "OTHER"},
                        example = "SPAM")
                @NotNull(message = REASON_MESSAGE)
                @Pattern(regexp = "SPAM|ABUSE|PRIVACY|OTHER", message = REASON_MESSAGE)
                String reason) {

    public static final String REASON_MESSAGE = "신고 사유는 SPAM·ABUSE·PRIVACY·OTHER 중 하나예요.";
}
