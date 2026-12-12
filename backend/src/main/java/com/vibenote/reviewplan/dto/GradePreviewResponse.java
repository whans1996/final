package com.vibenote.reviewplan.dto;

import com.vibenote.reviewplan.ReviewGrade;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Map;

/** 네 평가 버튼의 다음 날짜 (WP-7 AC3). 저장하지 않는다. */
@Schema(description = "복습 평가 미리보기")
public record GradePreviewResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "계획 ID", example = "88")
                long planId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "지금 간격 단계 0~4",
                        example = "2")
                int step,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "목표일(면접일). 다음 날짜가 넘으면 그 전날로 당긴다",
                        example = "2026-12-15")
                LocalDate targetDate,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "평가별 다음 복습 날짜 (AGAIN·HARD·GOOD·EASY)",
                        example =
                                "{\"AGAIN\":\"2026-12-08\",\"HARD\":\"2026-12-14\",\"GOOD\":\"2026-12-21\",\"EASY\":\"2027-01-06\"}")
                Map<ReviewGrade, LocalDate> dates) {}
