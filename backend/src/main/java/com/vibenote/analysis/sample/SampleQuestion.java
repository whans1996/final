package com.vibenote.analysis.sample;

/** 샘플 퀴즈 문항 한 행 (DB, 정답 포함). */
public record SampleQuestion(
        long id,
        String question,
        String[] choices,
        int answerIndex,
        String explanation,
        Long conceptId) {}
