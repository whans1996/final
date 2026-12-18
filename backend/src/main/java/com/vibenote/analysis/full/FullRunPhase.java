package com.vibenote.analysis.full;

/** 전체 실행 단계 순서 (AX-1 3절). ROUTE·EXPAND·EMBED는 뒤 커밋(C3·C4)에서 채우고 그 전에는 SKIPPED다. */
public enum FullRunPhase {
    DIGEST,
    MODULE,
    ROUTE,
    EXPAND,
    EMBED
}
