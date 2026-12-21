package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.full.GroundingChecker;
import com.vibenote.analysis.full.LlmCallGate;
import com.vibenote.analysis.full.RouteStep;
import com.vibenote.analysis.full.StaticRoute;
import com.vibenote.common.Level;
import com.vibenote.llm.LlmModelNames;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 고른 흐름 전부를 {@code flow_unit} 한 번으로 묶어 이름·한 줄·단계별 "왜"·확인 문항·면접 질문을 받는다 (UX-8a AC4·AC5). 이름이 그 흐름 단계
 * 코드에 없거나 형식이 깨진 흐름만 한 번 다시 부르고, 그래도 이름이 없으면 {@code grounded=false}, 형식이 깨지면 초안 없이(대체 이름) 돌려준다.
 * 트랜잭션 밖에서 부른다.
 */
@Component
public class FlowUnitGenerator {

    public static final String PROMPT_VERSION = "flow-unit-v1";

    /** 흐름당 프롬프트에 넣는 단계 수 상한 (spec 6절). */
    static final int MAX_STEPS = 8;

    static final int TITLE_MAX = 20;
    static final int ONE_LINE_MAX = 60;
    static final int WHY_MAX = 80;

    /**
     * 흐름마다 받아야 하는 최소 확인 문항·면접 질문 수 (AC4). 문항은 프롬프트대로 3개: 예측 문항을 못 만들면 세 번째가 대신 들어간다(AC6·AC7). 모자라면
     * 형식 오류처럼 그 흐름만 한 번 다시 부르고, 그래도 모자라면 초안 없이 PARTIAL이다 (AC5). 질문이 없는 흐름은 면접 단계를 끝낼 수 없어 진행이 멈춘다
     * (AC13).
     */
    static final int MIN_CHECKS = 3;

    static final int MIN_INTERVIEW = 2;

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** 생성 입력. stack은 분석의 스택 요약, knownNames는 인덱스의 파일·선언 이름(실존 검사 보조). */
    public record Input(
            long analysisId,
            Long userId,
            String projectName,
            String stack,
            Level level,
            Set<String> knownNames) {}

    /** 흐름 하나의 결과. draft가 null이면 형식 오류·실패라 대체 이름으로 저장한다 (AC5). */
    public record Generated(StaticRoute route, FlowUnitDraft draft, boolean grounded) {}

    /** partial: 초안 없는 흐름이 있다(FLOWS PARTIAL). model은 캐시·저장용 요청 모델 이름. */
    public record Result(List<Generated> flows, boolean partial, long tokens, String model) {}

    private final LlmCallGate gate;
    private final PromptTemplates templates;
    private final LlmModelNames modelNames;

    public FlowUnitGenerator(
            LlmCallGate gate, PromptTemplates templates, LlmModelNames modelNames) {
        this.gate = gate;
        this.templates = templates;
        this.modelNames = modelNames;
    }

    /**
     * @param contents 단계 파일 id → 원문 (키를 가린 원문)
     * @param stop 예산 소진 등 멈춰야 하는 예외면 true. 그때는 예외를 그대로 던진다
     */
    public Result generate(
            Input in,
            List<StaticRoute> routes,
            Map<Long, String> contents,
            Function<RuntimeException, Boolean> stop) {
        String model = modelNames.modelFor(LlmStage.FLOW_UNIT);
        if (routes.isEmpty()) {
            return new Result(List.of(), false, 0, model);
        }
        long tokens = 0;
        Map<Integer, FlowUnitDraft> first = Map.of();
        try {
            LlmResponse r = call(in, numbered(routes), contents);
            tokens += r.inputTokens() + r.outputTokens();
            first = parse(r.content(), routes);
        } catch (RuntimeException e) {
            if (stop.apply(e)) {
                throw e;
            }
        }
        Map<Integer, StaticRoute> retry = new LinkedHashMap<>();
        for (int i = 0; i < routes.size(); i++) {
            FlowUnitDraft d = first.get(i + 1);
            if (d == null || !missing(d, routes.get(i), contents, in).isEmpty()) {
                retry.put(i + 1, routes.get(i));
            }
        }
        Map<Integer, FlowUnitDraft> second = Map.of();
        if (!retry.isEmpty()) {
            try {
                LlmResponse r = call(in, retry, contents);
                tokens += r.inputTokens() + r.outputTokens();
                second = parse(r.content(), routes);
            } catch (RuntimeException e) {
                if (stop.apply(e)) {
                    throw e;
                }
            }
        }
        List<Generated> out = new ArrayList<>();
        boolean partial = false;
        for (int i = 0; i < routes.size(); i++) {
            StaticRoute route = routes.get(i);
            FlowUnitDraft a = first.get(i + 1);
            FlowUnitDraft b = second.get(i + 1);
            FlowUnitDraft pick;
            if (b != null && (a == null || missing(b, route, contents, in).isEmpty())) {
                pick = b;
            } else {
                pick = a;
            }
            if (pick == null) {
                out.add(new Generated(route, null, route.grounded()));
                partial = true;
                continue;
            }
            out.add(new Generated(route, pick, missing(pick, route, contents, in).isEmpty()));
        }
        return new Result(out, partial, tokens, model);
    }

