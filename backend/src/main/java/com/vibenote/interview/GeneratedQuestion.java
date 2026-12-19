package com.vibenote.interview;

import java.util.List;

/**
 * 검증을 마친 질문 하나 (AC3). 저장 직전 값이라 {@code no}는 1부터 다시 매긴 번호다.
 *
 * @param keyPoints 1~5개
 * @param evidence 1~3개
 * @param conceptIds 0~3개, 프롬프트 개념 목록 안의 id
 * @param type 유형 (AU-1 AC42). 응답에 없거나 모르는 값이면 범주의 기본 유형
 * @param followUps 꼬리 질문 0개 또는 2~3개 (AU-1 AC41)
 */
public record GeneratedQuestion(
        int no,
        InterviewCategory category,
        String question,
        List<String> keyPoints,
        List<InterviewEvidence> evidence,
        List<Long> conceptIds,
        InterviewQuestionType type,
        List<InterviewFollowUp> followUps) {

    /** 유형·꼬리 질문 없이 (옛 호출·테스트). 유형은 범주로 정한다. */
    public GeneratedQuestion(
            int no,
            InterviewCategory category,
            String question,
            List<String> keyPoints,
            List<InterviewEvidence> evidence,
            List<Long> conceptIds) {
        this(
                no,
                category,
                question,
                keyPoints,
                evidence,
                conceptIds,
                InterviewQuestionType.of(category),
                List.of());
    }
}
