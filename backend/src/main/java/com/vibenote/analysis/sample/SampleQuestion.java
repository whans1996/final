package com.vibenote.analysis.sample;

import com.vibenote.quiz.domain.QuestionType;

/** 샘플 퀴즈 문항 한 행 (DB, 정답 포함). {@code code}는 CODE_BLANK만 (WP-7 AC18, #415). */
public record SampleQuestion(
        long id,
        String question,
        String[] choices,
        int answerIndex,
        String explanation,
        Long conceptId,
        QuestionType type,
        String code) {}
