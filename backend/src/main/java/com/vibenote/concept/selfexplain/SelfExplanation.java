package com.vibenote.concept.selfexplain;

import com.vibenote.common.Level;
import java.time.LocalDateTime;

/** {@code self_explanations} 행 (WP-7 4절). {@link SelfExplanationMapper}만 읽고 쓴다. */
public class SelfExplanation {

    private Long id;
    private long userId;
    private long conceptId;
    private Level level;
    private String text;
    private SelfExplanationStatus status;
    private String errorCode;
    private SelfExplanationResult result;
    private LocalDateTime requestedAt;
    private LocalDateTime completedAt;
    private LocalDateTime deletedAt;

    public SelfExplanation() {}

    static SelfExplanation pending(
            long userId, long conceptId, Level level, String text, LocalDateTime requestedAt) {
        SelfExplanation e = new SelfExplanation();
        e.userId = userId;
        e.conceptId = conceptId;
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

    public long getConceptId() {
        return conceptId;
    }

    public void setConceptId(long conceptId) {
        this.conceptId = conceptId;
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

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public SelfExplanationResult getResult() {
        return result;
    }

    public void setResult(SelfExplanationResult result) {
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

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
