package com.vibenote.concept.selfexplain;

import com.vibenote.common.config.ClockConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 내 설명 하나 (본인만, AC32). 화면은 PENDING이면 2초마다 다시 부른다. */
@Schema(description = "내 말로 설명하기 결과")
public record SelfExplanationResponse(
        @Schema(description = "설명 ID", example = "9") long id,
        @Schema(description = "카드 ID", example = "57") long conceptId,
        @Schema(description = "처리 상태", example = "DONE") SelfExplanationStatus status,
        @Schema(description = "내 글") String text,
        @Schema(nullable = true, description = "결과 (DONE일 때만)") SelfExplanationResult result,
        @Schema(nullable = true, description = "실패 코드 (FAILED일 때만)", example = "LLM_502")
                String errorCode,
        @Schema(description = "요청 시각", example = "2026-12-07T10:01:00+09:00")
                OffsetDateTime requestedAt) {

    static SelfExplanationResponse from(SelfExplanation e) {
        return new SelfExplanationResponse(
                e.getId(),
                e.getConceptId(),
                e.getStatus(),
                e.getText(),
                e.getStatus() == SelfExplanationStatus.DONE ? e.getResult() : null,
                e.getStatus() == SelfExplanationStatus.FAILED ? e.getErrorCode() : null,
                e.getRequestedAt() == null
                        ? null
                        : e.getRequestedAt().atZone(ClockConfig.ZONE).toOffsetDateTime());
    }
}
