package com.vibenote.team.dto;

import com.vibenote.common.Level;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 멤버의 기준 분석: 이 저장소의 가장 최근 DONE 분석 (T-1a AC7·AC8). */
@Schema(description = "멤버의 기준 분석")
public record TeamProjectAnalysisRefResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "42")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 수준",
                        example = "BEGINNER")
                Level level,
        @Schema(description = "P-1a 버전 번호. 버전이 없으면 null", example = "2", nullable = true)
                Integer versionNumber,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 요청 시각",
                        example = "2026-12-03T11:00:00+09:00")
                OffsetDateTime createdAt) {}
