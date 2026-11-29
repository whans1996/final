package com.vibenote.learning.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 이어서 풀 퀴즈 하나 (L-1c AC11). */
@Schema(description = "아직 풀지 않은 내 분석 퀴즈")
public record ContinueQuizResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "41")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 제목 → 프로젝트 이름 → \"제목 없는 분석\"",
                        example = "vibenote-backend 인증 흐름")
                String analysisTitle,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "퀴즈 ID", example = "19")
                long quizId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 수", example = "6")
                int questionCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 요청 시각",
                        example = "2026-11-29T20:41:10+09:00")
                OffsetDateTime analysisCreatedAt) {}
