package com.vibenote.reviewplan;

/** 복습 평가 4버튼 (WP-7 G2·P4, 기획서 7.8절 21). */
public enum ReviewGrade {
    /** 다시: 단계 0으로, 1일 뒤 */
    AGAIN,
    /** 어려움: 단계(간격) 유지 */
    HARD,
    /** 알았음: 다음 단계 */
    GOOD,
    /** 쉬움: 두 단계 */
    EASY
}
