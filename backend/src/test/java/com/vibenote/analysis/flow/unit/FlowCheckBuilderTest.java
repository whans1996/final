package com.vibenote.analysis.flow.unit;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.full.RouteStep;
import com.vibenote.quiz.FlowQuizQuestion;
import com.vibenote.quiz.GeneratedQuestion;
import com.vibenote.quiz.domain.QuestionType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FlowCheckBuilderTest {

    private static final String LONG_CODE;

    static {
        StringBuilder s = new StringBuilder();
        for (int i = 1; i <= 40; i++) {
            s.append("line").append(i).append('\n');
        }
        LONG_CODE = s.toString();
    }

    private static RouteStep step(int order, long fileId, String path, String symbol) {
        return new RouteStep(order, "service", fileId, path, symbol, 1, 30, null, true);
    }

    private static List<RouteStep> steps(long base, String prefix, int n) {
        List<RouteStep> out = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            out.add(step(i, base + i, "src/" + prefix + i + ".java", "m" + i));
        }
        return out;
    }

    private static FlowUnitDraft.Check check(String q, int step) {
        return new FlowUnitDraft.Check(
                q, List.of("정답", "오답1", "오답2", "오답3"), 0, "해설", step, List.of());
    }

    private static FlowUnitDraft draft(int checks) {
        List<FlowUnitDraft.Check> list = new ArrayList<>();
        for (int i = 1; i <= checks; i++) {
            list.add(check("문항" + i, 1));
        }
        return new FlowUnitDraft("흐름", "한 줄", Map.of(), List.of(), list, List.of());
    }

    private static Map<Long, String> contents(List<FlowCheckBuilder.Unit> units) {
        Map<Long, String> out = new java.util.HashMap<>();
        units.forEach(u -> u.steps().forEach(s -> out.put(s.fileId(), LONG_CODE)));
        return out;
    }

    @Test
    void AC6_흐름마다_4지선다_2개와_예측_문항_1개를_만든다() {
        FlowCheckBuilder.Unit a = new FlowCheckBuilder.Unit(41, steps(100, "A", 4), draft(3));
        FlowCheckBuilder.Unit b = new FlowCheckBuilder.Unit(42, steps(200, "B", 2), draft(3));
        List<FlowCheckBuilder.Unit> units = List.of(a, b);

        List<FlowQuizQuestion> qs = FlowCheckBuilder.build(units, contents(units));

        List<FlowQuizQuestion> ofA = qs.stream().filter(q -> q.flowUnitId() == 41).toList();
        assertThat(ofA).hasSize(3);
        assertThat(ofA.stream().map(q -> q.question().type()))
                .containsExactly(QuestionType.MCQ, QuestionType.MCQ, QuestionType.PREDICT_NEXT);
        // 4지선다는 섞여도 정답이 그대로다
        GeneratedQuestion first = ofA.getFirst().question();
        assertThat(first.choices().get(first.answerIndex())).isEqualTo("정답");
        assertThat(ofA.getFirst().stepOrder()).isEqualTo(1);
    }

    @Test
    void AC7_예측_문항은_가운데_단계_코드와_다음_단계_정답이고_결정적이다() {
        FlowCheckBuilder.Unit a = new FlowCheckBuilder.Unit(41, steps(100, "A", 5), draft(2));
        FlowCheckBuilder.Unit b = new FlowCheckBuilder.Unit(42, steps(200, "B", 3), draft(2));
        List<FlowCheckBuilder.Unit> units = List.of(a, b);

        FlowQuizQuestion p = FlowCheckBuilder.predict(a, units, contents(units));
        FlowQuizQuestion again = FlowCheckBuilder.predict(a, units, contents(units));

        // n=5 → k=2: 2단계 코드, 정답은 3단계
        GeneratedQuestion q = p.question();
        assertThat(q.type()).isEqualTo(QuestionType.PREDICT_NEXT);
        assertThat(q.question()).isEqualTo(FlowCheckBuilder.PREDICT_QUESTION);
        assertThat(q.choices().get(q.answerIndex())).isEqualTo("A3.java · m3");
        assertThat(p.stepOrder()).isEqualTo(3);
        assertThat(q.code().split("\n")).hasSize(FlowCheckBuilder.PREDICT_LINES);
        assertThat(q.choices()).hasSize(4).doesNotHaveDuplicates();
        assertThat(again).isEqualTo(p);
    }

    @Test
    void AC7_단계가_3개_미만이면_세_번째_4지선다를_쓴다() {
        FlowCheckBuilder.Unit a = new FlowCheckBuilder.Unit(41, steps(100, "A", 2), draft(3));

        List<FlowQuizQuestion> qs = FlowCheckBuilder.build(List.of(a), contents(List.of(a)));

        assertThat(qs).hasSize(3).allMatch(q -> q.question().type() == QuestionType.MCQ);
        assertThat(qs.get(2).question().question()).isEqualTo("문항3");
    }

    @Test
    void AC7_오답_후보가_3개_미만이면_세_번째_4지선다를_쓴다() {
        // 흐름 하나, 단계 3개 → 정답(2단계) 말고 후보는 1·3단계 둘뿐
        FlowCheckBuilder.Unit a = new FlowCheckBuilder.Unit(41, steps(100, "A", 3), draft(3));

        assertThat(FlowCheckBuilder.predict(a, List.of(a), contents(List.of(a)))).isNull();
        assertThat(FlowCheckBuilder.build(List.of(a), contents(List.of(a))))
                .extracting(q -> q.question().type())
                .containsExactly(QuestionType.MCQ, QuestionType.MCQ, QuestionType.MCQ);
    }

    @Test
    void AC5_AC6_초안이_없는_흐름은_문항이_없다() {
        FlowCheckBuilder.Unit a = new FlowCheckBuilder.Unit(41, steps(100, "A", 4), null);

        assertThat(FlowCheckBuilder.build(List.of(a), contents(List.of(a)))).isEmpty();
    }
}
