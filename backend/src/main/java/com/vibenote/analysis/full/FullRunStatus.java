package com.vibenote.analysis.full;

/** 전체 실행 상태 (AX-1 AC2·AC4·AC5). OFF는 행이 없고 분석이 끔(full_analysis=0)일 때 응답에만 쓴다. */
public enum FullRunStatus {
    OFF,
    PENDING,
    RUNNING,
    DONE,
    PARTIAL,
    FAILED;

    public boolean inProgress() {
        return this == PENDING || this == RUNNING;
    }
}
