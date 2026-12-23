package com.vibenote.analysis.flow;

import java.time.LocalDateTime;

/**
 * analysis_flows 행 (V1, V5, V57). endpoint는 {@code "{METHOD} {path}"}. (endpoint, scenario)가 분석 안에서
 * 유일하다.
 */
public class AnalysisFlow {

    private Long id;

    /** 실행 번호 (#386). 다시 시도·다시 만들기 때 1 늘고, 작업은 시작 때 읽은 번호로만 저장한다. */
    private int attempt;

    private long analysisId;
    private String endpoint;
    private FlowScenario scenario = FlowScenario.NORMAL;
    private FlowStatus status;
    private String summary;
    private FlowStep[] steps;
    private String errorCode;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AnalysisFlow pending(
            long analysisId, String endpoint, FlowScenario scenario, LocalDateTime now) {
        AnalysisFlow flow = new AnalysisFlow();
        flow.analysisId = analysisId;
        flow.endpoint = endpoint;
        flow.scenario = scenario;
        flow.status = FlowStatus.PENDING;
        flow.createdAt = now;
        flow.updatedAt = now;
        return flow;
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

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public FlowScenario getScenario() {
        return scenario;
    }

    public void setScenario(FlowScenario scenario) {
        this.scenario = scenario;
    }

    /** 같은 분석 안에서 흐름 하나를 가리키는 키 ({@code "POST /api/todos FAILURE"}). */
    String key() {
        return endpoint + " " + scenario;
    }

    /** 단계가 하나 이상 있다 (실패 경로를 찾지 못한 FAILURE 흐름은 단계 0개로 DONE, WP-5 AC23). 수준 전환은 단계 없는 흐름을 건너뛴다. */
    public boolean hasSteps() {
        return steps != null && steps.length > 0;
    }

    public FlowStatus getStatus() {
        return status;
    }

    public void setStatus(FlowStatus status) {
        this.status = status;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public FlowStep[] getSteps() {
        return steps;
    }

    public void setSteps(FlowStep[] steps) {
        this.steps = steps;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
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
