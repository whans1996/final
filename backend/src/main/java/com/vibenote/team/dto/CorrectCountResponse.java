package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 맞힌 수와 문항 수 (T-1a AC7 내 담당·안 만든 부분). */
@Schema(description = "맞힌 수 / 문항 수")
public record CorrectCountResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "맞힌 문항 수", example = "1")
                int correct,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 수", example = "2")
                int total) {}
