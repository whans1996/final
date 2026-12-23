package com.vibenote.quiz.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 문항 숨김 (WP-7 AC19). */
@Schema(description = "문항 숨김")
public record QuestionHiddenRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "true면 숨기고 false면 다시 보인다",
                        example = "true")
                @NotNull(message = "숨길지 정해 주세요.")
                Boolean hidden) {}
