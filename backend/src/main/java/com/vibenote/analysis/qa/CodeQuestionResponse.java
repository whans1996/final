package com.vibenote.analysis.qa;

import com.vibenote.common.config.ClockConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 코드 질문과 답 (WP-11 AC18, 대화 id는 WP-15 AC8). */
@Schema(description = "코드 질문과 답")
public record CodeQuestionResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "질문 ID", example = "77")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "대화 ID (= 그 대화 첫 질문 ID). 이어 물을 때 요청의 conversationId로 보낸다 (WP-15)",
                        example = "77")
                long conversationId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문",
                        example = "주문 저장은 어디서 트랜잭션을 거나요?")
                String question,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "답. 근거 문장 끝의 [k]는 citations의 k번째(1부터). found가 false면 안내 문구",
                        example =
                                "OrderService.create에 붙은 @Transactional이 저장과 재고 차감을 한 트랜잭션으로 묶습니다"
                                        + " [1].")
                String answer,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "코드에서 근거를 찾았는지. false면 citations가 비어 있다",
                        example = "true")
                boolean found,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "출처 (파일:줄 범위, 최대 5개)")
                List<Citation> citations,
        @Schema(
                        description = "미리 정한 질문 버튼",
                        allowableValues = {"entry", "storage", "errors"},
                        nullable = true)
                String presetKey,
        @Schema(description = "질문을 보낸 방 (FR-1c AC28). 예전 질문은 null", nullable = true) QaRoom room,
        @Schema(description = "질문에 붙은 서랍 맥락 (FR-1c AC28). 예전 질문은 null", nullable = true)
                QaContext context,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문한 시각",
                        example = "2026-12-10T14:03:11+09:00")
                OffsetDateTime createdAt) {

    static CodeQuestionResponse from(CodeQuestion q) {
        return new CodeQuestionResponse(
                q.getId(),
                q.getThreadId() == null ? q.getId() : q.getThreadId(),
                q.getQuestion(),
                q.getAnswer(),
                q.isFound(),
                q.citationList(),
                q.getPresetKey(),
                q.getRoom(),
                q.getContext(),
                q.getCreatedAt() == null
                        ? null
                        : q.getCreatedAt().atZone(ClockConfig.ZONE).toOffsetDateTime());
    }
}
