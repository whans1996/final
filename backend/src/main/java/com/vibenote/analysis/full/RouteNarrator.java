package com.vibenote.analysis.full;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.llm.LlmModelNames;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * 코드가 만든 요청 경로의 단계마다 한 문장을 쓴다 (AX-1 AC23). 단계가 2개 이상인 경로만 {@code routes-per-call}(5)개씩 보낸다. 문장 속
 * 이름이 그 경로 파일들에 없으면 그 경로만 한 번 다시 보내고, 그래도 없으면 그 단계는 {@code grounded=false}다. 같은 엔드포인트·단계 파일(경로·내용
 * 해시·메서드·줄)·프롬프트 버전·모델이면 저장된 문장을 다시 쓴다. 트랜잭션 밖에서 부른다.
 */
@Component
class RouteNarrator {

    static final String PROMPT_VERSION = "route-v1";

    /** 단계 하나에 넣는 코드 글자 상한 (spec 6절). */
    static final int STEP_CHARS = 2000;

    /** 문장을 붙인 경로. cacheKey가 null이면 문장을 쓰지 않은 경로(단계 1개)거나 실패한 경로다. */
    record Narrated(StaticRoute route, String cacheKey) {}

    /** 묶음 하나가 끝날 때마다 알린다 (진행률). */
    interface Progress {
        void report(int done, int failed, long tokens);
    }

    record Result(List<Narrated> routes, int failed, long tokens) {}

    private final LlmCallGate gate;
    private final PromptTemplates templates;
    private final FullRunProperties properties;
    private final FullRunMapper mapper;
    private final LlmModelNames modelNames;

    RouteNarrator(
            LlmCallGate gate,
            PromptTemplates templates,
            FullRunProperties properties,
            FullRunMapper mapper,
            LlmModelNames modelNames) {
        this.gate = gate;
        this.templates = templates;
        this.properties = properties;
        this.mapper = mapper;
        this.modelNames = modelNames;
    }

    /**
     * @param files 단계 파일 (원문·내용 해시)
     * @param halted 분석이 지워졌거나 다른 실행이 이어받았으면 true. 남은 경로를 LLM에 보내지 않는다
     * @param stop 예산 소진 등 멈춰야 하는 예외면 true. 그때는 남은 경로를 문장 없는 단계로 두고 거기까지의 결과를 돌려준다 (AC17)
     */
    Result narrate(
            DigestGenerator.Context ctx,
            List<StaticRoute> routes,
            Map<Long, FullRunFile> files,
            BooleanSupplier halted,
            Function<RuntimeException, Boolean> stop,
            Progress progress) {
        String model = modelNames.modelFor(LlmStage.ROUTE);
        Narrated[] out = new Narrated[routes.size()];
        List<Integer> todo = new ArrayList<>();
        int done = 0;
        for (int i = 0; i < routes.size(); i++) {
            StaticRoute r = routes.get(i);
            if (r.steps().size() < 2) {
                out[i] = new Narrated(r, null);
                done++;
                continue;
            }
            String key = cacheKey(r, files, model);
            Optional<StaticRoute> cached = cached(r, key);
            if (cached.isPresent()) {
                out[i] = new Narrated(cached.get(), key);
                done++;
            } else {
                todo.add(i);
            }
        }
        progress.report(done, 0, 0);
        int failed = 0;
        long tokens = 0;
        int chunk = Math.max(1, properties.routesPerCall());
        for (int from = 0; from < todo.size(); from += chunk) {
            if (halted.getAsBoolean()) {
                for (int idx : todo.subList(from, todo.size())) {
                    out[idx] = new Narrated(routes.get(idx), null);
                    failed++;
                }
                break;
            }
            List<Integer> part = todo.subList(from, Math.min(todo.size(), from + chunk));
            int partFailed = 0;
            long partTokens = 0;
            try {
                List<StaticRoute> input = part.stream().map(routes::get).toList();
                LlmResponse first = call(ctx, input, files);
                partTokens += first.inputTokens() + first.outputTokens();
                Map<Integer, Map<Integer, Draft>> parsed = parse(first.content());
                List<Integer> retry = new ArrayList<>();
                for (int i = 0; i < input.size(); i++) {
                    if (!complete(input.get(i), parsed.get(i + 1), files, ctx)) {
                        retry.add(i);
                    }
                }
                Map<Integer, Map<Integer, Draft>> again = Map.of();
                String model2 = LlmModelNames.cacheModel(model, first.model());
                if (!retry.isEmpty()) {
                    try {
                        LlmResponse second =
                                call(ctx, retry.stream().map(input::get).toList(), files);
                        partTokens += second.inputTokens() + second.outputTokens();
                        again = parse(second.content());
                    } catch (RuntimeException e) {
                        if (stop.apply(e)) {
                            throw e;
                        }
                    }
                }
                for (int i = 0; i < input.size(); i++) {
                    StaticRoute r = input.get(i);
                    Map<Integer, Draft> drafts = parsed.get(i + 1);
                    int ri = retry.indexOf(i);
                    if (ri >= 0 && again.get(ri + 1) != null) {
                        Map<Integer, Draft> second = again.get(ri + 1);
                        drafts = drafts == null ? second : merge(r, drafts, second, files, ctx);
                    }
                    if (drafts == null || drafts.isEmpty()) {
                        out[part.get(i)] = new Narrated(r, null);
                        partFailed++;
                        continue;
                    }
                    if (!allSteps(r, drafts)) {
                        // 다시 받아도 문장이 빠진 단계가 있으면 받은 문장은 보이되 실패로 세고 캐시하지 않는다 (AC23·AC5, Codex 리뷰)
                        out[part.get(i)] = new Narrated(apply(r, drafts, files, ctx), null);
                        partFailed++;
                        continue;
                    }
                    out[part.get(i)] =
                            new Narrated(apply(r, drafts, files, ctx), cacheKey(r, files, model2));
                }
            } catch (RuntimeException e) {
                for (int i : part) {
                    out[i] = new Narrated(routes.get(i), null);
                }
                partFailed = part.size();
                if (stop.apply(e)) {
                    // 예산 소진: 남은 경로는 코드로 이은 단계만 두고 멈춘다. 이미 만든 문장은 저장되게 돌려준다 (AC17, Codex 리뷰)
                    int rest = 0;
                    for (int j = from + part.size(); j < todo.size(); j++) {
                        int idx = todo.get(j);
                        out[idx] = new Narrated(routes.get(idx), null);
                        rest++;
                    }
                    failed += partFailed + rest;
                    tokens += partTokens;
                    progress.report(done, failed, partTokens);
                    break;
                }
            }
            failed += partFailed;
            tokens += partTokens;
            done += part.size() - partFailed;
            progress.report(done, failed, partTokens);
        }
        return new Result(List.of(out), failed, tokens);
    }