    private static Map<Integer, StaticRoute> numbered(List<StaticRoute> routes) {
        Map<Integer, StaticRoute> out = new LinkedHashMap<>();
        for (int i = 0; i < routes.size(); i++) {
            out.put(i + 1, routes.get(i));
        }
        return out;
    }

    private LlmResponse call(
            Input in, Map<Integer, StaticRoute> flows, Map<Long, String> contents) {
        StringBuilder blocks = new StringBuilder();
        flows.forEach(
                (no, r) -> {
                    if (!blocks.isEmpty()) {
                        blocks.append("\n\n");
                    }
                    blocks.append(
                            "<<<FLOW no=%d endpoint=%s %s>>>\n"
                                    .formatted(
                                            no,
                                            r.method(),
                                            ExplainPrompts.escapeDelimiters(r.path())));
                    for (RouteStep s : r.steps().stream().limit(MAX_STEPS).toList()) {
                        blocks.append(
                                "<<<STEP order=%d layer=%s file=%s symbol=%s lines=%s>>>\n"
                                        .formatted(
                                                s.order(),
                                                s.layer(),
                                                ExplainPrompts.escapeDelimiters(s.path()),
                                                s.symbol() == null ? "-" : s.symbol(),
                                                s.startLine() == null
                                                        ? "-"
                                                        : s.startLine() + "-" + s.endLine()));
                        if (s.sentence() != null) {
                            blocks.append("경로 문장: ")
                                    .append(ExplainPrompts.escapeDelimiters(s.sentence()))
                                    .append('\n');
                        }
                        blocks.append(
                                        ExplainPrompts.escapeDelimiters(
                                                FlowCode.numbered(
                                                        contents.get(s.fileId()),
                                                        s,
                                                        FlowCode.STEP_CHARS)))
                                .append("<<<END STEP>>>\n");
                    }
                    blocks.append("<<<END FLOW>>>");
                });
        String prompt =
                templates.render(
                        LlmStage.FLOW_UNIT,
                        Map.of(
                                "projectName",
                                ExplainPrompts.escapeDelimiters(
                                        in.projectName() == null ? "" : in.projectName()),
                                "stack",
                                ExplainPrompts.stack(in.stack()),
                                "level",
                                levelText(in.level()),
                                "flows",
                                blocks.toString()));
        return gate.call(
                new LlmRequest(LlmStage.FLOW_UNIT, null, prompt, in.userId(), in.analysisId()));
    }

    static String levelText(Level level) {
        if (level == null) {
            return "주니어";
        }
        return switch (level) {
            case BEGINNER -> "입문자";
            case JUNIOR -> "주니어";
            case SENIOR -> "숙련자";
        };
    }

    /** 흐름 초안 속 이름 중 그 흐름 단계 코드(·인덱스 이름)에 없는 것. */
    static List<String> missing(
            FlowUnitDraft d, StaticRoute route, Map<Long, String> contents, Input in) {
        List<String> symbols = new ArrayList<>(d.stepSymbols());
        List<String> texts = new ArrayList<>();
        texts.add(d.title());
        texts.add(d.oneLine());
        texts.addAll(d.why().values());
        for (FlowUnitDraft.Check c : d.checks()) {
            symbols.addAll(c.symbols());
            texts.add(c.question());
            texts.add(c.explanation());
            texts.addAll(c.choices());
        }
        for (FlowUnitDraft.Interview q : d.interview()) {
            texts.add(q.question());
        }
        Set<String> names = GroundingChecker.names(symbols, texts.toArray(String[]::new));
        return GroundingChecker.missing(
                names, FlowCode.content(route.steps(), contents), in.knownNames());
    }

