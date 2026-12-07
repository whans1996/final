package com.vibenote.quiz;

/** 문항 더 만들기의 난이도 (WP-7 AC20, I5). {@code label}을 프롬프트에 넣는다. */
public enum QuizDifficulty {
    EASY("쉽게"),
    NORMAL("보통"),
    HARD("어렵게");

    private final String label;

    QuizDifficulty(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
