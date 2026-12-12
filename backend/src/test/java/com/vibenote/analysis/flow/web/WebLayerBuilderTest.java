package com.vibenote.analysis.flow.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.flow.FlowStep;
import com.vibenote.analysis.flow.web.WebFacts.FileFacts;
import com.vibenote.analysis.flow.web.WebFacts.FilterFact;
import com.vibenote.analysis.flow.web.WebFacts.FilterKind;
import com.vibenote.analysis.structure.HttpCallSite;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** W-1 AC1·AC2·AC5·AC7·AC8 웹 단계 조립 (docs/specs/W-1-web-outer-layer.md 5.2절). */
class WebLayerBuilderTest {

    private static final String CONTROLLER = "src/main/java/a/TodoController.java";
    private static final String SERVICE = "src/main/java/a/TodoService.java";
    private static final String OTHER_SERVICE = "src/main/java/a/UserService.java";
    private static final String VIEW = "frontend/src/views/TodoList.vue";

    /** 표의 모든 카드가 있다고 보고 id는 이름 순서대로 1부터. */
    private static Map<String, Long> allConcepts() {
        Map<String, Long> ids = new HashMap<>();
        long id = 1;
        for (String name : WebConceptNames.all()) {
            ids.put(name, id++);
        }
        return ids;
    }

    private static FlowStep step(int no, Long fileId, String path) {
        return new FlowStep(no, "service", fileId, path, null, "단계", "설명");
    }

    private static List<FlowStep> steps() {
        return List.of(step(1, 101L, CONTROLLER), step(2, 102L, SERVICE));
    }

    private static Map<Long, FileFacts> files(FileFacts... facts) {
        Map<Long, FileFacts> map = new HashMap<>();
        for (FileFacts f : facts) {
            map.put(f.fileId(), f);
        }
        return map;
    }

    private static FileFacts controller(boolean selected, Integer jsonLine) {
        return new FileFacts(101, CONTROLLER, selected, null, 12, jsonLine);
    }

    private static final FileFacts SERVICE_TX = new FileFacts(102, SERVICE, true, 20, null, null);
    private static final FileFacts VIEW_FILE = new FileFacts(131, VIEW, true, null, null, null);
    private static final FilterFact JWT =
            new FilterFact(120, "src/main/java/a/JwtFilter.java", true, 15, FilterKind.FILTER);

    private static List<WebStepKey> keys(List<WebStep> steps) {
        return steps.stream().map(WebStep::key).toList();
    }

    private static WebStep find(FlowWebLayer layer, WebStepKey key) {
        List<WebStep> all = new ArrayList<>(layer.before());
        all.addAll(layer.after());
        return all.stream().filter(s -> s.key() == key).findFirst().orElse(null);
    }

    private static List<String> names(WebStep step) {
        return step.concepts().stream().map(WebConcept::name).toList();
    }

    @Test
    void AC1_근거가_모두_있으면_앞_다섯_뒤_넷_단계를_순서대로_싣는다() {
        WebFacts facts =
                new WebFacts(
                        files(controller(true, 12), SERVICE_TX, VIEW_FILE),
                        List.of(JWT),
                        List.of(
                                new HttpCallSite(131, 42, "POST", "/api/todos"),
                                new HttpCallSite(131, 50, "GET", "/api/todos")));

        FlowWebLayer layer =
                WebLayerBuilder.build("POST", "/api/todos", 101L, steps(), facts, allConcepts());

        assertThat(keys(layer.before()))
                .containsExactly(
                        WebStepKey.BROWSER_EVENT,
                        WebStepKey.FE_CALL,
                        WebStepKey.HTTP_REQUEST,
                        WebStepKey.FILTER,
                        WebStepKey.DISPATCHER);
        assertThat(keys(layer.after()))
                .containsExactly(
                        WebStepKey.TX_COMMIT,
                        WebStepKey.JSON_SERIALIZE,
                        WebStepKey.HTTP_RESPONSE,
                        WebStepKey.SCREEN_UPDATE);
        assertThat(find(layer, WebStepKey.FE_CALL).evidence())
                .containsExactly(new WebEvidence(131L, VIEW, 42));
        assertThat(find(layer, WebStepKey.DISPATCHER).evidence())
                .containsExactly(new WebEvidence(101L, CONTROLLER, 12));
        assertThat(find(layer, WebStepKey.FILTER).evidence())
                .containsExactly(new WebEvidence(120L, "src/main/java/a/JwtFilter.java", 15));
        assertThat(find(layer, WebStepKey.TX_COMMIT).evidence())
                .containsExactly(new WebEvidence(102L, SERVICE, 20));
        assertThat(names(find(layer, WebStepKey.DISPATCHER)))
                .containsExactly(WebConceptNames.DISPATCHER, WebConceptNames.REST_CONTROLLER);
        assertThat(names(find(layer, WebStepKey.BROWSER_EVENT)))
                .containsExactly(WebConceptNames.VUE_EVENT);
        assertThat(names(find(layer, WebStepKey.SCREEN_UPDATE)))
                .containsExactly(WebConceptNames.VUE_REACTIVITY);
        assertThat(find(layer, WebStepKey.FE_CALL).moreEvidence()).isZero();
    }

