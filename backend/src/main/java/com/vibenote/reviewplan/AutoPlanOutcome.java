package com.vibenote.reviewplan;

import com.vibenote.reviewplan.ReviewPlanService.WrongResult;
import java.time.LocalDate;

/**
 * 자동 복습(퀴즈 오답 WRONG, 면접 피드백 INTERVIEW) 하나의 처리 결과. 퀴즈(L-1c AC4~AC6)와 면접 피드백(I-1b AC5)이 같은 판정을 쓴다
 * (#321). 응답 DTO는 이것을 감싸기만 한다.
 *
 * @param action 복습 처리
 * @param planDate 관련 복습 계획 날짜. NO_CARD면 null
 */
public record AutoPlanOutcome(ReviewAction action, LocalDate planDate) {

    /**
     * 틀린(면접에서는 빠졌거나 잘못 이해한) 개념 하나의 복습 처리.
     *
     * @param result 복습 추가 결과. 카드가 없거나 숨김이라 넣지 않았으면 null
     * @param published 카드가 공개(PUBLISHED)인지. 아니면 검수 중(DRAFT)
     */
    public static AutoPlanOutcome forWrong(WrongResult result, boolean published) {
        if (result == null) {
            return new AutoPlanOutcome(ReviewAction.NO_CARD, null);
        }
        if (!published) {
            return new AutoPlanOutcome(ReviewAction.CARD_PENDING, result.planDate());
        }
        return new AutoPlanOutcome(
                result.added() ? ReviewAction.ADDED : ReviewAction.ALREADY_PLANNED,
                result.planDate());
    }
}
