package com.vibenote.analysis.full;

import io.swagger.v3.oas.annotations.media.Schema;

/** 요약 근거 줄 범위 (AX-1 AC11). 실존 검사를 통과한 것만 저장한다. */
@Schema(description = "요약 근거 줄 범위 (실존하는 것만)")
public record Evidence(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "18") Integer startLine,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "31") Integer endLine,
        @Schema(nullable = true, description = "그 범위 안의 이름", example = "create") String symbol) {}
