package com.vibenote.coverletter;

/** 문장 라벨 (WP-9 1.3절). 서버가 LLM 출력과 근거 검증으로 정한다 (AC11). */
public enum CoverLetterLabel {
    /** 확인됨 ■ */
    CONFIRMED,
    /** 일부 ◩ */
    PARTIAL,
    /** 못 찾음 □ */
    NOT_FOUND,
    /** 코드로 확인 불가 – (성격·협업·동기처럼 코드로 볼 수 없는 문장) */
    NOT_CODE
}
