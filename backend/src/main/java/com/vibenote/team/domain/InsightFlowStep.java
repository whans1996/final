package com.vibenote.team.domain;

/** 흐름 단원 단계 하나 (FR-1h AC92·AC96): 핵심 파일과 격차 모듈의 추천 단원에 쓴다. */
public class InsightFlowStep {
    private Long analysisId;
    private Long flowUnitId;
    private Integer unitNo;
    private String title;
    private Integer stepOrder;
    private String path;
    private String moduleKey;
    private String layer;

    public Long getAnalysisId() {
        return analysisId;
    }

    public Long getFlowUnitId() {
        return flowUnitId;
    }

    public Integer getUnitNo() {
        return unitNo;
    }

    public String getTitle() {
        return title;
    }

    public Integer getStepOrder() {
        return stepOrder;
    }

    public String getPath() {
        return path;
    }

    public String getModuleKey() {
        return moduleKey;
    }

    public String getLayer() {
        return layer;
    }
}
