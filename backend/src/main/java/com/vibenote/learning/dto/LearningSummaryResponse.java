package com.vibenote.learning.dto;

import com.vibenote.analysis.path.NextConceptResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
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
                OnboardingResponse onboarding,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "오늘·밀린 복습 수 (GET /api/review-plans/today의 totalCount, WP-7 AC27)",
                        example = "4")
                int todayReviewCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "하루 목표량 (WP-7 G8)",
                        example = "3")
                int dailyGoal,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "오늘 확인 수 (퀴즈 답 + 복습 평가, WP-7 AC22)",
                        example = "2")
                int todayCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "연속 학습 일수 (WP-7 AC23)",
                        example = "6")
                int streak,
        @Schema(
                        description = "오늘 연속 학습이 7일이 됐으면 7 (WP-7 AC24, FR-1g AC83에서 7일만 남김)",
                        example = "7",
                        nullable = true)
                Integer milestone,
        @Schema(
                        description = "면접일 (WP-7 AC25). 없거나 지났으면 null",
                        example = "2026-12-15",
                        nullable = true)
                LocalDate targetDate,
        @Schema(
                        description = "면접일 전날까지 잡힌 복습 수 (WP-7 AC25). targetDate가 null이면 null",
                        example = "5",
                        nullable = true)
                Integer plansBeforeTarget,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description =
                                "다음에 배울 개념 (UC-8 L3): 최근 완료 분석 5개 중 학습 경로에 다음 개념이 있는 첫 분석의 그 단계."
                                        + " 없으면 null")
                NextConceptResponse nextConcept,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "오늘 다음으로 잡힌 복습 (UX-7 AC19·AC20): 날짜와 그날 장 수. 잡힌 복습이 없으면 null")
                NextReviewResponse nextReview,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "대시보드 주 지표 \"설명할 수 있는 흐름 n/목표\" (FR-1g AC78·AC79)")
                ExplainableFlowsResponse explainableFlows,
        @Schema(
                        description =
                                "최근 14일(오늘 포함) 퀴즈 정답률(%, 정수). 그 사이 푼 퀴즈가 없으면 null (FR-1g AC80)",
                        example = "80",
                        nullable = true)
                Integer quizAccuracy14d,
        @Schema(
                        description =
                                "최근 14일(오늘 포함) 복습 유지율(%, 정수): 4버튼으로 평가한 복습 중 \"다시\"가 아닌 비율."
                                        + " 평가가 없으면 null (FR-1g AC80)",
                        example = "67",
                        nullable = true)
                Integer reviewRetention14d,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이번 달 남은 쉬는 날(프리즈), 달마다 2개 (FR-1g AC82, 학습 달력과 같은 값)",
                        example = "1")
                int freezesLeft) {

    /** 설명할 수 있는 흐름 (FR-1g AC78·AC79). */
    @Schema(description = "설명할 수 있는 흐름")
    public record ExplainableFlowsResponse(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "내 말로 설명해 통과한 흐름 단원 수 (자동·선택 단원 모두, 같은 단원 한 번)",
                            example = "2")
                    int explained,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "목표: 5개 전에는 5, 5개를 채우면 10, 그 뒤로는 다음 10의 배수",
                            example = "5")
                    int goal) {

        /** 첫 목표 (AC78). */
        public static final int FIRST_GOAL = 5;

        public static ExplainableFlowsResponse of(int explained) {
            int goal = explained < FIRST_GOAL ? FIRST_GOAL : (explained / 10 + 1) * 10;
            return new ExplainableFlowsResponse(explained, goal);
        }
    }

    /** 다음 복습 날짜와 그날 장 수 (UX-7 AC19·AC20). */
    @Schema(description = "다음 복습")
    public record NextReviewResponse(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "복습 날짜 (서울)",
                            example = "2026-12-22")
                    LocalDate date,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "그날 장 수",
                            example = "3")
                    int count) {}
}
