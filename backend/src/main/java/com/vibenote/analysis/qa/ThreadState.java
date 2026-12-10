package com.vibenote.analysis.qa;

/**
 * 한 회원·한 분석 안의 대화 상태 (WP-15 AC11·AC12).
 *
 * @param doneTurns 답을 저장한 턴 수. 0이면 없는 대화로 본다
 * @param pendingTurns 답을 기다리는 턴 수
 */
public record ThreadState(long doneTurns, long pendingTurns) {}
