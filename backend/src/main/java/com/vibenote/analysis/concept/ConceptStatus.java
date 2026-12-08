package com.vibenote.analysis.concept;

/** 분석의 개념 추출 결과 (analyses.concept_status, WP-5 AC34). F-26a 이전 분석과 추출 전에는 null이다. */
public enum ConceptStatus {
    /** 연결이 하나 이상 */
    READY,
    /** 추출은 끝났지만 연결 0개 */
    EMPTY,
    /** LLM이 응답하지 못했거나 형식이 두 번 틀림, 또는 예기치 못한 오류 */
    FAILED,
    /** 다시 뽑는 중 (WP-5 AC35) */
    RUNNING
}
