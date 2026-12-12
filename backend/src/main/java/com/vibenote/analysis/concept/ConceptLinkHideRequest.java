package com.vibenote.analysis.concept;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 개념 연결 숨기기·되살리기 (WP-7 AC28). */
@Schema(description = "개념 연결 숨기기")
public record ConceptLinkHideRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "true면 숨기고 false면 되살린다",
                        example = "true")
                @NotNull(message = "hidden을 보내 주세요.")
                Boolean hidden) {}
