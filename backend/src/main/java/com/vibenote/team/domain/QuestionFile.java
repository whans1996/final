package com.vibenote.team.domain;

/**
 * 퀴즈 문항과 그 개념이 연결된 파일의 레이어·경로 (T-1a AC7). 개념·연결·파일이 없으면 {@code layer}·{@code path}가 null이다 (F-20b
 * 규칙과 같다).
 */
public class QuestionFile {
    private Long quizId;
    private Long questionId;
    private String layer;
    private String path;

    public Long getQuizId() {
        return quizId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public String getLayer() {
        return layer;
    }

    public String getPath() {
        return path;
    }
}
