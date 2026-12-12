package com.vibenote.reviewplan;

/** 퀴즈 문항·면접 개념 하나의 복습 처리 결과 (L-1c AC3~AC6, I-1b AC5). 퀴즈·면접이 함께 쓰므로 reviewplan에 둔다 (#321). */
public enum ReviewAction {
    /** 오답: 복습 계획을 새로 넣음 */
    ADDED,
    /** 오답: 그 카드의 TODO가 이미 있어 넣지 않음 */
    ALREADY_PLANNED,
    /** 오답: 검수 중(DRAFT) 카드라 넣었지만 공개되면 목록에 보임 */
    CARD_PENDING,
    /** 오답: 연결된 카드가 없거나 숨김이라 넣지 않음 */
    NO_CARD,
    /** 정답: 그 개념이 학습함이 되어 TODO를 완료함 */
    COMPLETED,
    /** 오답(확신): 그 카드의 TODO를 내일·단계 0으로 당김 (WP-7 AC5, "다시") */
    RESET,
    /**
     * 정답: 학습함이 됐지만 그 개념을 같은 날 이미 틀렸다. 해설을 본 직후 맞힌 것이라 TODO를 끝내지 않고 내일(빈 날)로 둔다 (#464 AC7, 12-11 D18
     * "내일 다시 확인")
     */
    RECHECK
}