    private Optional<StaticRoute> cached(StaticRoute r, String key) {
        return mapper.findCachedRouteSteps(key)
                .map(FullRunJson::routeSteps)
                .filter(steps -> steps.size() == r.steps().size())
                // 문장이 빠진 단계가 있는 캐시는 쓰지 않는다 (Codex 리뷰)
                .filter(steps -> steps.stream().allMatch(c -> c.sentence() != null))
                .map(
                        steps -> {
                            List<RouteStep> merged = new ArrayList<>();
                            for (int i = 0; i < steps.size(); i++) {
                                RouteStep c = steps.get(i);
                                merged.add(
                                        r.steps().get(i).withSentence(c.sentence(), c.grounded()));
                            }
                            return r.withSteps(merged);
                        });
    }

    private LlmResponse call(
            DigestGenerator.Context ctx, List<StaticRoute> part, Map<Long, FullRunFile> files) {
        StringBuilder blocks = new StringBuilder();
        for (int i = 0; i < part.size(); i++) {
            StaticRoute r = part.get(i);
            if (i > 0) {
                blocks.append("\n\n");
            }
            blocks.append(
                    "<<<ROUTE no=%d endpoint=%s %s>>>\n"
                            .formatted(
                                    i + 1, r.method(), ExplainPrompts.escapeDelimiters(r.path())));
            for (RouteStep s : r.steps()) {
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
                FullRunFile f = files.get(s.fileId());
                blocks.append(ExplainPrompts.escapeDelimiters(snippet(f, s)))
                        .append("<<<END STEP>>>\n");
            }
            blocks.append("<<<END ROUTE>>>");
        }
        String prompt =
                templates.render(
                        LlmStage.ROUTE,
                        Map.of(
                                "projectName",
                                ExplainPrompts.escapeDelimiters(
                                        ctx.projectName() == null ? "" : ctx.projectName()),
                                "stack",
                                ExplainPrompts.stack(ctx.stack()),
                                "routes",
                                blocks.toString()));
        return gate.call(
                new LlmRequest(LlmStage.ROUTE, null, prompt, ctx.userId(), ctx.analysisId()));
    }

    /** 단계 메서드 줄(번호 붙임). 줄 범위가 없으면 파일 앞부분. 단계당 {@link #STEP_CHARS}자까지. */
    static String snippet(FullRunFile f, RouteStep s) {
        if (f == null || f.content() == null) {
            return "";
        }
        String[] lines = f.content().split("\n", -1);
        int start = s.startLine() == null ? 1 : Math.max(1, s.startLine());
        int end = s.endLine() == null ? lines.length : Math.min(lines.length, s.endLine());
        StringBuilder out = new StringBuilder();
        for (int i = start; i <= end; i++) {
            String line = i + ": " + lines[i - 1] + "\n";
            if (out.length() + line.length() > STEP_CHARS) {
                out.append("… (이하 생략)\n");
                break;
            }
            out.append(line);
        }
        return out.toString();
    }

    record Draft(String sentence, List<String> symbols) {}