    @Test
    void AC2_이_API의_FE_호출이_없으면_화면_단계가_없고_controller_단계는_남는다() {
        WebFacts facts =
                new WebFacts(
                        files(controller(true, null), SERVICE_TX, VIEW_FILE),
                        List.of(),
                        List.of(new HttpCallSite(131, 50, "GET", "/api/todos")));

        FlowWebLayer layer =
                WebLayerBuilder.build("POST", "/api/todos", 101L, steps(), facts, allConcepts());

        assertThat(keys(layer.before()))
                .containsExactly(WebStepKey.HTTP_REQUEST, WebStepKey.DISPATCHER);
        // @Controller만 있으면 JSON 직렬화 단계가 없다 (AC6)
        assertThat(keys(layer.after()))
                .containsExactly(WebStepKey.TX_COMMIT, WebStepKey.HTTP_RESPONSE);
    }

    @Test
    void AC2_controller_파일을_모르면_controller_근거_단계가_없다() {
        WebFacts facts = new WebFacts(files(SERVICE_TX), List.of(), List.of());

        FlowWebLayer layer =
                WebLayerBuilder.build("POST", "/api/todos", 101L, steps(), facts, allConcepts());

        assertThat(keys(layer.before())).isEmpty();
        assertThat(keys(layer.after())).containsExactly(WebStepKey.TX_COMMIT);
    }

    @Test
    void AC5_흐름에_든_파일의_Transactional만_세고_앞_3개와_나머지_수를_싣는다() {
        List<FileFacts> facts = new ArrayList<>();
        facts.add(controller(true, 12));
        facts.add(new FileFacts(150, OTHER_SERVICE, true, 7, null, null));
        List<FlowStep> steps = new ArrayList<>(List.of(step(1, 101L, CONTROLLER)));
        for (int i = 0; i < 5; i++) {
            long id = 110 - i;
            facts.add(new FileFacts(id, "s" + id + ".java", true, i + 1, null, null));
            steps.add(step(i + 2, id, "s" + id + ".java"));
        }
        steps.add(step(7, null, "outside/Tx.java"));

        FlowWebLayer layer =
                WebLayerBuilder.build(
                        "POST",
                        "/api/todos",
                        101L,
                        steps,
                        new WebFacts(files(facts.toArray(FileFacts[]::new)), List.of(), List.of()),
                        allConcepts());

        WebStep tx = find(layer, WebStepKey.TX_COMMIT);
        assertThat(tx.evidence())
                .containsExactly(
                        new WebEvidence(106L, "s106.java", 5),
                        new WebEvidence(107L, "s107.java", 4),
                        new WebEvidence(108L, "s108.java", 3));
        assertThat(tx.moreEvidence()).isEqualTo(2);
    }

    @Test
    void AC4_필터는_앞_3개와_나머지_수_보안_설정이면_SecurityFilterChain_카드() {
        List<FilterFact> filters = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            filters.add(new FilterFact(120 + i, "f" + i + ".java", true, 3, FilterKind.FILTER));
        }
        filters.add(new FilterFact(130, "Sec.java", true, 5, FilterKind.SECURITY));

        FlowWebLayer layer =
                WebLayerBuilder.build(
                        "POST",
                        "/api/todos",
                        101L,
                        steps(),
                        new WebFacts(files(controller(true, 12)), filters, List.of()),
                        allConcepts());

