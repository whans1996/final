package com.vibenote.analysis.level;

import com.vibenote.common.Level;
import java.time.LocalDateTime;

/** {@code analysis_level_runs} 행 (WP-6 4절). 분석·수준마다 하나이고 다시 요청하면 같은 행을 다시 쓴다 (AC9). */
public class LevelRun {

    private Long id;
    private long analysisId;
    private Level level;
    private LevelRunStatus status;
    private int attempt;
    private Long focusFileId;
    private int totalUnits;
    private int doneUnits;
    private int madeUnits;
    private int failedUnits;
    private String errorCode;
    private long requestedBy;
    private LocalDateTime requestedAt;
    private LocalDateTime finishedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getAnalysisId() {
        return analysisId;
    }

    public void setAnalysisId(long analysisId) {
        this.analysisId = analysisId;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public LevelRunStatus getStatus() {
        return status;
    }

    public void setStatus(LevelRunStatus status) {
        this.status = status;
    }

    /** 다시 요청(AC9)마다 +1. 작업은 시작 때 읽은 값과 같을 때만 행을 쓴다 (V34). */
    public int getAttempt() {
        return attempt;
    }

    public void setAttempt(int attempt) {
        this.attempt = attempt;
    }

    public Long getFocusFileId() {
        return focusFileId;
    }

    public void setFocusFileId(Long focusFileId) {
        this.focusFileId = focusFileId;
    }

    public int getTotalUnits() {
        return totalUnits;
    }

    public void setTotalUnits(int totalUnits) {
        this.totalUnits = totalUnits;
    }

    public int getDoneUnits() {
        return doneUnits;
    }

    public void setDoneUnits(int doneUnits) {
        this.doneUnits = doneUnits;
    }

    public int getMadeUnits() {
        return madeUnits;
    }

    public void setMadeUnits(int madeUnits) {
        this.madeUnits = madeUnits;
    }

    public int getFailedUnits() {
        return failedUnits;
    }

    public void setFailedUnits(int failedUnits) {
        this.failedUnits = failedUnits;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public long getRequestedBy() {
        return requestedBy;
    }

    public void setRequestedBy(long requestedBy) {
        this.requestedBy = requestedBy;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }
}
