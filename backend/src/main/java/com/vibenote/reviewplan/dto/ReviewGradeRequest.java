package com.vibenote.reviewplan.dto;

import com.vibenote.reviewplan.ReviewGrade;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 복습 평가 요청 (WP-7 AC1). */
@Schema(description = "복습 평가 요청")
public record ReviewGradeRequest(
        @NotNull(message = "기억 정도(grade)를 골라 주세요.")
                @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "평가 (AGAIN 다시 1일 · HARD 어려움 간격 유지 · GOOD 알았음 다음 단계 · EASY 쉬움 두 단계)",
                        example = "GOOD")
                ReviewGrade grade) {}
