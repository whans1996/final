package com.vibenote.analysis.selfexplain;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.concept.selfexplain.SelfExplanationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 파일 단위 내 설명 하나 (본인만, AX-1 AC35). 화면은 PENDING이면 목록을 2초마다 다시 부른다. */
@Schema(description = "파일 단위 내 말로 설명 결과")
public record FileSelfExplanationResponse(
        @Schema(description = "설명 ID", example = "9") long id,
        @Schema(description = "파일 ID", example = "31") long fileId,
        @Schema(description = "처리 상태", example = "DONE") SelfExplanationStatus status,
        @Schema(description = "내 글") String text,
        @Schema(description = "근거로 넣은 줄") List<LineRange> citedLines,
        @Schema(nullable = true, description = "첨삭 결과 (DONE일 때만)") FileSelfExplanationResult result,
        @Schema(nullable = true, description = "실패 코드 (FAILED일 때만)", example = "LLM_502")
                String errorCode,
        @Schema(description = "요청 시각", example = "2026-12-17T10:01:00+09:00")
                OffsetDateTime requestedAt) {

    static FileSelfExplanationResponse from(FileSelfExplanation e) {
        return new FileSelfExplanationResponse(
                e.getId(),
                e.getAnalysisFileId(),
                e.getStatus(),
                e.getText(),
                e.getCitedLines() == null ? List.of() : List.of(e.getCitedLines()),
                e.getStatus() == SelfExplanationStatus.DONE ? e.getResult() : null,
                e.getStatus() == SelfExplanationStatus.FAILED ? e.getErrorCode() : null,
                e.getRequestedAt() == null
                        ? null
                        : e.getRequestedAt().atZone(ClockConfig.ZONE).toOffsetDateTime());
    }
}
