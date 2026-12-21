package com.vibenote.team.domain;

/** 팀 히트맵 문항 행 (FR-1h AC88): 문항과 개념 분류, 개념이 연결된 파일의 경로·모듈·층. 파일이 여럿이면 행이 여럿이다. */
public class InsightQuestion {
    private Long quizId;
    private Long questionId;
    private String path;
    private String moduleKey;
    private String layer;
    private String category;

    public Long getQuizId() {
        return quizId;
    }

    public Long getQuestionId() {
        return questionId;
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

    public String getCategory() {
        return category;
    }
}
