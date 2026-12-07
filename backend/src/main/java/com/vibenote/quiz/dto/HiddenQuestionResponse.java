package com.vibenote.quiz.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 주인이 숨긴 문항 (WP-7 AC19). 다시 보이게 할 수 있도록 질문만 준다. */
@Schema(description = "숨긴 문항")
public record HiddenQuestionResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 ID", example = "22")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문",
                        example = "JWT 서명은 무엇을 막나요?")
                String question) {}
