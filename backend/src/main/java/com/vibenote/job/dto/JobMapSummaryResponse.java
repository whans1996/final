package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 직무 지도 요약 (WP-8 AC6). */
@Schema(description = "직무 역량 지도 요약")
public record JobMapSummaryResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "역 수 (본선 + 환승역)",
                        example = "16")
                int stationCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "연결 카드가 있는 역 수",
                        example = "11")
                int withCards,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "DONE 역 수",
                        example = "1")
                int done,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "IN_PROGRESS 역 수",
                        example = "1")
                int inProgress,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NOT_STARTED 역 수",
                        example = "9")
                int notStarted,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NO_CARDS 역 수",
                        example = "5")
                int noCards) {}
