package com.vibenote.analysis.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 분석 예상 소요 시간 (WP-4 AC21). 최근 DONE 분석 20개(전체 회원, 재실행 포함)의 소요 시간 중앙값. */
@Schema(description = "분석 예상 소요 시간")
public record AnalysisEstimateResponse(
        @Schema(
                        description = "보통 걸리는 시간(초, 완료 시각 − 접수 시각의 중앙값). 표본이 3개 미만이면 null",
                        example = "210",
                        nullable = true)
                Integer typicalSeconds,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "중앙값을 낸 분석 수 (최대 20)",
                        example = "20")
                int sampleSize) {}
