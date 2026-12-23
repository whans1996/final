package com.vibenote.analysis.flow.unit;

import java.time.LocalDateTime;

/** 저장할 흐름 단원 (insert 뒤 id가 채워진다). */
public class NewFlowUnit {

    private Long id;
    private final long analysisId;
    private final int no;
    private final String method;
    private final String path;
    private final String title;
    private final String oneLine;
    private final String steps;
    private final boolean grounded;
    private final String promptVersion;
    private final String model;
    private final LocalDateTime createdAt;
    private final String source;
    private final String status;
    private final Long createdBy;

    /** 코드가 고른 ROUTE 단원 (DONE으로 저장). */
    NewFlowUnit(
            long analysisId,
            int no,
            String method,
            String path,
            String title,
            String oneLine,
            String steps,
            boolean grounded,
            String promptVersion,
            String model,
            LocalDateTime createdAt) {
        this(
                analysisId,
                no,
                method,
                path,
                title,
                oneLine,
                steps,
                grounded,
                promptVersion,
                model,
                createdAt,
                FlowUnitRow.ROUTE,
                FlowUnitRow.DONE,
                null);
    }

    /**
     * 만드는 중(PENDING)인 선택 단원 (FR-1d AC46). 단계 열에는 고른 파일만 담고, 생성이 끝나면 {@link
     * FlowUnitMapper#completeCustom}이 채운다.
     */
    static NewFlowUnit pendingCustom(
            long analysisId,
            int no,
            String path,
            String title,
            String steps,
            long createdBy,
            LocalDateTime createdAt) {
        return new NewFlowUnit(
                analysisId,
                no,
                FlowUnitCustomService.METHOD,
                path,
                title,
                null,
                steps,
                true,
                null,
                null,
                createdAt,
                FlowUnitRow.CUSTOM,
                FlowUnitRow.PENDING,
                createdBy);
    }

    private NewFlowUnit(
            long analysisId,
            int no,
            String method,
            String path,
            String title,
            String oneLine,
            String steps,
            boolean grounded,
            String promptVersion,
            String model,
            LocalDateTime createdAt,
            String source,
            String status,
            Long createdBy) {
        this.analysisId = analysisId;
        this.no = no;
        this.method = method;
        this.path = path;
        this.title = title;
        this.oneLine = oneLine;
        this.steps = steps;
        this.grounded = grounded;
        this.promptVersion = promptVersion;
        this.model = model;
        this.createdAt = createdAt;
        this.source = source;
        this.status = status;
        this.createdBy = createdBy;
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

    public int getNo() {
        return no;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    public String getTitle() {
        return title;
    }

    public String getOneLine() {
        return oneLine;
    }

    public String getSteps() {
        return steps;
    }

    public boolean isGrounded() {
        return grounded;
    }

    public String getPromptVersion() {
        return promptVersion;
    }

    public String getModel() {
        return model;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getSource() {
        return source;
    }

    public String getStatus() {
        return status;
    }

    public Long getCreatedBy() {
        return createdBy;
    }
}
