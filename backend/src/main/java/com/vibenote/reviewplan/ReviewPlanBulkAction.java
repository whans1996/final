package com.vibenote.reviewplan;

/** 여러 장 담기의 카드별 결과 (WP-7 AC29). */
public enum ReviewPlanBulkAction {
    /** 새 TODO를 넣음 */
    ADDED,
    /** 그 카드의 TODO가 이미 있음 */
    ALREADY_PLANNED,
    /** 없거나 공개되지 않은 카드 */
    NOT_PUBLISHED
}
