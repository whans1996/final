package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 요청한 멤버와 그 기준 분석 (T-1a AC7, 약한 레이어 → 내 분석 링크). */
@Schema(description = "요청한 멤버")
public record TeamProjectMeResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "회원 ID", example = "3")
                long userId,
        @Schema(description = "내 기준 분석 ID. 없으면 null", example = "42", nullable = true)
                Long analysisId) {}
