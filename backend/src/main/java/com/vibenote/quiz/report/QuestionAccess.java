package com.vibenote.quiz.report;

/**
 * 신고할 문항의 분석과 주인 (삭제하지 않은 분석만).
 *
 * @param analysisId 문항이 속한 분석
 * @param ownerId 분석 주인
 */
public record QuestionAccess(long analysisId, long ownerId) {}
