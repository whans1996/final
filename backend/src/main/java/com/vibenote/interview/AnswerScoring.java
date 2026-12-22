package com.vibenote.interview;

import java.util.ArrayList;
import java.util.List;

/** 답변 항목 점수 계산 (FR-1e AC56). LLM이 주는 왜·트레이드오프 말고는 코드가 매긴다. */
final class AnswerScoring {

    static final int MAX_ITEM = 5;

    /** 말 속도 알맞은 범위 (음절/분). 밖이면 1점, 넓은 범위 밖이면 2점 깎는다. */
    static final int PACE_LOW = 250;

    static final int PACE_HIGH = 400;
    static final int PACE_FAR_LOW = 200;
    static final int PACE_FAR_HIGH = 450;

    /** 이 수까지의 군말은 깎지 않는다. */
    static final int FREE_FILLERS = 2;

    private AnswerScoring() {}

    /** SUPPORTED 1·NOT_FOUND 0.5·CONTRADICTED 0 평균 × 5, 소수 첫째 자리. 주장이 없으면 null. */
    static Double evidence(List<AnswerClaim> claims) {
        if (claims == null || claims.isEmpty()) {
            return null;
        }
        double sum = 0;
        for (AnswerClaim c : claims) {
            sum += c.verdict().weight();
        }
        return Math.round(sum / claims.size() * MAX_ITEM * 10) / 10.0;
    }

    /**
     * 전달력 0~5 (AC61). 5점에서 말 속도가 알맞은 범위(250~400음절/분) 밖이면 1점(200~450 밖이면 2점), 3초 이상 침묵마다 0.5점(최대
     * 2점), 군말 2개를 넘는 것마다 0.5점(최대 2점)을 깎고 반올림한다. 글 답이거나 잰 값이 없으면 null.
     */
    static Integer delivery(AnswerSource source, AnswerDelivery d) {
        if (source != AnswerSource.VOICE || d == null) {
            return null;
        }
        if (d.syllablesPerMinute() == null && d.longPauses() == null && d.fillers() == null) {
            return null;
        }
        double score = MAX_ITEM;
        Integer pace = d.syllablesPerMinute();
        if (pace != null) {
            if (pace < PACE_FAR_LOW || pace > PACE_FAR_HIGH) {
                score -= 2;
            } else if (pace < PACE_LOW || pace > PACE_HIGH) {
                score -= 1;
            }
        }
        if (d.longPauses() != null) {
            score -= Math.min(2, d.longPauses() * 0.5);
        }
        if (d.fillers() != null) {
            score -= Math.min(2, Math.max(0, d.fillers() - FREE_FILLERS) * 0.5);
        }
        return (int) Math.round(Math.max(0, Math.min(MAX_ITEM, score)));
    }

    /** 들어간 항목(근거·왜·트레이드오프·전달력) 합을 100점으로 환산한다. */
    static int total(Double evidence, int why, int tradeoff, Integer delivery) {
        List<Double> items = new ArrayList<>();
        if (evidence != null) {
            items.add(evidence);
        }
        items.add((double) why);
        items.add((double) tradeoff);
        if (delivery != null) {
            items.add(delivery.doubleValue());
        }
        double sum = items.stream().mapToDouble(Double::doubleValue).sum();
        return (int) Math.round(sum / (MAX_ITEM * items.size()) * 100);
    }
}
