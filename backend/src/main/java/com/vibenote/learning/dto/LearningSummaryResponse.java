package com.vibenote.learning.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 대시보드 학습 현황·이어서 학습 (L-1c AC11). */
@Schema(description = "내 학습 현황과 아직 풀지 않은 퀴즈")
public record LearningSummaryResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "학습함인 공개 카드 수 (프로필 learnedConceptCount와 같은 값)",
                        example = "12")
                long learnedCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "읽음인 공개 카드 수: 퀴즈 문항이 있는데 복습 체크만 한 카드",
                        example = "3")
                long readCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "오답 노트 문항 수 (GET /api/users/me/wrong-notes의 totalCount)",
                        example = "4")
                int wrongNoteCount,
        @Schema(description = "퀴즈 정답률(%, 정수). 푼 퀴즈가 없으면 null", example = "75", nullable = true)
                Integer quizAccuracy,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "아직 풀지 않은 내 분석 퀴즈, 분석 최신순 최대 3개")
                List<ContinueQuizResponse> continueQuizzes,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "아직 풀지 않은 내 분석 퀴즈 전체 수",
                        example = "1")
                int continueTotal,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "처음 시작 단계 진행 (WP-7 AC26)")
                OnboardingResponse onboarding) {}
