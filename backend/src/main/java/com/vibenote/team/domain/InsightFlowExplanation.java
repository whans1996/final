package com.vibenote.team.domain;

/** 멤버가 자기 기준 분석의 흐름 단원에 낸 가장 최근 끝난 설명의 단계 행 (FR-1h AC88·AC95, UX-8a passed). */
public class InsightFlowExplanation {
    private Long userId;
    private Long flowUnitId;
    private Boolean passed;
    private String path;
    private String moduleKey;
    private String layer;

    public Long getUserId() {
        return userId;
    }

    public Long getFlowUnitId() {
        return flowUnitId;
    }

    public Boolean getPassed() {
        return passed;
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
