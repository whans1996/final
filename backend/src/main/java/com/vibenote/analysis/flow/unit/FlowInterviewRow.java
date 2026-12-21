package com.vibenote.analysis.flow.unit;

/**
 * 흐름 면접 질문 행 (UX-8a AC11·AC13).
 *
 * @param stepOrders 단계 order JSON 배열
 * @param lastGrade 내 마지막 원래 답(DONE) 등급. 없으면 null
 * @param answered 내 원래 답(DONE) 수
 */
public record FlowInterviewRow(
        long id,
        long flowUnitId,
        String question,
        String stepOrders,
        String lastGrade,
        int answered) {}
