package com.vibenote.llm;

import java.util.Locale;

/**
 * LLM을 호출하는 분석 단계. 프롬프트는 {@code prompts/<stage>/<level>.md}(수준 기준표 {@code prompts/_levels/}), Mock
 * 응답은 {@code llm-fixtures/<stage>/<level>.json}, 없으면 {@code llm-fixtures/<stage>.json} (F-27b
 * AC13).
 */
public enum LlmStage {
    OVERVIEW,
    FILE,
    FLOW,
    CONCEPT,
    QUIZ,
    /** 퀴즈 정답 유일 2차 점검 (F-27b). 프롬프트는 수준 없는 {@code prompts/quiz_check/common.md}. */
    QUIZ_CHECK,
    RECOMMEND,
    /** 분석 파이프라인 밖, 사용자 요청 시 면접 예상 질문 (I-1a). */
    INTERVIEW,
    /** 분석 파이프라인 밖, 사용자 요청 시 면접 답변 피드백 (I-1b). */
    INTERVIEW_FEEDBACK,
    /** 분석 파이프라인 밖, 사용자 요청 시 프로젝트 소개 스크립트·기술 선택 이유 (I-2). */
    PITCH,
    /** 분석 밖, 시드 카드 검수 ③출처 대조 판정 (K-3b). 수동 러너({@code seedSource})만 쓴다. */
    SEED_SOURCE,
    /** 분석 밖, 수준 전환 때 DONE 흐름의 요약·단계 글을 다른 수준으로 다시 쓴다 (WP-6 AC4). 단계 자체는 바꾸지 않는다. */
    FLOW_LEVEL,
    /** 분석 밖, 사용자 요청 시 자소서 문장별 코드 근거 검증 (WP-9 L1~L4). */
    COVER_LETTER,
    /** 분석 밖, 사용자 요청 시 자소서 쓸 거리 찾기 (WP-9 L7). */
    COVER_LETTER_MATERIAL,
    /** 분석 밖, 사용자 요청 시 카드를 내 말로 쓴 설명에 대한 피드백 (WP-7 AC32, G10). */
    SELF_EXPLAIN,
    /**
     * 분석 밖, 사용자 요청 시 분석 코드에 대한 질문에 답한다 (WP-11 K2). 키워드·임베딩으로 고른 코드 조각만 근거로 쓰고 출처는 조각 번호와 줄 범위로 받는다.
     */
    QA,
    /** 분석 뒤 전체 실행, 파일 묶음마다 역할·요약·태그·근거를 쓴다 (AX-1 AC8). 수준 없는 {@code prompts/digest/common.md}. */
    DIGEST,
    /** 분석 뒤 전체 실행, 코드가 정한 모듈의 이름·한 줄 요약과 층 묶음 요약을 쓴다 (AX-1 AC13). 수준 없는 {@code common.md}. */
    MODULE,
    /** 분석 뒤 전체 실행, 코드가 만든 요청 경로 5개씩 단계마다 한 문장을 쓴다 (AX-1 AC23). 수준 없는 {@code common.md}. */
    ROUTE,
    /**
     * 분석 뒤 전체 실행, 모듈·파일 요약과 기존 카드 목록을 보고 선별 밖 파일에서만 쓰인 개념을 근거 줄과 함께 제안한다 (AX-1 AC28). 수준 없는 {@code
     * common.md}.
     */
    CONCEPT_EXPAND,
    /**
     * 분석 밖, 사용자 요청 시 파일 하나를 내 말로 쓴 설명을 코드와 견주어 첨삭한다 (AX-1 AC35). 항목마다 판정·한 문장·근거 줄. 수준 없는 {@code
     * common.md}.
     */
    FILE_SELF_EXPLAIN,
    /**
     * 분석 뒤 전체 실행 FLOWS, 코드가 고른 흐름 단원(요청 경로 3~5개)을 한 번에 묶어 이름·한 줄·단계마다 "왜"·확인 문항·면접 질문을 쓴다 (UX-8a
     * AC4). 수준 없는 {@code common.md}에 {@code {{level}}}로 문장 난이도만.
     */
    FLOW_UNIT,
    /**
     * 분석 밖, 사용자 요청 시 흐름 하나를 내 말로 쓴 설명을 흐름 단계 코드와 견주어 첨삭한다 (UX-8a AC15). 수준 없는 {@code common.md}.
     */
    FLOW_SELF_EXPLAIN;

    /** 리소스 경로에 쓰는 소문자 이름 (예: {@code overview}). */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * 전체 실행(AX-1) 단계인가. 이 단계는 공급자가 429로 거절하면 다음 공급자로 넘기지 않고 {@link LlmRateLimitedException}으로 알려
     * 호출자가 기다렸다 다시 보낸다 (AC16).
     */
    public boolean fullRun() {
        return this == DIGEST
                || this == MODULE
                || this == ROUTE
                || this == CONCEPT_EXPAND
                || this == FLOW_UNIT;
    }
}
