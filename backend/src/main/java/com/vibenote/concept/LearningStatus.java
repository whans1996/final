package com.vibenote.concept;

/**
 * 회원·카드마다 하나인 학습 상태 (WP-13a G4). 위가 먼저다: 오답 노트에 문항이 있으면 WRONG, 복습 계획 TODO가 있으면 PLANNED, L-1c 학습함이면
 * LEARNED, 읽음이면 READ. 아무것도 아니면(또는 비회원) null이다. 정의는 {@code LearningMapper.conceptStates}를 읽기만 한다.
 */
public enum LearningStatus {
    WRONG,
    PLANNED,
    LEARNED,
    READ
}
