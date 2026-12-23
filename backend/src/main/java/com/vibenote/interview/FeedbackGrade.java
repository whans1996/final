package com.vibenote.interview;

/** 면접 답변 피드백 등급 (I-1b AC3). 서버가 짚은 포인트 수와 개념 오류로 정한다. */
public enum FeedbackGrade {
    /** 모든 핵심 포인트를 짚고 개념 오류가 없음 */
    GOOD,
    /** 짚은 포인트가 1개 이상 */
    PARTIAL,
    /** 짚은 포인트가 없음 */
    WEAK
}
