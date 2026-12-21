package com.vibenote.quiz;

/** 퀴즈 생성이 문항 없이 끝난 이유 ({@code analyses.quiz_fail_reason}, #559). 화면이 이유에 맞는 안내를 보인다. */
public enum QuizFailReason {
    /** AI 서비스가 응답하지 않음 (LLM 실패·하루 한도) */
    LLM_UNAVAILABLE,
    /** 두 번 받은 응답에 규칙(근거 인용·보기 4개 등)을 지킨 문항이 하나도 없음 */
    NO_VALID_QUESTIONS,
    /** 정답 유일 점검이 문항을 모두 뺌 */
    ALL_REJECTED
}
