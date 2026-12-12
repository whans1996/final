package com.vibenote.analysis.qa;

/** 코드 질문 상태 (V58). PENDING은 접수(한도에 셈) 뒤 답을 만드는 중, FAILED는 LLM 실패(목록·한도에서 빠짐). */
public enum CodeQuestionStatus {
    PENDING,
    DONE,
    FAILED
}
