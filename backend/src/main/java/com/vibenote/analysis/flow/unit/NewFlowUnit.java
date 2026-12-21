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
}
