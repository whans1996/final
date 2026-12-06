package com.vibenote.reviewplan.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 내 문항 하나 (WP-7 I5). 본인만 보므로 정답을 함께 준다. */
@Schema(description = "내 문항")
public record MyQuestionItem(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 ID", example = "4")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "유형 (OX·MCQ)",
                        example = "OX")
                String type,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "질문") String question,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "선지 (OX 2개, MCQ 4개)")
                List<String> choices,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "정답 위치 (0부터)",
                        example = "0")
                int answerIndex,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true, description = "해설")
                String explanation) {}
