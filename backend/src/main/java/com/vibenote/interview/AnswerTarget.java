package com.vibenote.interview;

/**
 * 답을 보낼 질문(또는 다시 시도할 답)이 속한 분석과 면접 (I-1b). 주인 확인 SQL이 채운다.
 *
 * @param questionId 질문 id
 * @param interviewId 면접 id
 * @param analysisId 분석 id (잠금·소유 확인)
 */
public record AnswerTarget(long questionId, long interviewId, long analysisId) {}
