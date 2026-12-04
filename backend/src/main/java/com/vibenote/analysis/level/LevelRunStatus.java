package com.vibenote.analysis.level;

/** 수준 전환 작업 상태 (WP-6 AC5). */
public enum LevelRunStatus {
    PENDING,
    RUNNING,
    DONE,
    FAILED,
    CANCELED;

    /** 아직 끝나지 않은 작업. */
    public boolean inProgress() {
        return this == PENDING || this == RUNNING;
    }
}
