package com.vibenote.analysis.usage;

/** 하루 한도를 세는 AI 기능 종류 (F-28a). 사용량 API는 {@link AiUsageCounter}가 있는 종류만 이 순서로 보인다. */
public enum AiLimitKind {
    /** 분석 요청·재실행 (F-05a·L-1a, {@code analysis.daily-limit}). */
    ANALYSIS,
    /** 면접 답 피드백 접수·다시 시도 (I-1b, {@code ai-limits.interview-feedback}). */
    INTERVIEW_FEEDBACK,
    /** 요청 시 파일 설명 (F-28b, {@code ai-limits.file-explanation}). */
    FILE_EXPLANATION,
    /**
     * 내 말로 설명하기 피드백 (WP-7 AC33, {@code ai-limits.self-explanation}, FAILED 제외·지운 것 포함). 사용량 API 네
     * 번째.
     */
    SELF_EXPLANATION,
    /** 오답 해설 (F-31, {@code ai-limits.wrong-explanation}). F-31이 세는 쪽을 더할 때까지 사용량에 나오지 않는다. */
    WRONG_EXPLANATION,
    /** 추천 이유 LLM 호출 (WP-4 AC3, {@code ai-limits.recommendation}). 넘어도 429가 아니라 규칙 이유로 답한다. */
    RECOMMENDATION,
    /** 자소서 검증·쓸 거리 찾기 (WP-9 AC8, {@code ai-limits.cover-letter}, FAILED 제외). */
    COVER_LETTER,
    /** 코드 질문 (WP-11 AC25, {@code ai-limits.qa}, LLM 실패 제외·지운 질문 포함). */
    QA,
    /** 실행 흐름 생성·다시 시도 (#458, {@code ai-limits.flow}, 지금 FAILED인 흐름 제외·지운 흐름 포함). */
    FLOW
}
