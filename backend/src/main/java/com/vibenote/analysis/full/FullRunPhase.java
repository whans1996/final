package com.vibenote.analysis.full;

/**
 * 전체 실행 단계 순서 (AX-1 3절, UX-8a 6절). FLOWS는 ROUTE 바로 뒤라 학습을 빨리 시작하고, 가장 무거운 EXPLAIN은 맨 끝이다. 꺼진 단계는
 * SKIPPED다.
 */
public enum FullRunPhase {
    DIGEST,
    MODULE,
    ROUTE,
    FLOWS,
    EXPAND,
    EMBED,
    EXPLAIN
}
