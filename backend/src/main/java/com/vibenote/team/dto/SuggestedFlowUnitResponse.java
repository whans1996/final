package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 격차 모듈을 지나는 흐름 단원 (FR-1h AC96). 보는 사람 자신의 기준 분석에 있는 것만 준다. */
@Schema(description = "추천 흐름 단원")
public record SuggestedFlowUnitResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "41") long analysisId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "5") long flowUnitId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "로그인") String title) {}
