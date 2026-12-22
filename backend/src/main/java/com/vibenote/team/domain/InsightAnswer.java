package com.vibenote.team.domain;

/** 멤버가 자기 기준 분석 퀴즈의 문항 하나에 낸 마지막 답 (FR-1h AC88·AC90·AC95). */
public class InsightAnswer {
    private Long userId;
    private Long questionId;
    private Boolean correct;

    public Long getUserId() {
        return userId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public Boolean getCorrect() {
        return correct;
    }
}
