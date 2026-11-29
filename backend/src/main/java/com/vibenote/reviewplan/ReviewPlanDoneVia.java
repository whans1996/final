package com.vibenote.reviewplan;

/** review_plans.done_via (V19, L-1c). 복습 계획을 어떻게 끝냈는지. */
public enum ReviewPlanDoneVia {
    /** 복습 계획 체크박스 (F-15). 퀴즈 필요 카드면 "읽음"이다 */
    CHECK,
    /** 퀴즈로 학습함: 정답으로 그 개념이 학습함이 되어 자동 완료했거나, 체크한 카드가 그때(또는 나중에) 퀴즈로 학습함이 됨 (L-1c AC3·AC8) */
    QUIZ
}
