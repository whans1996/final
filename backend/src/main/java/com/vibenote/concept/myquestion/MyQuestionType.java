package com.vibenote.concept.myquestion;

/** 내 문항 유형 (WP-7 AC13). OX는 선지 2개, MCQ는 4개. */
public enum MyQuestionType {
    OX(2),
    MCQ(4);

    private final int choiceCount;

    MyQuestionType(int choiceCount) {
        this.choiceCount = choiceCount;
    }

    public int choiceCount() {
        return choiceCount;
    }
}
