package com.vibenote.analysis.level.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 저장한 신고 이유 (WP-6 AC18). */
@Schema(description = "저장한 신고")
public record ExplanationReportResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "신고 이유",
                        example = "LEVEL_MISMATCH",
                        allowableValues = {"CODE_MISMATCH", "HARD_TO_UNDERSTAND", "LEVEL_MISMATCH"})
                String reason) {}
