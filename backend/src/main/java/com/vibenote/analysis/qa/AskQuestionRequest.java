package com.vibenote.analysis.qa;

import io.swagger.v3.oas.annotations.media.Schema;

/** 코드 질문 요청 (WP-11 AC18·AC27·AC31, 방·맥락은 FR-1c AC28). 검증은 서비스가 한다 (앞뒤 공백을 지운 길이). */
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
                String presetKey,
        @Schema(
                        description =
                                "이어 물을 대화 ID (WP-15 AC8). 없으면 새 대화. 내 대화·이 분석·답을 받은 턴이 있어야 한다",
                        example = "77",
                        nullable = true)
                Long conversationId,
        @Schema(
                        description =
                                "질문을 보낸 방 (FR-1c AC28). 없으면 context.room, 둘 다 없으면 예전 질문처럼 다룬다",
                        nullable = true)
                QaRoom room,
        @Schema(description = "서랍 맥락 (FR-1 0.2절, FR-1c AC28)", nullable = true)
                QaContext context) {}
