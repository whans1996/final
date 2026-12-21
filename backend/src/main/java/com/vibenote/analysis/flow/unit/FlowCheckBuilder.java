package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.full.RouteStep;
import com.vibenote.quiz.FlowQuizQuestion;
import com.vibenote.quiz.GeneratedQuestion;
import com.vibenote.quiz.domain.QuestionType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 흐름마다 확인 문항 3개를 만든다 (UX-8a AC6·AC7): {@code flow_unit}의 4지선다 2개 + 규칙으로 만든 예측 문항({@code
 * PREDICT_NEXT}) 1개. 예측 문항을 못 만들면(단계 3개 미만·오답 후보 3개 미만·코드 없음) 세 번째 4지선다를 대신 쓴다. 선택지 순서는 흐름 id를 시드로
 * 섞어 결정적이다.
 */
public final class FlowCheckBuilder {

    static final int PER_FLOW = 3;

    /** 예측 문항 코드 줄 상한 (AC7). */
    static final int PREDICT_LINES = 15;

    static final String PREDICT_QUESTION = "이 코드 다음에 실행되는 곳은?";

    /** 저장된 흐름 하나: id, 단계, 초안(없으면 문항 없음). */
    public record Unit(long id, List<RouteStep> steps, FlowUnitDraft draft) {}

    private FlowCheckBuilder() {}

    /**
     * @param units 같은 분석의 흐름 전부 (다른 흐름 단계가 예측 문항 오답 후보다)
     * @param contents 단계 파일 id → 원문
     */
    public static List<FlowQuizQuestion> build(List<Unit> units, Map<Long, String> contents) {
        List<FlowQuizQuestion> out = new ArrayList<>();
        for (Unit u : units) {
            if (u.draft() == null) {
                continue;
            }
            List<FlowUnitDraft.Check> mcqs = u.draft().checks();
            mcqs.stream().limit(2).forEach(c -> out.add(mcq(u.id(), c, out.size())));
            FlowQuizQuestion predict = predict(u, units, contents);
            if (predict != null) {
                out.add(predict);
            } else if (mcqs.size() > 2) {
                out.add(mcq(u.id(), mcqs.get(2), out.size()));
            }
        }
        return out;
    }

    private static FlowQuizQuestion mcq(long unitId, FlowUnitDraft.Check c, int salt) {
        List<String> choices = new ArrayList<>(c.choices());
        String answer = choices.get(c.answerIndex());
        Collections.shuffle(choices, new Random(unitId * 31 + salt));
        return new FlowQuizQuestion(
                unitId,
                c.stepOrder(),
                new GeneratedQuestion(
                        null,
                        c.question(),
                        choices,
                        choices.indexOf(answer),
                        c.explanation(),
                        QuestionType.MCQ,
                        null));
    }

    /** AC7: 가운데 단계(k = ⌊n/2⌋, 1부터) 코드 → 정답은 k+1 단계. 못 만들면 null. */
    static FlowQuizQuestion predict(Unit u, List<Unit> units, Map<Long, String> contents) {
        List<RouteStep> steps = u.steps();
        int n = steps.size();
        if (n < 3) {
            return null;
        }
        RouteStep at = steps.get(n / 2 - 1);
        RouteStep next = steps.get(n / 2);
        String code = FlowCode.plain(contents.get(at.fileId()), at, PREDICT_LINES);
        if (code == null || code.isBlank()) {
            return null;
        }
        String answer = FlowCode.label(next);
        Set<String> pool = new LinkedHashSet<>();
        steps.stream().filter(s -> s != next).map(FlowCode::label).forEach(pool::add);
        units.stream()
                .filter(o -> o.id() != u.id())
                .flatMap(o -> o.steps().stream())
                .map(FlowCode::label)
                .forEach(pool::add);
        pool.remove(answer);
        if (pool.size() < 3) {
            return null;
        }
        Random random = new Random(u.id());
        List<String> wrong = new ArrayList<>(pool);
        Collections.shuffle(wrong, random);
        List<String> choices = new ArrayList<>(wrong.subList(0, 3));
        choices.add(answer);
        Collections.shuffle(choices, random);
        return new FlowQuizQuestion(
                u.id(),
                next.order(),
                new GeneratedQuestion(
                        null,
                        PREDICT_QUESTION,
                        choices,
                        choices.indexOf(answer),
                        "`" + FlowCode.label(at) + "` 다음에는 `" + answer + "`가 이어 받아요.",
                        QuestionType.PREDICT_NEXT,
                        code));
    }
}
