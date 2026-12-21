package com.vibenote.analysis.flow.unit;

import com.vibenote.common.Level;
import com.vibenote.concept.selfexplain.SelfExplanationStatus;
import java.time.LocalDateTime;

/** 흐름 대상 {@code self_explanations} 행 (UX-8a AC15). {@link FlowSelfExplanationMapper}만 읽고 쓴다. */
public class FlowSelfExplanation {
    private Long id;
    private long userId;
    private Long analysisId;
    private Long flowUnitId;
    private Level level;
    private String text;
    private SelfExplanationStatus status;
    private Boolean passed;
    private String errorCode;
    private FlowSelfExplanationResult result;
    private LocalDateTime requestedAt;

    public FlowSelfExplanation() {}

    static FlowSelfExplanation pending(
            long userId,
            long analysisId,
            long flowUnitId,
            Level level,
            String text,
            LocalDateTime requestedAt) {
        FlowSelfExplanation e = new FlowSelfExplanation();
        e.userId = userId;
        e.analysisId = analysisId;
        e.flowUnitId = flowUnitId;
        e.level = level;
        e.text = text;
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

    public Long getFlowUnitId() {
        return flowUnitId;
    }

    public void setFlowUnitId(Long flowUnitId) {
        this.flowUnitId = flowUnitId;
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

    public SelfExplanationStatus getStatus() {
        return status;
    }

    public void setStatus(SelfExplanationStatus status) {
        this.status = status;
    }

    public Boolean getPassed() {
        return passed;
    }

    public void setPassed(Boolean passed) {
        this.passed = passed;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public FlowSelfExplanationResult getResult() {
        return result;
    }

    public void setResult(FlowSelfExplanationResult result) {
        this.result = result;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }
}
