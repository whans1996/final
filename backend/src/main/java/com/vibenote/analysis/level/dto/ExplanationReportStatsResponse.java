package com.vibenote.analysis.level.dto;

import com.vibenote.common.Level;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 관리자 설명 신고·수준 지표 (WP-6 F4 AC25). */
@Schema(description = "설명 신고·수준 지표")
public record ExplanationReportStatsResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "기간 (일)", example = "30")
                int days,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "수준별 지표 (BEGINNER → JUNIOR → SENIOR)"))
                List<LevelStats> levels,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "수준 전환 방향별 DONE 작업 수 (많은 순)"))
                List<SwitchStats> switches) {

    @Schema(description = "한 수준의 지표")
    public record LevelStats(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "수준",
                            example = "BEGINNER")
                    Level level,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "기간 안에 DONE이 된 원래 수준 분석 + DONE 수준 전환 작업 수",
                            example = "14")
                    long explanationSets,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "이유별 신고 수")
                    ReportCounts reports,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description =
                                    "LEVEL_MISMATCH 신고가 하나라도 있는 묶음 / explanationSets (소수 셋째 자리, 묶음이"
                                            + " 0이면 0, 1을 넘지 않음)",
                            example = "0.143")
                    double levelMismatchRate) {}

    @Schema(description = "이유별 신고 수")
    public record ReportCounts(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "코드와 달라요",
                            example = "2")
                    long CODE_MISMATCH,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "이해가 안 돼요",
                            example = "1")
                    long HARD_TO_UNDERSTAND,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "수준이 안 맞아요",
                            example = "3")
                    long LEVEL_MISMATCH) {}

    @Schema(description = "수준 전환 방향")
    public record SwitchStats(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "원래 수준",
                            example = "JUNIOR")
                    Level from,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "만든 수준",
                            example = "BEGINNER")
                    Level to,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "DONE 작업 수",
                            example = "4")
                    long count) {}
}
