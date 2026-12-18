package com.vibenote.analysis.full;

import io.swagger.v3.oas.annotations.media.Schema;

/** 단계 하나의 진행 (analysis_full_runs.phases JSON 항목, AX-1 AC4). JSON에 담으므로 숫자는 래퍼 타입이다. */
@Schema(description = "전체 실행 단계별 진행")
public record PhaseProgress(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        allowableValues = {"DIGEST", "MODULE", "ROUTE", "EXPAND", "EMBED"})
                String phase,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        allowableValues = {"PENDING", "RUNNING", "DONE", "PARTIAL", "SKIPPED"})
                String status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "148") Integer done,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "212") Integer total,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "요약하지 못한 단위 수",
                        example = "0")
                Integer failed) {

    public static PhaseProgress pending(FullRunPhase phase) {
        return new PhaseProgress(phase.name(), "PENDING", 0, 0, 0);
    }
}
