package com.vibenote.analysis.full;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.llm.LlmModelNames;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * 모듈·층 묶음 요약 (AX-1 AC13~AC15). 모듈 묶음은 {@link ModuleGrouper}가 정하고, LLM은 하위 파일 요약만 보고 이름·한 줄 요약을 쓴다.
 * 같은 하위 파일(경로·내용 해시) 모듈은 캐시를 쓴다. 트랜잭션 밖에서 부른다.
 */
@Component
class ModuleSummarizer {

    static final String PROMPT_VERSION = "module-v1";

    /** 층 묶음 하나의 결과. rows에 없는 모듈은 요약하지 못한 것이다 (failed). */
    record Result(List<ModuleRow> rows, int failed, long tokens) {}

    private final LlmCallGate gate;
    private final PromptTemplates templates;
    private final FullRunProperties properties;
    private final FullRunMapper mapper;
    private final LlmModelNames modelNames;

    ModuleSummarizer(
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
     * 층 묶음 하나를 요약한다. LLM 호출이 실패하면 그 덩어리 모듈만 failed로 센다. 예산 소진 등 호출자가 멈춰야 하는 예외는 {@code stop}이 참이면
     * 다시 던진다.
     */
    Result summarize(
            DigestGenerator.Context ctx,
            LayerGroup group,
            List<ModuleGrouper.Module> modules,
            Map<Long, DigestBrief> briefs,
            Function<RuntimeException, Boolean> stop) {
        String model = modelNames.modelFor(LlmStage.MODULE);
        List<ModuleRow> rows = new ArrayList<>();
        List<ModuleGrouper.Module> todo = new ArrayList<>();
        Map<String, String> cacheKeys = new LinkedHashMap<>();
        for (ModuleGrouper.Module m : modules) {
            String key = cacheKey(m);
            cacheKeys.put(m.key(), key);
            Optional<ModuleRow> cached = mapper.findCachedModule(key, PROMPT_VERSION, model);
            if (cached.isPresent()) {
                rows.add(
                        row(
                                ctx,
                                m,
                                cached.get().name(),
                                cached.get().summary(),
                                cached.get().grounded(),
                                key,
                                model));
            } else {
                todo.add(m);
            }
        }
        String layerCacheKey = sha256(String.join("\n", cacheKeys.values()));
        Optional<ModuleRow> cachedLayer =
                mapper.findCachedModule(layerCacheKey, PROMPT_VERSION, model);
        String layerSummary = cachedLayer.map(ModuleRow::summary).orElse(null);
        boolean layerGrounded = cachedLayer.map(ModuleRow::grounded).orElse(true);
        String layerModel = model;
        if (todo.isEmpty() && cachedLayer.isEmpty()) {
            // 층 요약만 없으면 앞 모듈들로 층 요약을 받는다 (모듈 요약은 캐시 그대로)
            todo.addAll(modules.subList(0, Math.min(modules.size(), properties.modulesPerCall())));
        }
        int failed = 0;
        long tokens = 0;
        String layerContent = String.join("\n", contents(modules));
        int chunk = Math.max(1, properties.modulesPerCall());
        for (int from = 0; from < todo.size(); from += chunk) {
            List<ModuleGrouper.Module> part =
                    todo.subList(from, Math.min(todo.size(), from + chunk));
            try {
                LlmResponse response = call(ctx, group, part, briefs);
                tokens += response.inputTokens() + response.outputTokens();
                Parsed parsed = parse(response.content());
                List<ModuleGrouper.Module> retry = new ArrayList<>();
                for (int i = 0; i < part.size(); i++) {
                    ModuleGrouper.Module m = part.get(i);
                    Draft d = parsed.modules().get(i + 1);
                    if (d != null && !missing(ctx, m, d).isEmpty()) {
                        retry.add(m);
                    }
                }
                Parsed again = null;
                if (!retry.isEmpty()) {
                    // AC14: 이름이 어긋난 모듈만 한 번 다시
                    try {
                        LlmResponse second = call(ctx, group, retry, briefs);
                        tokens += second.inputTokens() + second.outputTokens();
                        again = parse(second.content());
                    } catch (RuntimeException e) {
                        if (stop.apply(e)) {
                            throw e;
                        }
                    }
                }
                for (int i = 0; i < part.size(); i++) {
                    ModuleGrouper.Module m = part.get(i);
                    Draft d = parsed.modules().get(i + 1);
                    int r = retry.indexOf(m);
                    if (r >= 0 && again != null && again.modules().get(r + 1) != null) {
                        d = again.modules().get(r + 1);
                    }
                    if (rows.stream().anyMatch(x -> x.moduleKey().equals(m.key()))) {
                        continue; // 층 요약만 받으려고 다시 보낸 캐시 모듈
                    }
                    if (d == null) {
                        failed++;
                        continue;
                    }
                    rows.add(
                            row(
                                    ctx,
                                    m,
                                    d.name(),
                                    d.summary(),
                                    missing(ctx, m, d).isEmpty(),
                                    cacheKeys.get(m.key()),
                                    LlmModelNames.cacheModel(model, response.model())));
                }
                if (layerSummary == null && parsed.layer() != null) {
                    layerSummary = parsed.layer().summary();
                    layerGrounded =
                            GroundingChecker.missing(
                                            GroundingChecker.names(
                                                    parsed.layer().symbols(), layerSummary),
                                            layerContent,
                                            ctx.knownNames())
                                    .isEmpty();
                    layerModel = LlmModelNames.cacheModel(model, response.model());
                }
            } catch (RuntimeException e) {
                if (stop.apply(e)) {
                    throw e;
                }
                failed +=
                        (int)
                                part.stream()
                                        .filter(
                                                m ->
                                                        rows.stream()
                                                                .noneMatch(
                                                                        x ->
                                                                                x.moduleKey()
                                                                                        .equals(
                                                                                                m
                                                                                                        .key())))
                                        .count();
            }
        }
        int fileCount = modules.stream().mapToInt(m -> m.files().size()).sum();
        rows.add(
                new ModuleRow(
                        ctx.analysisId(),
                        ModuleRow.layerKey(group),
                        group.name(),
                        group.label(),
                        layerSummary,
                        fileCount,
                        layerGrounded,
                        layerSummary == null ? null : layerCacheKey,
                        PROMPT_VERSION,
                        layerModel));
        return new Result(rows, failed, tokens);
    }

    private LlmResponse call(
            DigestGenerator.Context ctx,
            LayerGroup group,
            List<ModuleGrouper.Module> part,
            Map<Long, DigestBrief> briefs) {
        StringBuilder blocks = new StringBuilder();
        for (int i = 0; i < part.size(); i++) {
            ModuleGrouper.Module m = part.get(i);
            if (i > 0) {
                blocks.append("\n\n");
            }
            blocks.append(
                    "<<<MODULE no=%d key=%s files=%d>>>\n"
                            .formatted(
                                    i + 1,
                                    ExplainPrompts.escapeDelimiters(m.key()),
                                    m.files().size()));
            for (FullRunFile f : m.files()) {
                DigestBrief b = briefs.get(f.id());
                blocks.append("- ")
                        .append(ExplainPrompts.escapeDelimiters(f.path()))
                        .append(": ")
                        .append(
                                b == null
                                        ? "(요약 없음)"
                                        : ExplainPrompts.escapeDelimiters(
                                                nonNull(b.role()) + " / " + nonNull(b.summary())))
                        .append('\n');
            }
            blocks.append("<<<END MODULE>>>");
        }
        String prompt =
                templates.render(
                        LlmStage.MODULE,
                        Map.of(
                                "projectName",
                                ExplainPrompts.escapeDelimiters(nonNull(ctx.projectName())),
                                "layerLabel",
                                group.label(),
                                "stack",
                                ExplainPrompts.stack(ctx.stack()),
                                "modules",
                                blocks.toString()));
        return gate.call(
                new LlmRequest(LlmStage.MODULE, null, prompt, ctx.userId(), ctx.analysisId()));
    }

    private static List<String> missing(
            DigestGenerator.Context ctx, ModuleGrouper.Module m, Draft d) {
        Set<String> names = GroundingChecker.names(d.symbols(), d.name(), d.summary());
        return GroundingChecker.missing(
                names, String.join("\n", contents(List.of(m))), ctx.knownNames());
    }

    private static List<String> contents(List<ModuleGrouper.Module> modules) {
        List<String> out = new ArrayList<>();
        for (ModuleGrouper.Module m : modules) {
            for (FullRunFile f : m.files()) {
                out.add(f.path());
                out.add(f.content() == null ? "" : f.content());
            }
        }
        return out;
    }

    private static ModuleRow row(
            DigestGenerator.Context ctx,
            ModuleGrouper.Module m,
            String name,
            String summary,
            boolean grounded,
            String cacheKey,
            String model) {
        return new ModuleRow(
                ctx.analysisId(),
                m.key(),
                m.group().name(),
                clip(name, 60),
                clip(summary, 500),
                m.files().size(),
                grounded,
                cacheKey,
                PROMPT_VERSION,
                model);
    }

    /** AC15: 하위 파일 (path, content_hash)을 정렬해 잇고 SHA-256. */
    static String cacheKey(ModuleGrouper.Module m) {
        StringBuilder s = new StringBuilder(m.group().name()).append('\n');
        m.files().stream()
                .map(f -> f.path() + "\u0000" + f.contentHash())
                .sorted()
                .forEach(x -> s.append(x).append('\n'));
        return sha256(s.toString());
    }

    static String sha256(String value) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    record Draft(String name, String summary, List<String> symbols) {}

    record LayerDraft(String summary, List<String> symbols) {}

    record Parsed(Map<Integer, Draft> modules, LayerDraft layer) {}

    static Parsed parse(String content) {
        Map<Integer, Draft> modules = new HashMap<>();
        JsonNode root;
        try {
            root = FullRunJson.JSON.readTree(content);
        } catch (RuntimeException e) {
            return new Parsed(modules, null);
        }
        for (JsonNode m : root.path("modules")) {
            if (m.path("no").isNumber()
                    && m.path("summary").isString()
                    && !m.path("summary").asString().isBlank()) {
                modules.put(
                        m.path("no").asInt(),
                        new Draft(
                                text(m.path("name")),
                                m.path("summary").asString().strip(),
                                strings(m.path("symbols"))));
            }
        }
        JsonNode layer = root.path("layer");
        LayerDraft layerDraft =
                layer.path("summary").isString() && !layer.path("summary").asString().isBlank()
                        ? new LayerDraft(
                                layer.path("summary").asString().strip(),
                                strings(layer.path("symbols")))
                        : null;
        return new Parsed(modules, layerDraft);
    }

    private static String text(JsonNode v) {
        return v.isString() && !v.asString().isBlank() ? v.asString().strip() : null;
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

    private static String clip(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }

    private static String nonNull(String s) {
        return s == null ? "" : s;
    }
}
