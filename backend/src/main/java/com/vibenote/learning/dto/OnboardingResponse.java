package com.vibenote.learning.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 처음 온 회원의 시작 단계 진행 (WP-7 AC26, B7). 끝난(DONE) 분석은 지웠어도 "해 봤음"으로 센다 (이슈 466). */
@Schema(description = "처음 시작 단계 진행")
public record OnboardingResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "끝난(DONE) 분석이 하나라도 있는지 (지운 것 포함, 실패·진행 중은 세지 않음)",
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
                boolean reviewed,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "흐름 단원을 하나라도 따라 읽었는지 (FR-1g AC84 첫 여정)",
                        example = "false")
                boolean flowRead,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "흐름 단원을 하나라도 내 말로 설명해 통과했는지 (FR-1g AC84 첫 여정)",
                        example = "false")
                boolean flowExplained,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "복습을 하나라도 끝냈는지 (FR-1g AC84 첫 여정 \"오늘의 길 복습 하나\")",
                        example = "false")
                boolean reviewDone) {}
