package com.vibenote.learning.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** 최근 N주 학습 히트맵 (AU-1 AC50). 기록 없는 날(퀴즈·복습 0)은 빼고 보낸다. */
@Schema(description = "최근 N주 날짜별 퀴즈 답·복습 평가 수 (대시보드 히트맵)")
public record LearningHeatmapResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "첫날 = (weeks-1)주 전 월요일 (KST)",
                        example = "2026-09-28")
                LocalDate from,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "끝날 = 오늘 (KST)",
                        example = "2026-12-18")
                LocalDate to,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "퀴즈·복습이 있는 날만 날짜순")
                List<Day> days) {

    @Schema(name = "LearningHeatmapDay", description = "히트맵 하루")
    public record Day(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-12-18")
                    LocalDate date,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "퀴즈 답 수",
                            example = "3")
                    int quiz,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "복습 평가 수",
                            example = "2")
                    int review) {}
}
