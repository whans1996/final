package com.vibenote.analysis.selfexplain;

import com.vibenote.common.Level;
import com.vibenote.concept.selfexplain.SelfExplanationStatus;
import java.time.LocalDateTime;

/**
 * 파일 대상 {@code self_explanations} 행 (AX-1 AC35, concept_id NULL). {@link
 * FileSelfExplanationMapper}만 읽고 쓴다.
 */
public class FileSelfExplanation {
    private Long id;
    private long userId;
    private Long analysisId;
    private Long analysisFileId;
    private Level level;
    private String text;
    private LineRange[] citedLines;
    private SelfExplanationStatus status;
    private String errorCode;
    private FileSelfExplanationResult result;
    private LocalDateTime requestedAt;

    public FileSelfExplanation() {}

    static FileSelfExplanation pending(
            long userId,
            long analysisId,
            long fileId,
            Level level,
            String text,
            LineRange[] citedLines,
            LocalDateTime requestedAt) {
        FileSelfExplanation e = new FileSelfExplanation();
        e.userId = userId;
        e.analysisId = analysisId;
        e.analysisFileId = fileId;
        e.level = level;
        e.text = text;
        e.citedLines = citedLines;
        e.status = SelfExplanationStatus.PENDING;
        e.requestedAt = requestedAt;
        return e;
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

    public Long getAnalysisId() {
        return analysisId;
    }

    public void setAnalysisId(Long analysisId) {
        this.analysisId = analysisId;
    }

    public Long getAnalysisFileId() {
        return analysisFileId;
    }

    public void setAnalysisFileId(Long analysisFileId) {
        this.analysisFileId = analysisFileId;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public LineRange[] getCitedLines() {
        return citedLines;
    }

    public void setCitedLines(LineRange[] citedLines) {
        this.citedLines = citedLines;
    }

    public SelfExplanationStatus getStatus() {
        return status;
    }

    public void setStatus(SelfExplanationStatus status) {
        this.status = status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public FileSelfExplanationResult getResult() {
        return result;
    }

    public void setResult(FileSelfExplanationResult result) {
        this.result = result;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }
}
