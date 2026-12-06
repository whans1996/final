package com.vibenote.learning.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 처음 온 회원의 세 단계 진행 (WP-7 AC26, B7). 지운 분석도 "해 봤음"으로 센다. */
@Schema(description = "처음 시작 단계 진행")
public record OnboardingResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석을 한 번이라도 요청했는지",
                        example = "true")
                boolean analyzed,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "퀴즈를 한 번이라도 풀었는지",
                        example = "false")
                boolean quizzed,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "복습 계획이 한 번이라도 생겼는지",
                        example = "false")
                boolean reviewed) {}
