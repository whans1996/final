package com.vibenote.analysis.flow.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.full.LlmCallGate;
import com.vibenote.analysis.full.RouteStep;
import com.vibenote.analysis.full.StaticRoute;
import com.vibenote.common.Level;
import com.vibenote.llm.LlmModelNames;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import com.vibenote.llm.MockLlmClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class FlowUnitGeneratorTest {

    private static final String CONTROLLER =
            """
            public class TodoController {
                public TodoResponse create(TodoRequest req) {
                    return todoService.create(req);
                }
            }
            """;
    private static final String SERVICE =
            """
            public class TodoService {
                public TodoResponse create(TodoRequest req) {
                    todoMapper.insert(req);
                    return null;
                }
            }
            """;

    private static final StaticRoute ROUTE =
            new StaticRoute(
                    "POST",
                    "/api/todos",
                    List.of(
                            new RouteStep(
                                    1,
                                    "controller",
                                    1,
                                    "web/TodoController.java",
                                    "create",
                                    2,
                                    4,
                                    "`create()`가 받는다.",
                                    true),
                            new RouteStep(
                                    2,
                                    "service",
                                    2,
                                    "TodoService.java",
                                    "create",
                                    2,
                                    5,
                                    "`create()`가 저장을 맡긴다.",
                                    true)));

    private static final Map<Long, String> CONTENTS = Map.of(1L, CONTROLLER, 2L, SERVICE);

    private static final FlowUnitGenerator.Input IN =
            new FlowUnitGenerator.Input(7L, 3L, "todo", null, Level.JUNIOR, Set.of());

    private static final Function<RuntimeException, Boolean> NO_STOP = e -> false;

    private static final String FIXTURE =
            """
            {"flows":[{"no":1,"title":"x","oneLine":"x","steps":[],"checks":[],"interview":[]}]}
            """;

    private final LlmCallGate gate = mock(LlmCallGate.class);
    private final LlmModelNames models = mock(LlmModelNames.class);
    private final List<String> prompts = new ArrayList<>();

    private FlowUnitGenerator generator(Function<Integer, String> responses) {
        when(models.modelFor(LlmStage.FLOW_UNIT)).thenReturn("gpt-4.1");
        AtomicInteger calls = new AtomicInteger();
        when(gate.call(any(LlmRequest.class)))
                .thenAnswer(
                        inv -> {
                            LlmRequest req = inv.getArgument(0);
                            prompts.add(req.prompt());
                            return new LlmResponse(
                                    responses.apply(calls.getAndIncrement()), "m", 10, 5);
                        });
        return new FlowUnitGenerator(gate, new PromptTemplates(), models);
    }

    private static String flow(String title, String why, String question) {
        return """
        {"flows":[{"no":1,"title":"%s","oneLine":"할 일을 저장해요",
          "steps":[{"order":1,"why":"%s","symbols":[]},{"order":2,"why":"규칙을 둬요","symbols":[]}],
          "checks":[{"question":"%s","choices":["a","b","c","d"],"answerIndex":1,"explanation":"e","stepOrder":2,"symbols":[]},
                    {"question":"둘째","choices":["a","b","c"],"answerIndex":0,"explanation":"e","stepOrder":1,"symbols":[]},
                    {"question":"셋째","choices":["a","b","c","d"],"answerIndex":0,"explanation":"e","stepOrder":1,"symbols":[]},
                    {"question":"넷째","choices":["a","b","c","d"],"answerIndex":2,"explanation":"e","stepOrder":2,"symbols":[]}],
          "interview":[{"question":"층을 설명해 주세요","keyPoints":["검사"],"stepOrders":[1,2,9]},
                       {"question":"저장 순서는?","keyPoints":[],"stepOrders":[2]}]}]}
        """
                .formatted(title, why, question);
    }

    @Test
    void AC4_흐름마다_이름_한줄_왜_문항_질문을_받고_단계는_경로를_그대로_쓴다() {
        FlowUnitGenerator g =
                generator(i -> flow("할 일 추가", "`create()`가 입력을 검사해요", "`create()`의 일은?"));

        FlowUnitGenerator.Result r = g.generate(IN, List.of(ROUTE), CONTENTS, NO_STOP);

        assertThat(r.partial()).isFalse();
        assertThat(r.tokens()).isEqualTo(15);
        FlowUnitGenerator.Generated f = r.flows().getFirst();
        assertThat(f.route()).isSameAs(ROUTE);
        assertThat(f.grounded()).isTrue();
        assertThat(f.draft().title()).isEqualTo("할 일 추가");
        assertThat(f.draft().why()).containsEntry(1, "`create()`가 입력을 검사해요");
        // 선택지 4개가 아닌 문항은 버린다
        assertThat(f.draft().checks()).hasSize(3);
        assertThat(f.draft().checks().getFirst().stepOrder()).isEqualTo(2);
        // 없는 단계 order(9)는 빠진다
        assertThat(f.draft().interview().getFirst().stepOrders()).containsExactly(1, 2);
        assertThat(prompts.getFirst())
                .contains("<<<FLOW no=1 endpoint=POST /api/todos>>>")
                .contains(
                        "<<<STEP order=2 layer=service file=TodoService.java symbol=create"
                                + " lines=2-5>>>")
                .contains("경로 문장: `create()`가 저장을 맡긴다.")
                .contains("주니어");
        verify(gate, times(1)).call(any(LlmRequest.class));
    }

    @Test
    void AC4_이름과_한줄은_글자_상한에서_자른다() {
        FlowUnitGenerator g = generator(i -> flow("가".repeat(30), "왜", "질문"));

        FlowUnitDraft d =
                g.generate(IN, List.of(ROUTE), CONTENTS, NO_STOP).flows().getFirst().draft();

        assertThat(d.title()).hasSize(FlowUnitGenerator.TITLE_MAX);
    }

    @Test
    void AC5_지어낸_이름이면_한_번_다시_부르고_고친_답을_쓴다() {
        FlowUnitGenerator g =
                generator(
                        i ->
                                i == 0
                                        ? flow("할 일 추가", "`saveAll()`이 저장해요", "질문")
                                        : flow("할 일 추가", "`create()`가 저장해요", "질문"));

        FlowUnitGenerator.Generated f =
                g.generate(IN, List.of(ROUTE), CONTENTS, NO_STOP).flows().getFirst();

        assertThat(f.grounded()).isTrue();
        assertThat(f.draft().why()).containsEntry(1, "`create()`가 저장해요");
        verify(gate, times(2)).call(any(LlmRequest.class));
    }

    @Test
    void AC5_다시_불러도_지어낸_이름이면_grounded_false로_둔다() {
        FlowUnitGenerator g = generator(i -> flow("할 일 추가", "`saveAll()`이 저장해요", "`ghost()`?"));

        FlowUnitGenerator.Result r = g.generate(IN, List.of(ROUTE), CONTENTS, NO_STOP);

        assertThat(r.partial()).isFalse();
        assertThat(r.flows().getFirst().grounded()).isFalse();
        assertThat(r.flows().getFirst().draft()).isNotNull();
    }

    @Test
    void AC5_형식이_깨지면_초안_없이_PARTIAL이다() {
        FlowUnitGenerator g = generator(i -> "not json");

        FlowUnitGenerator.Result r = g.generate(IN, List.of(ROUTE), CONTENTS, NO_STOP);

        assertThat(r.partial()).isTrue();
        assertThat(r.flows().getFirst().draft()).isNull();
        verify(gate, times(2)).call(any(LlmRequest.class));
    }

    @Test
    void AC5_확인_문항이나_면접_질문이_모자라면_한_번_다시_부르고_그래도_모자라면_PARTIAL이다() {
        assertThat(FlowUnitGenerator.MIN_CHECKS).isEqualTo(3);
        assertThat(FlowUnitGenerator.MIN_INTERVIEW).isEqualTo(2);
        String few =
                """
                {"flows":[{"no":1,"title":"할 일 추가","oneLine":"저장해요","steps":[],
                  "checks":[{"question":"q","choices":["a","b","c","d"],"answerIndex":0,"explanation":"e","stepOrder":1,"symbols":[]},
                            {"question":"q2","choices":["a","b","c","d"],"answerIndex":1,"explanation":"e","stepOrder":2,"symbols":[]}],
                  "interview":[{"question":"i1","keyPoints":[],"stepOrders":[1]},{"question":"i2","keyPoints":[],"stepOrders":[2]}]}]}
                """;
        FlowUnitGenerator g = generator(i -> few);

        FlowUnitGenerator.Result r = g.generate(IN, List.of(ROUTE), CONTENTS, NO_STOP);

        // 문항 3개(예측 문항을 못 만들면 세 번째가 대신, AC6·AC7)·질문 2개보다 적으면 형식 오류처럼 다룬다
        assertThat(r.partial()).isTrue();
        assertThat(r.flows().getFirst().draft()).isNull();
        verify(gate, times(2)).call(any(LlmRequest.class));
    }

    @Test
    void AC5_호출이_실패해도_멈추지_않으면_초안_없이_PARTIAL이다() {
        when(models.modelFor(LlmStage.FLOW_UNIT)).thenReturn("gpt-4.1");
        when(gate.call(any(LlmRequest.class))).thenThrow(new IllegalStateException("boom"));
        FlowUnitGenerator g = new FlowUnitGenerator(gate, new PromptTemplates(), models);

        FlowUnitGenerator.Result r = g.generate(IN, List.of(ROUTE), CONTENTS, NO_STOP);

        assertThat(r.partial()).isTrue();
        assertThat(r.flows()).hasSize(1);
    }

    @Test
    void AC22_mock_응답은_프롬프트의_흐름_단계마다_실존_이름으로_채워진다() {
        FlowUnitGenerator g =
                generator(i -> MockLlmClient.fillFlowUnits(FIXTURE, prompts.getLast()));

        FlowUnitGenerator.Result r = g.generate(IN, List.of(ROUTE, ROUTE), CONTENTS, NO_STOP);

        assertThat(r.partial()).isFalse();
        assertThat(r.flows()).hasSize(2).allMatch(FlowUnitGenerator.Generated::grounded);
        FlowUnitDraft d = r.flows().get(1).draft();
        assertThat(d.title()).isEqualTo("(mock) 흐름 2");
        assertThat(d.why()).containsKeys(1, 2);
        assertThat(d.checks()).hasSize(3);
        assertThat(d.interview()).hasSize(2);
        verify(gate, times(1)).call(any(LlmRequest.class));
    }
}
