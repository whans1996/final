package com.vibenote.analysis.concept;

import io.swagger.v3.oas.annotations.media.Schema;

/** 주인이 숨긴 연결 하나 (WP-7 AC28). 되살리기 목록에만 쓴다. */
@Schema(description = "숨긴 개념 연결")
public record HiddenConceptItem(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 ID", example = "31")
                long conceptId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 이름", example = "JWT")
                String name) {}
