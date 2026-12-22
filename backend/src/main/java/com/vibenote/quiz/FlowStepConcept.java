package com.vibenote.quiz;

import com.vibenote.quiz.domain.QuizQuestion;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 흐름 확인 문항의 단계 파일에 연결된 카드 하나 (TR-1 AC6).
 *
 * @param lineHint 카드가 연결된 줄 ({@code L12-L30}). 없으면 null
 * @param startLine 단계 줄 시작. 없으면 null
 * @param endLine 단계 줄 끝. 없으면 null
 * @param draft 검수 중(DRAFT) 카드인지
 */
public record FlowStepConcept(
        long questionId,
        long conceptId,
        String lineHint,
        Integer startLine,
        Integer endLine,
        boolean draft) {

    private static final Pattern LINE_HINT =
            Pattern.compile("L(\\d{1,7})(?:\\s*-\\s*L?(\\d{1,7}))?");

    /** 카드 줄이 단계 줄과 겹치는가. 둘 중 하나라도 줄을 모르면 false. */
    boolean overlaps() {
        if (lineHint == null || startLine == null) {
            return false;
        }
        Matcher m = LINE_HINT.matcher(lineHint.trim());
        if (!m.matches()) {
            return false;
        }
        int from = Integer.parseInt(m.group(1));
        int to = m.group(2) == null ? from : Integer.parseInt(m.group(2));
        int end = endLine == null ? startLine : endLine;
        return from <= end && startLine <= to;
    }

    /** 문항마다 카드 하나: 공개 카드(공개 전 카드는 복습 목록에 안 보인다), 단계 줄과 겹치는 것, id 순. 문항 하나로 복습이 여러 장 늘지 않게 한다. */
    static Map<Long, FlowStepConcept> pick(Collection<FlowStepConcept> links) {
        Map<Long, FlowStepConcept> picked = new HashMap<>();
        Comparator<FlowStepConcept> best =
                Comparator.comparing(FlowStepConcept::draft)
                        .thenComparing((FlowStepConcept c) -> !c.overlaps())
                        .thenComparingLong(FlowStepConcept::conceptId);
        for (FlowStepConcept link : links) {
            picked.merge(link.questionId(), link, (a, b) -> best.compare(a, b) <= 0 ? a : b);
        }
        return picked;
    }

    /** 문항이 다루는 카드. 분석 퀴즈 문항은 저장된 개념, 틀린 흐름 문항은 단계 파일의 카드. */
    static Long conceptOf(QuizQuestion q, Map<Long, FlowStepConcept> flowConcepts) {
        if (q.conceptId() != null) {
            return q.conceptId();
        }
        FlowStepConcept c = flowConcepts.get(q.id());
        return c == null ? null : c.conceptId();
    }

    static List<Long> drafts(Map<Long, FlowStepConcept> flowConcepts) {
        return flowConcepts.values().stream()
                .filter(FlowStepConcept::draft)
                .map(FlowStepConcept::conceptId)
                .toList();
    }
}
