package com.vibenote.analysis.flow.unit;

/**
 * 흐름 확인 문항 행 (UX-8a AC11). 정답·해설은 담지 않는다 (F-14 규칙, 제출 응답에서만).
 *
 * @param lastCorrect 내 마지막 답이 정답인가. 안 풀었거나 비회원이면 null
 */
public record FlowCheckRow(
        long id,
        long quizId,
        long flowUnitId,
        Integer stepOrder,
        String type,
        String question,
        String code,
        String[] choices,
        Boolean lastCorrect) {}
