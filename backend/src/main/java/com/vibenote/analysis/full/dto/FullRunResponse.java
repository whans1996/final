package com.vibenote.analysis.full.dto;

import com.vibenote.analysis.full.PhaseProgress;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

/** 전체 파일 해설 진행 (AX-1 AC4). */
@Schema(description = "모든 파일 해설 진행")
public record FullRunResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        allowableValues = {
                            "OFF", "PENDING", "RUNNING", "DONE", "PARTIAL", "FAILED"
                        },
                        example = "RUNNING")
                String status,
        @Schema(
                        nullable = true,
                        description = "지금 단계",
                        allowableValues = {"DIGEST", "MODULE", "ROUTE", "EXPAND", "EMBED"},
                        example = "DIGEST")
                String phase,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "단계별 진행 (OFF면 빈 배열)")
                List<PhaseProgress> phases,
        @Schema(nullable = true, description = "쓴 토큰 (주인에게만)", example = "183420") Long tokensUsed,
        @Schema(
                        nullable = true,
                        description = "멈춘 이유 (LLM_BUDGET 하루 예산 소진, STUCK 너무 오래 멈춤 등)",
                        example = "LLM_BUDGET")
                String errorCode,
        @Schema(nullable = true, example = "2026-12-17T10:02:11") LocalDateTime startedAt,
        @Schema(nullable = true, example = "2026-12-17T10:04:40") LocalDateTime updatedAt) {}
