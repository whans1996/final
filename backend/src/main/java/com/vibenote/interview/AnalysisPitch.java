package com.vibenote.interview;

import java.time.LocalDateTime;

/**
 * 분석 하나의 소개 자료 ({@code analysis_pitches} 행, I-2 4절). 내용은 DONE일 때만 있다 (다시 만드는 중 PENDING이면 이전 내용).
 */
public class AnalysisPitch {

    private Long id;

    /** 실행 번호 (#386). 다시 시도·다시 만들기 때 1 늘고, 작업은 시작 때 읽은 번호로만 저장한다. */
    private int attempt;

    private long analysisId;
    private InterviewStatus status;
    private String errorCode;
    private int regenerations;
    private PitchContent content;
    private LocalDateTime generatedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String editedShortScript;
    private String editedLongScript;
    private LocalDateTime editedAt;

    public static AnalysisPitch pending(long analysisId, LocalDateTime now) {
        AnalysisPitch row = new AnalysisPitch();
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

    public PitchContent getContent() {
        return content;
    }

    public void setContent(PitchContent content) {
        this.content = content;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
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

    public String getEditedShortScript() {
        return editedShortScript;
    }

    public void setEditedShortScript(String editedShortScript) {
        this.editedShortScript = editedShortScript;
    }

    public String getEditedLongScript() {
        return editedLongScript;
    }

    public void setEditedLongScript(String editedLongScript) {
        this.editedLongScript = editedLongScript;
    }

    public LocalDateTime getEditedAt() {
        return editedAt;
    }

    public void setEditedAt(LocalDateTime editedAt) {
        this.editedAt = editedAt;
    }

    public int getAttempt() {
        return attempt;
    }

    public void setAttempt(int attempt) {
        this.attempt = attempt;
    }
}
