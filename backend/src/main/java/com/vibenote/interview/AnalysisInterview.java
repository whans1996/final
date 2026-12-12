package com.vibenote.interview;

import java.time.LocalDateTime;

/** analysis_interviews 행 (V17, T-1b V23 owned_paths). 분석당 1개. */
public class AnalysisInterview {

    private Long id;

    /** 실행 번호 (#386). 다시 시도·다시 만들기 때 1 늘고, 작업은 시작 때 읽은 번호로만 저장한다. */
    private int attempt;

    private long analysisId;
    private InterviewStatus status;
    private String errorCode;
    private int regenerations;
    private LocalDateTime generatedAt;

    /** 질문을 만들 때 쓴 담당 폴더 (T-1b). 담당 없이 만들었거나 DONE이 아니면 null. */
    private String[] ownedPaths;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AnalysisInterview pending(long analysisId, LocalDateTime now) {
        AnalysisInterview row = new AnalysisInterview();
        row.analysisId = analysisId;
        row.status = InterviewStatus.PENDING;
        row.createdAt = now;
        row.updatedAt = now;
        return row;
    }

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

    public InterviewStatus getStatus() {
        return status;
    }

    public void setStatus(InterviewStatus status) {
        this.status = status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public int getRegenerations() {
        return regenerations;
    }

    public void setRegenerations(int regenerations) {
        this.regenerations = regenerations;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public String[] getOwnedPaths() {
        return ownedPaths;
    }

    public void setOwnedPaths(String[] ownedPaths) {
        this.ownedPaths = ownedPaths;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getAttempt() {
        return attempt;
    }

    public void setAttempt(int attempt) {
        this.attempt = attempt;
    }
}
