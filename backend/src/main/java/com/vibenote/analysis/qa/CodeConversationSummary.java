package com.vibenote.analysis.qa;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 대화 목록 한 줄 (WP-15 AC13). DONE 턴이 있는 대화만. */
@Schema(description = "코드 질문 대화 요약")
public record CodeConversationSummary(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "대화 ID (= 그 대화 첫 질문 ID)",
                        example = "77")
                long conversationId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "제목 (대화의 첫 질문)",
                        example = "주문 저장은 어디서 트랜잭션을 거나요?")
                String title,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "답을 받은 턴 수",
                        example = "2")
                int turns,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "마지막 질문 시각",
                        example = "2026-12-11T14:05:40")
                LocalDateTime lastAskedAt) {}
