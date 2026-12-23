package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 프로젝트의 레이어 하나: 푼 멤버들의 기준 분석 퀴즈 정오 합 (T-1a AC7). */
@Schema(description = "팀 프로젝트 레이어별 이해도")
public record TeamProjectModuleResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "레이어",
                        example = "controller",
                        allowableValues = {
                            "controller",
                            "service",
                            "mapper",
                            "vue",
                            "js",
                            "config",
                            "domain",
                            "other"
                        })
                String layer,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "맞힌 문항 수 합",
                        example = "1")
                int correct,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 수 합", example = "3")
                int total,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "정답률 (0~100, correct ÷ total × 100 반올림)",
                        example = "33")
                int correctRate) {}
