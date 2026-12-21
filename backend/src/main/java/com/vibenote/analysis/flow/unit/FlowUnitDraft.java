package com.vibenote.analysis.flow.unit;

import java.util.List;
import java.util.Map;

/**
 * {@code flow_unit} 응답에서 흐름 하나 (UX-8a AC4). 파서가 형식을 거른 뒤의 값이다.
 *
 * @param why 단계 order → "왜 이 단계가 필요한가"
 * @param stepSymbols 단계 why가 언급한 이름 (실존 검사용)
 */
public record FlowUnitDraft(
        String title,
        String oneLine,
        Map<Integer, String> why,
        List<String> stepSymbols,
        List<Check> checks,
        List<Interview> interview) {

    /** 4지선다 확인 문항. stepOrder는 틀리면 돌아갈 단계. */
    public record Check(
            String question,
            List<String> choices,
            int answerIndex,
            String explanation,
            int stepOrder,
            List<String> symbols) {}

    /** 흐름 면접 질문. */
    public record Interview(String question, List<String> keyPoints, List<Integer> stepOrders) {}
}
