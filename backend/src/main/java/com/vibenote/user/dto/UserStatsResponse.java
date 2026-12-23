package com.vibenote.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 학습 통계 (F-03). 프로필에서 누구나 볼 수 있다. */
@Schema(description = "학습 통계")
public record UserStatsResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "완료된 분석 수 (삭제한 분석 제외. 본인이 아니면 공개 분석만, WP-1 AC21)",
                        example = "3")
                long analysisCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "학습한 공개 카드 수 (L-1c 학습함: 그 카드 문항이 열 수 있는 퀴즈에 있으면 마지막 답이 모두 정답, 없으면"
                                        + " 복습 완료나 정답 기록)",
                        example = "12")
                long learnedConceptCount,
        @Schema(description = "퀴즈 정답률(%, 정수). 푼 퀴즈가 없으면 null", example = "75", nullable = true)
                Integer quizAccuracy) {}
