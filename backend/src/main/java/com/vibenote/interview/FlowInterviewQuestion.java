package com.vibenote.interview;

import java.util.List;

/**
 * 흐름 단원이 쓴 면접 질문 하나 (UX-8a AC17). 범주는 FLOW, 묶음 번호는 0, 유형은 비워 범주 기본(FUNDAMENTAL)이다.
 *
 * @param no 면접 안 흐름 질문 번호 (저장 때 매긴다)
 * @param evidence 그 흐름 단계 파일·줄 1~3개
 * @param stepOrders 질문이 다루는 단계 order
 */
public record FlowInterviewQuestion(
        int no,
        long flowUnitId,
        String question,
        List<String> keyPoints,
        List<InterviewEvidence> evidence,
        List<Integer> stepOrders) {

    FlowInterviewQuestion withNo(int value) {
        return new FlowInterviewQuestion(
                value, flowUnitId, question, keyPoints, evidence, stepOrders);
    }
}
