package com.vibenote.quiz;

/** 퀴즈 다시 만들기 요청의 종류 (WP-7 AC20). */
public enum QuizRegenerationMode {
    /** READY 퀴즈에 문항을 덧붙인다. */
    APPEND,
    /** 실패한(FAILED) 퀴즈를 새로 만든다 (L-1a). */
    CREATE
}
