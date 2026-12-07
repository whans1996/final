package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 최근 4주 오답이 많은 개념 (WP-10 AC27). */
@Schema(description = "약한 개념")
public record WeakConceptResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "개념 카드 ID",
                        example = "101")
                long conceptId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "개념 이름",
                        example = "트랜잭션 격리 수준")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "최근 4주 오답 수",
                        example = "3")
                int wrong) {}
