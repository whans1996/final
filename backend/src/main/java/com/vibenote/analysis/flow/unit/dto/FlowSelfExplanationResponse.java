package com.vibenote.analysis.flow.unit.dto;

import com.vibenote.analysis.flow.unit.FlowSelfExplanation;
import com.vibenote.analysis.flow.unit.FlowSelfExplanationResult;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.concept.selfexplain.SelfExplanationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 흐름 내 말로 설명 하나 (본인만, UX-8a 3.7절). PENDING이면 화면이 2초마다 다시 부른다. */
@Schema(description = "흐름 내 말로 설명 결과")
public record FlowSelfExplanationResponse(
        @Schema(description = "설명 ID", example = "931") long id,
        @Schema(description = "흐름 ID", example = "42") long flowUnitId,
        @Schema(description = "처리 상태", example = "DONE") SelfExplanationStatus status,
        @Schema(description = "내 글") String text,
        @Schema(nullable = true, description = "통과 = WRONG 0·MISSING 1 이하·CORRECT 2 이상 (DONE일 때만)")
                Boolean passed,
        @Schema(nullable = true, description = "첨삭 결과 (DONE일 때만)") FlowSelfExplanationResult result,
        @Schema(nullable = true, description = "실패 코드 (FAILED일 때만)", example = "LLM_502")
                String errorCode,
        @Schema(description = "요청 시각", example = "2026-12-21T14:02:11+09:00")
                OffsetDateTime requestedAt) {

    public static FlowSelfExplanationResponse from(FlowSelfExplanation e) {
        boolean done = e.getStatus() == SelfExplanationStatus.DONE;
        return new FlowSelfExplanationResponse(
                e.getId(),
                e.getFlowUnitId(),
                e.getStatus(),
                e.getText(),
                done ? e.getPassed() : null,
                done ? e.getResult() : null,
                e.getStatus() == SelfExplanationStatus.FAILED ? e.getErrorCode() : null,
                e.getRequestedAt() == null
                        ? null
                        : e.getRequestedAt().atZone(ClockConfig.ZONE).toOffsetDateTime());
    }
}
