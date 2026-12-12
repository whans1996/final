package com.vibenote.reviewplan.dto;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import com.vibenote.learning.dto.MyLearningResponse;
import com.vibenote.reviewplan.ReviewGrade;
import com.vibenote.reviewplan.ReviewPlanDoneVia;
import com.vibenote.reviewplan.ReviewPlanReason;
import com.vibenote.reviewplan.ReviewPlanStatus;
import com.vibenote.reviewplan.domain.ReviewPlan;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** 복습 계획 항목 (F-15 3절 공통 항목). */
@Schema(description = "복습 계획 항목")
public record ReviewPlanItemResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "계획 ID", example = "31")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "복습할 날짜",
                        example = "2026-11-21")
                LocalDate planDate,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "상태 (TODO 할 일, DONE 완료)",
                        example = "TODO")
                ReviewPlanStatus status,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "추가된 이유 (WRONG 퀴즈 오답, WISH 찜, MANUAL 직접 추가, INTERVIEW 면접 피드백, NCS"
                                        + " 능력단위로 담기)",
                        example = "WRONG")
                ReviewPlanReason reason,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "완료 시각 (DONE일 때만, 아니면 null)",
                        example = "2026-11-20T10:00:00+09:00")
                OffsetDateTime doneAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description =
                                "어떻게 완료했는지 (CHECK 체크, QUIZ 퀴즈로 학습함: 정답으로 자동 완료했거나 체크한 카드가 퀴즈로 학습함이"
                                        + " 됨). TODO면 null (L-1c)",
                        example = "CHECK")
                ReviewPlanDoneVia doneVia,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "그 카드의 문항이 지금 열 수 있는 퀴즈에 있는지. true면 체크만으로는 \"읽음\"이고 퀴즈를 맞혀야"
                                        + " 학습함이다 (L-1c)",
                        example = "true")
                boolean quizRequired,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 요약")
                ConceptSummaryResponse concept,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "간격 단계 0~4 (1·3·7·14·30일, WP-7)",
                        example = "2")
                int step,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "복습 평가 (평가로 완료했을 때만, WP-7). 체크·퀴즈 완료 전 계획이면 null",
                        example = "GOOD")
                ReviewGrade grade,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그 카드의 내 학습 시각 (학습함이 된 때, TODO 복습 날짜, WP-7 AC8)")
                MyLearningResponse myLearning) {

    public static ReviewPlanItemResponse of(
            ReviewPlan plan,
            ConceptSummaryResponse concept,
            boolean quizRequired,
            MyLearningResponse myLearning) {
        return new ReviewPlanItemResponse(
                plan.getId(),
                plan.getPlanDate(),
                plan.getStatus(),
                plan.getReason(),
                plan.getDoneAt() == null
                        ? null
                        : plan.getDoneAt().atZone(ClockConfig.ZONE).toOffsetDateTime(),
                plan.getDoneVia(),
                quizRequired,
                concept,
                plan.getStep(),
                plan.getGrade(),
                myLearning == null ? MyLearningResponse.NONE : myLearning);
    }
}
