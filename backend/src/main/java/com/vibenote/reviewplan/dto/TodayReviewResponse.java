package com.vibenote.reviewplan.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** 오늘 복습 (WP-7 AC9): 밀린 TODO + 오늘 TODO, 날짜·id 오름차순. */
@Schema(description = "오늘 복습")
public record TodayReviewResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "오늘 (KST)",
                        example = "2026-12-07")
                LocalDate today,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "항목 수", example = "5")
                int total,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "항목")
                List<TodayReviewItem> items) {}