    /**
     * {@code flows[].no} → 초안. 이름이 비었거나 깨진 흐름은 빠진다(형식 오류). 문항은 4지선다·정답 범위·단계 order가 맞는 것만, 질문은 글이
     * 있는 것만 남긴다. 그러고도 문항이 {@link #MIN_CHECKS}개, 질문이 {@link #MIN_INTERVIEW}개보다 적으면 그 흐름은 빠진다. 글자 상한을
     * 넘으면 자른다.
     */
    static Map<Integer, FlowUnitDraft> parse(String content, List<StaticRoute> routes) {
        Map<Integer, FlowUnitDraft> out = new HashMap<>();
        JsonNode root;
        try {
            root = JSON.readTree(content);
        } catch (RuntimeException e) {
            return out;
        }
        for (JsonNode f : root.path("flows")) {
            int no = f.path("no").isNumber() ? f.path("no").asInt() : -1;
            if (no < 1 || no > routes.size()) {
                continue;
            }
            String title = text(f, "title");
            if (title == null) {
                continue;
            }
            Set<Integer> orders = new java.util.HashSet<>();
            routes.get(no - 1).steps().forEach(s -> orders.add(s.order()));
            Map<Integer, String> why = new HashMap<>();
            List<String> stepSymbols = new ArrayList<>();
            for (JsonNode s : f.path("steps")) {
                String w = text(s, "why");
                if (s.path("order").isNumber()
                        && orders.contains(s.path("order").asInt())
                        && w != null) {
                    why.put(s.path("order").asInt(), clip(w, WHY_MAX));
                    stepSymbols.addAll(strings(s.path("symbols")));
                }
            }
            List<FlowUnitDraft.Check> checks = new ArrayList<>();
            for (JsonNode c : f.path("checks")) {
                String q = text(c, "question");
                List<String> choices = strings(c.path("choices"));
                int answer = c.path("answerIndex").isNumber() ? c.path("answerIndex").asInt() : -1;
                int step = c.path("stepOrder").isNumber() ? c.path("stepOrder").asInt() : -1;
                if (q == null
                        || choices.size() != 4
                        || choices.stream().distinct().count() != 4
                        || answer < 0
                        || answer > 3
                        || !orders.contains(step)) {
                    continue;
                }
                checks.add(
                        new FlowUnitDraft.Check(
                                clip(q, 300),
                                choices.stream().map(x -> clip(x, 120)).toList(),
                                answer,
                                text(c, "explanation"),
                                step,
                                strings(c.path("symbols"))));
            }
            List<FlowUnitDraft.Interview> interview = new ArrayList<>();
            for (JsonNode q : f.path("interview")) {
                String text = text(q, "question");
                if (text == null) {
                    continue;
                }
                List<Integer> refs = new ArrayList<>();
                q.path("stepOrders")
                        .forEach(
                                v -> {
                                    if (v.isNumber()
                                            && orders.contains(v.asInt())
                                            && refs.size() < 3) {
                                        refs.add(v.asInt());
                                    }
                                });
                interview.add(
                        new FlowUnitDraft.Interview(
                                clip(text, 300),
                                strings(q.path("keyPoints")).stream()
                                        .limit(5)
                                        .map(x -> clip(x, 200))
                                        .toList(),
                                refs));
            }
            if (checks.size() < MIN_CHECKS || interview.size() < MIN_INTERVIEW) {
                continue;
            }
            out.put(
                    no,
                    new FlowUnitDraft(
                            clip(title, TITLE_MAX),
                            clip(text(f, "oneLine"), ONE_LINE_MAX),
                            why,
                            stepSymbols,
                            checks,
                            interview));
        }
        return out;
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.path(field);
        if (!v.isString() || v.asString().isBlank()) {
            return null;
        }
        return v.asString().strip();
    }

    private static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(
                v -> {
                    if (v.isString() && !v.asString().isBlank()) {
                        out.add(v.asString().strip());
                    }
                });
        return out;
    }

    static String clip(String s, int max) {
        if (s == null || s.codePointCount(0, s.length()) <= max) {
            return s;
        }
        return s.substring(0, s.offsetByCodePoints(0, max));
    }
}
