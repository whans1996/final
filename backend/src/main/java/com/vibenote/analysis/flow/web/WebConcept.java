package com.vibenote.analysis.flow.web;

import io.swagger.v3.oas.annotations.media.Schema;

/** 웹 단계에 연결한 개념 카드 (W-1 AC8). 공개(PUBLISHED) 시드 카드만. */
@Schema(description = "웹 단계에 연결한 개념 카드")
public record WebConcept(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 ID", example = "158")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "카드 이름",
                        example = "DispatcherServlet 요청 처리 흐름")
                String name) {}
