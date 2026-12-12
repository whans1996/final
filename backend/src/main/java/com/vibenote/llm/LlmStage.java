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
    QA;

    /** 리소스 경로에 쓰는 소문자 이름 (예: {@code overview}). */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
