package com.vibenote.analysis.qa;

import io.swagger.v3.oas.annotations.media.Schema;

/** 코드 질문 요청 (WP-11 AC18·AC27·AC31). 검증은 서비스가 한다 (앞뒤 공백을 지운 길이). */
@Schema(description = "코드 질문 요청")
public record AskQuestionRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문 (앞뒤 공백을 지운 뒤 1~500자)",
                        example = "주문 저장은 어디서 트랜잭션을 거나요?")
                String question,
        @Schema(
                        description = "질문에 붙인 파일 ID (AC27). 그 파일을 볼 수 있어야 한다",
                        example = "4120",
                        nullable = true)
                Long fileId,
        @Schema(description = "붙인 줄 범위 시작 (fileId가 있을 때만, 1부터)", example = "30", nullable = true)
                Integer startLine,
        @Schema(description = "붙인 줄 범위 끝 (포함, startLine 이상)", example = "60", nullable = true)
                Integer endLine,
        @Schema(
                        description = "미리 정한 질문 버튼 (AC31)",
                        allowableValues = {"entry", "storage", "errors"},
                        nullable = true)
                String presetKey) {}
