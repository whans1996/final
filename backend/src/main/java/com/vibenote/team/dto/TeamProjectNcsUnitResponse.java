package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 프로젝트의 능력단위 하나: 푼 멤버들의 기준 분석 문항 중 그 능력단위 카드의 정오 합 (K-2b AC3). */
@Schema(description = "팀 프로젝트 능력단위별 이해도")
public record TeamProjectNcsUnitResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 능력단위 코드",
                        example = "2001020212_23v6")
                String code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "능력단위 이름",
                        example = "인터페이스 구현")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "세분류",
                        example = "응용SW엔지니어링")
                String subClass,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "맞힌 문항 수 합",
                        example = "1")
                int correct,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 수 합", example = "3")
                int total,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "정답률(%, 반올림 정수)",
                        example = "33")
                int correctRate) {}