    /** 모든 단계에 문장이 있으면 true. */
    private static boolean allSteps(StaticRoute r, Map<Integer, Draft> drafts) {
        return r.steps().stream().allMatch(s -> drafts.get(s.order()) != null);
    }

    /** 모든 단계에 문장이 있고 이름이 모두 코드에 있으면 true. */
    private static boolean complete(
            StaticRoute r,
            Map<Integer, Draft> drafts,
            Map<Long, FullRunFile> files,
            DigestGenerator.Context ctx) {
        if (drafts == null) {
            return false;
        }
        String content = content(r, files);
        for (RouteStep s : r.steps()) {
            Draft d = drafts.get(s.order());
            if (d == null || !missing(d, content, ctx).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** 다시 받은 문장이 실존 검사를 통과하거나 처음 것이 없으면 다시 받은 것을 쓴다. */
    private static Map<Integer, Draft> merge(
            StaticRoute r,
            Map<Integer, Draft> first,
            Map<Integer, Draft> second,
            Map<Long, FullRunFile> files,
            DigestGenerator.Context ctx) {
        String content = content(r, files);
        Map<Integer, Draft> out = new HashMap<>(first);
        second.forEach(
                (order, d) -> {
                    Draft old = first.get(order);
                    if (old == null
                            || (!missing(old, content, ctx).isEmpty()
                                    && missing(d, content, ctx).isEmpty())) {
                        out.put(order, d);
                    }
                });
        return out;
    }

    private static StaticRoute apply(
            StaticRoute r,
            Map<Integer, Draft> drafts,
            Map<Long, FullRunFile> files,
            DigestGenerator.Context ctx) {
        String content = content(r, files);
        List<RouteStep> steps = new ArrayList<>();
        for (RouteStep s : r.steps()) {
            Draft d = drafts.get(s.order());
            if (d == null) {
                steps.add(s.withSentence(null, true));
            } else {
                steps.add(
                        s.withSentence(
                                clip(d.sentence(), 300), missing(d, content, ctx).isEmpty()));
            }
        }
        return r.withSteps(steps);
    }

    private static List<String> missing(Draft d, String content, DigestGenerator.Context ctx) {
        Set<String> names = GroundingChecker.names(d.symbols(), d.sentence());
        return GroundingChecker.missing(names, content, ctx.knownNames());
    }

    private static String content(StaticRoute r, Map<Long, FullRunFile> files) {
        StringBuilder s = new StringBuilder();
        for (RouteStep step : r.steps()) {
            FullRunFile f = files.get(step.fileId());
            if (f != null) {
                s.append(f.path())
                        .append('\n')
                        .append(f.content() == null ? "" : f.content())
                        .append('\n');
            }
        }
        return s.toString();
    }

    /** 엔드포인트, 단계 (경로, 내용 해시, 메서드, 줄), 프롬프트 버전, 모델의 SHA-256 (spec 6절 캐시). */
    static String cacheKey(StaticRoute r, Map<Long, FullRunFile> files, String model) {
        StringBuilder s =
                new StringBuilder(PROMPT_VERSION)
                        .append('\n')
                        .append(model)
                        .append('\n')
                        .append(r.method())
                        .append(' ')
                        .append(r.path())
                        .append('\n');
        for (RouteStep step : r.steps()) {
            FullRunFile f = files.get(step.fileId());
            s.append(step.path())
                    .append('\u0000')
                    .append(f == null ? "" : f.contentHash())
                    .append('\u0000')
                    .append(step.symbol())
                    .append('\u0000')
                    .append(step.startLine())
                    .append('-')
                    .append(step.endLine())
                    .append('\n');
        }
        return ModuleSummarizer.sha256(s.toString());
    }

    /** {@code routes[].no} → (단계 order → 문장). 깨진 응답은 빈 지도다. */
    static Map<Integer, Map<Integer, Draft>> parse(String content) {
        Map<Integer, Map<Integer, Draft>> out = new HashMap<>();
        JsonNode root;
        try {
            root = FullRunJson.JSON.readTree(content);
        } catch (RuntimeException e) {
            return out;
        }
        for (JsonNode r : root.path("routes")) {
            if (!r.path("no").isNumber()) {
                continue;
            }
            Map<Integer, Draft> steps = new HashMap<>();
            for (JsonNode s : r.path("steps")) {
                if (s.path("order").isNumber()
                        && s.path("sentence").isString()
                        && !s.path("sentence").asString().isBlank()) {
                    List<String> symbols = new ArrayList<>();
                    s.path("symbols")
                            .forEach(
                                    v -> {
                                        if (v.isString() && !v.asString().isBlank()) {
                                            symbols.add(v.asString().strip());
                                        }
                                    });
                    steps.put(
                            s.path("order").asInt(),
                            new Draft(s.path("sentence").asString().strip(), symbols));
                }
            }
            out.put(r.path("no").asInt(), steps);
        }
        return out;
    }

    private static String clip(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