        WebStep filter = find(layer, WebStepKey.FILTER);
        assertThat(filter.evidence()).hasSize(3);
        assertThat(filter.moreEvidence()).isEqualTo(2);
        assertThat(names(filter))
                .containsExactly(
                        WebConceptNames.FILTER_INTERCEPTOR, WebConceptNames.SECURITY_FILTER_CHAIN);
    }

    @Test
    /** #468이 바꿨다: 근거는 늘 fileId를 달고, 남에게는 {@link WebLayerBuilder#scope}가 선별 밖 근거를 뺀다. */
    void AC7_이슈468_선별_밖_controller_근거는_주인에게만_실리고_FE_확장자로_카드가_갈린다() {
        FileFacts tsx = new FileFacts(140, "web/src/TodoList.tsx", true, null, null, null);
        FileFacts plain = new FileFacts(141, "web/src/api.ts", true, null, null, null);
        WebFacts react =
                new WebFacts(
                        files(controller(false, 12), tsx),
                        List.of(),
                        List.of(new HttpCallSite(140, 9, "POST", "/api/todos")));
        WebFacts other =
                new WebFacts(
                        files(controller(false, 12), plain),
                        List.of(),
                        List.of(new HttpCallSite(141, 3, "POST", "/api/todos")));

        FlowWebLayer r =
                WebLayerBuilder.build("POST", "/api/todos", 101L, steps(), react, allConcepts());
        FlowWebLayer o =
                WebLayerBuilder.build("POST", "/api/todos", 101L, steps(), other, allConcepts());

        assertThat(find(r, WebStepKey.HTTP_REQUEST).evidence())
                .containsExactly(new WebEvidence(101L, CONTROLLER, 12));
        assertThat(WebLayerBuilder.scope(r, true, react)).isEqualTo(r);
        FlowWebLayer forOthers = WebLayerBuilder.scope(r, false, react);
        assertThat(keys(forOthers.before())).doesNotContain(WebStepKey.HTTP_REQUEST);
        assertThat(forOthers.before().stream().flatMap(s -> s.evidence().stream()))
                .noneMatch(e -> CONTROLLER.equals(e.path()));
        assertThat(names(find(r, WebStepKey.BROWSER_EVENT)))
                .containsExactly(WebConceptNames.REACT_EVENT);
        assertThat(names(find(r, WebStepKey.SCREEN_UPDATE)))
                .containsExactly(WebConceptNames.REACT_STATE);
        assertThat(find(o, WebStepKey.BROWSER_EVENT).concepts()).isEmpty();
        assertThat(names(find(o, WebStepKey.SCREEN_UPDATE)))
                .containsExactly(WebConceptNames.BROWSER_RENDERING);
    }

    @Test
    void AC8_찾지_못한_카드는_빠지고_단계는_남는다() {
        Map<String, Long> some = new HashMap<>(Map.of(WebConceptNames.REST_CONTROLLER, 9L));

        FlowWebLayer layer =
                WebLayerBuilder.build(
                        "POST",
                        "/api/todos",
                        101L,
                        steps(),
                        new WebFacts(files(controller(true, 12)), List.of(), List.of()),
                        some);

        assertThat(find(layer, WebStepKey.DISPATCHER).concepts())
                .containsExactly(new WebConcept(9L, WebConceptNames.REST_CONTROLLER));
        assertThat(find(layer, WebStepKey.HTTP_REQUEST).concepts()).isEmpty();
    }

    // ───────────── #462 실패 흐름·메서드별 트랜잭션 근거 ─────────────

    private static final FileFacts ADVICE =
            new FileFacts(
                    140,
                    "src/main/java/a/GlobalExceptionHandler.java",
                    false,
                    null,
                    null,
                    null,
                    Map.of(),
                    7);

    private static List<FlowStep> symbolSteps(String serviceSymbol) {
        return List.of(
                new FlowStep(1, "controller", 101L, CONTROLLER, "TodoController.create", "t", "d"),
                new FlowStep(2, "service", 102L, SERVICE, serviceSymbol, "t", "d"));
    }

    @Test
    void 이슈462_AC1_실패_흐름은_커밋_대신_롤백과_오류_응답_단계를_싣는다() {
        WebFacts facts =
                new WebFacts(
                        files(controller(true, 12), SERVICE_TX, VIEW_FILE, ADVICE),
                        List.of(),
                        List.of(new HttpCallSite(131, 42, "POST", "/api/todos")));

        FlowWebLayer failure =
                WebLayerBuilder.build(
                        "POST",
                        "/api/todos",
                        com.vibenote.analysis.flow.FlowScenario.FAILURE,
                        101L,
                        steps(),
                        facts,
                        allConcepts());

        assertThat(keys(failure.after()))
                .containsExactly(
                        WebStepKey.TX_ROLLBACK,
                        WebStepKey.ERROR_HANDLER,
                        WebStepKey.HTTP_RESPONSE,
                        WebStepKey.SCREEN_UPDATE);
        assertThat(find(failure, WebStepKey.TX_ROLLBACK).evidence())
                .containsExactly(new WebEvidence(102L, SERVICE, 20));
        // 선별 밖 처리기도 fileId를 단다. 남에게는 scope가 그 단계를 뺀다 (#468)
        WebEvidence advice = find(failure, WebStepKey.ERROR_HANDLER).evidence().get(0);
        assertThat(advice.path()).isEqualTo("src/main/java/a/GlobalExceptionHandler.java");
        assertThat(advice.line()).isEqualTo(7);
        assertThat(advice.fileId()).isNotNull();
        assertThat(keys(WebLayerBuilder.scope(failure, false, facts).after()))
                .doesNotContain(WebStepKey.ERROR_HANDLER);
        assertThat(names(find(failure, WebStepKey.TX_ROLLBACK)))
                .containsExactly(WebConceptNames.TRANSACTIONAL, WebConceptNames.TX_ROLLBACK_RULES);
        assertThat(names(find(failure, WebStepKey.ERROR_HANDLER)))
                .containsExactly(WebConceptNames.GLOBAL_EXCEPTION, WebConceptNames.PROBLEM_DETAIL);

        // AC2: NORMAL은 지금과 같다 (처리기가 있어도 오류 응답 단계 없음)
        FlowWebLayer normal =
                WebLayerBuilder.build("POST", "/api/todos", 101L, steps(), facts, allConcepts());
        assertThat(keys(normal.after()))
                .containsExactly(
                        WebStepKey.TX_COMMIT,
                        WebStepKey.JSON_SERIALIZE,
                        WebStepKey.HTTP_RESPONSE,
                        WebStepKey.SCREEN_UPDATE);
    }

    @Test
    void 이슈462_AC4_트랜잭션_근거는_단계_메서드_다음_클래스_순이고_다른_메서드_줄은_가리키지_않는다() {
        FileFacts methodTx =
                new FileFacts(
                        102,
                        SERVICE,
                        true,
                        null,
                        null,
                        null,
                        Map.of("findAll", 30, "create", 25),
                        null);
        FileFacts otherOnly =
                new FileFacts(102, SERVICE, true, null, null, null, Map.of("findAll", 30), null);
        FileFacts classAndMethod =
                new FileFacts(102, SERVICE, true, 3, null, null, Map.of("findAll", 30), null);

        assertThat(
                        find(
                                        WebLayerBuilder.build(
                                                "POST",
                                                "/api/todos",
                                                101L,
                                                symbolSteps("TodoService.create"),
                                                new WebFacts(
                                                        files(controller(true, 12), methodTx),
                                                        List.of(),
                                                        List.of()),
                                                allConcepts()),
                                        WebStepKey.TX_COMMIT)
                                .evidence())
                .containsExactly(new WebEvidence(102L, SERVICE, 25));
        assertThat(
                        find(
                                WebLayerBuilder.build(
                                        "POST",
                                        "/api/todos",
                                        101L,
                                        symbolSteps("TodoService.create"),
                                        new WebFacts(
                                                files(controller(true, 12), otherOnly),
                                                List.of(),
                                                List.of()),
                                        allConcepts()),
                                WebStepKey.TX_COMMIT))
                .isNull();
        assertThat(
                        find(
                                        WebLayerBuilder.build(
                                                "POST",
                                                "/api/todos",
                                                101L,
                                                symbolSteps("TodoService.create"),
                                                new WebFacts(
                                                        files(controller(true, 12), classAndMethod),
                                                        List.of(),
                                                        List.of()),
                                                allConcepts()),
                                        WebStepKey.TX_COMMIT)
                                .evidence())
                .containsExactly(new WebEvidence(102L, SERVICE, 3));
    }

    @Test
    void 이슈462_리뷰_symbol_형식이_달라도_메서드_이름을_같게_본다() {
        assertThat(WebLayerBuilder.methodOf("TodoService.create")).isEqualTo("create");
        assertThat(WebLayerBuilder.methodOf("TodoService.create()")).isEqualTo("create");
        assertThat(WebLayerBuilder.methodOf("TodoService#create(TodoRequest req)"))
                .isEqualTo("create");
        assertThat(WebLayerBuilder.methodOf("a.b.TodoService::create")).isEqualTo("create");
        assertThat(WebLayerBuilder.methodOf(null)).isEmpty();
    }
}
