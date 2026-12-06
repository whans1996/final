package com.vibenote.reviewplan.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 선수 개념 하나 (WP-7 G9). */
@Schema(description = "선수 개념")
public record PrerequisiteItem(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 ID", example = "12")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이름",
                        example = "HTTP 헤더")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내가 학습함인지",
                        example = "true")
                boolean learned) {}
