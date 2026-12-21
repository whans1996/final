package com.vibenote.interview;

import java.util.List;

/**
 * 답변↔코드 대조 결과 (FR-1e AC53~AC57).
 *
 * @param claims 주장별 판정 (0~5개, AC55 검사를 마친 값)
 * @param rubric 항목 점수 (AC56)
 * @param followUpQuestion 코드에서 만든 꼬리 질문. 근거 줄이 조각 안일 때만 있다 (AC57)
 * @param followUpEvidence 그 꼬리 질문의 근거 줄. 없으면 null
 */
public record InterviewMatch(
        List<AnswerClaim> claims,
        AnswerRubric rubric,
        String followUpQuestion,
        InterviewEvidence followUpEvidence) {}
