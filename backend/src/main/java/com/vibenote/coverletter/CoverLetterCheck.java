package com.vibenote.coverletter;

import java.time.LocalDateTime;

/** {@code cover_letter_checks} 행 (WP-9 4절). 이 테이블은 {@link CoverLetterMapper}만 읽고 쓴다 (R5, AC17). */
public class CoverLetterCheck {

    private Long id;
    private long userId;
    private long analysisId;
    private CoverLetterMode mode;
    private CoverLetterStatus status;
    private String errorCode;
    private boolean saveOriginal;
    private String originalText;
    private int sentenceCount;
    private String[] ownedPaths;
    private CoverLetterResult result;
    private LocalDateTime requestedAt;
    private LocalDateTime completedAt;

    /** 자소서 면접 질문 만들기 상태 (FR-1f AC67). 만든 적 없으면 null */
    private CoverLetterQuestionStatus questionStatus;

    /** 자소서 면접 질문을 접수한 시각 (FR-1f AC67) */
    private LocalDateTime questionRequestedAt;

    public CoverLetterCheck() {}

    static CoverLetterCheck pending(
            long userId,
            long analysisId,
            CoverLetterMode mode,
            boolean saveOriginal,
            String originalText,
            int sentenceCount,
            LocalDateTime now) {
        CoverLetterCheck c = new CoverLetterCheck();
        c.userId = userId;
        c.analysisId = analysisId;
        c.mode = mode;
        c.status = CoverLetterStatus.PENDING;
        c.saveOriginal = saveOriginal;
        c.originalText = originalText;
        c.sentenceCount = sentenceCount;
        c.requestedAt = now;
        return c;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public long getAnalysisId() {
        return analysisId;
    }

    public void setAnalysisId(long analysisId) {
        this.analysisId = analysisId;
    }

    public CoverLetterMode getMode() {
        return mode;
    }

    public void setMode(CoverLetterMode mode) {
        this.mode = mode;
    }

    public CoverLetterStatus getStatus() {
        return status;
    }

    public void setStatus(CoverLetterStatus status) {
        this.status = status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public boolean isSaveOriginal() {
        return saveOriginal;
    }

    public void setSaveOriginal(boolean saveOriginal) {
        this.saveOriginal = saveOriginal;
    }

    public String getOriginalText() {
        return originalText;
    }

    public void setOriginalText(String originalText) {
        this.originalText = originalText;
    }

    public int getSentenceCount() {
        return sentenceCount;
    }

    public void setSentenceCount(int sentenceCount) {
        this.sentenceCount = sentenceCount;
    }

    public String[] getOwnedPaths() {
        return ownedPaths;
    }

    public void setOwnedPaths(String[] ownedPaths) {
        this.ownedPaths = ownedPaths;
    }

    public CoverLetterResult getResult() {
        return result;
    }

    public void setResult(CoverLetterResult result) {
        this.result = result;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public CoverLetterQuestionStatus getQuestionStatus() {
        return questionStatus;
    }

    public void setQuestionStatus(CoverLetterQuestionStatus questionStatus) {
        this.questionStatus = questionStatus;
    }

    public LocalDateTime getQuestionRequestedAt() {
        return questionRequestedAt;
    }

    public void setQuestionRequestedAt(LocalDateTime questionRequestedAt) {
        this.questionRequestedAt = questionRequestedAt;
    }
}
