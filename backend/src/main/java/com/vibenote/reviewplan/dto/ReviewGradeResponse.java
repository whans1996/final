package com.vibenote.reviewplan.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 평가 결과: 완료한 계획과 새로 생긴 다음 회차 (WP-7 AC1). 되돌리기(AC4)는 {@code nextPlan}이 null이다. */
@Schema(description = "복습 평가 결과")
public record ReviewGradeResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "평가한(되돌린) 계획")
                ReviewPlanItemResponse plan,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "평가로 생긴 다음 회차 TODO. 되돌리기 응답이면 null")
                ReviewPlanItemResponse nextPlan) {}
