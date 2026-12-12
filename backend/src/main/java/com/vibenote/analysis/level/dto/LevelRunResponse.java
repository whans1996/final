package com.vibenote.analysis.level.dto;

import com.vibenote.analysis.level.LevelRun;
import com.vibenote.common.Level;
import com.vibenote.common.config.ClockConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/** 수준 하나의 설명 상태 (WP-6 AC2·AC5). */
@Schema(description = "수준 하나의 설명 상태")
public record LevelRunResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "수준", example = "SENIOR")
                Level level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "ORIGINAL(분석을 요청할 때 고른 수준), NONE(작업 없음), 그 밖은 수준 전환 작업 상태",
                        example = "RUNNING",
                        allowableValues = {
                            "ORIGINAL",
                            "NONE",
                            "PENDING",
                            "RUNNING",
                            "DONE",
                            "FAILED",
                            "CANCELED"
                        })
                String status,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "이 수준에서 만든 단위 수 (개요·파일·흐름 하나씩). DONE이면 지금 기준이라 끝난 뒤 생긴 단위가 있으면"
                                        + " totalUnits보다 작다 (#465)",
                        example = "3")
                int doneUnits,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이번 작업에서 실패한 단위 수",
                        example = "0")
                int failedUnits,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "전체 단위 수 = 1(개요) + 원래 수준 설명이 있는 파일 수 + DONE 흐름 수. DONE이면 지금 기준"
                                        + " (#465)",
                        example = "12")
                int totalUnits,
        @Schema(description = "FAILED일 때 오류 코드", example = "LLM_502", nullable = true)
                String errorCode,
        @Schema(description = "요청 시각", nullable = true) OffsetDateTime requestedAt,
        @Schema(description = "끝난 시각", nullable = true) OffsetDateTime finishedAt) {

    public static LevelRunResponse original(Level level) {
        return new LevelRunResponse(level, "ORIGINAL", 0, 0, 0, null, null, null);
    }

    public static LevelRunResponse none(Level level) {
        return new LevelRunResponse(level, "NONE", 0, 0, 0, null, null, null);
    }

    public static LevelRunResponse from(LevelRun run) {
        return new LevelRunResponse(
                run.getLevel(),
                run.getStatus().name(),
                run.getDoneUnits(),
                run.getFailedUnits(),
                run.getTotalUnits(),
                run.getErrorCode(),
                offset(run.getRequestedAt()),
                offset(run.getFinishedAt()));
    }

    /** 만든 수·전체 수만 바꾼 사본 (#465 DONE 수준의 지금 단위 수). */
    public LevelRunResponse withUnits(int done, int total) {
        return new LevelRunResponse(
                level, status, done, failedUnits, total, errorCode, requestedAt, finishedAt);
    }

    private static OffsetDateTime offset(LocalDateTime time) {
        return time == null ? null : time.atZone(ClockConfig.ZONE).toOffsetDateTime();
    }
}
