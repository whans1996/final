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
    /**
     * @param failed 요약을 받지 못한 모듈 수
     * @param layerFailed 층 요약을 받지 못했으면 1 (모듈이 있는 층에서만). 실행을 PARTIAL로 남겨 다시 채우기로 복구하게 한다 (AC13,
     *     Codex 리뷰)
     */
    record Result(List<ModuleRow> rows, int failed, int layerFailed, long tokens) {}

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
     * 층 묶음 하나를 요약한다. LLM 호출이 실패하면 그 덩어리 모듈만 failed로 센다. 예산 소진 등 호출자가 멈춰야 하는 예외({@code stop}이 참)면 남은
     * 모듈을 failed로 세고 거기까지 만든 요약을 돌려준다 (AC17: 이미 만든 것은 남긴다, Codex 리뷰).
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
        boolean layerFromCache = layerSummary != null;
        boolean layerGrounded = cachedLayer.map(ModuleRow::grounded).orElse(true);
        String layerModel = model;
        int failed = 0;
        long tokens = 0;
        boolean halted = false;
        String layerContent = String.join("\n", contents(modules));
        int chunk = Math.max(1, properties.modulesPerCall());
        // 층 요약은 층의 모든 모듈을 본 응답에서만 받는다: 모든 모듈을 한 번에 보낸 호출이면 그 응답, 아니면(캐시 모듈이 있거나 여러 덩어리) 모듈
        // 요약을 모두 모은 뒤 따로 부른다 (AC13, Codex 리뷰)
        boolean wholeLayerInOneCall = todo.size() == modules.size() && modules.size() <= chunk;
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
                        continue; // 이미 요약한 모듈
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
                                    // 하위 파일 요약이 빠진 채 쓴 요약은 다시 쓰지 않게 캐시 키 없이 둔다 (AC15, Codex 리뷰)
                                    complete(m, briefs) ? cacheKeys.get(m.key()) : null,
                                    LlmModelNames.cacheModel(model, response.model())));
                }
                if (wholeLayerInOneCall && layerSummary == null && parsed.layer() != null) {
                    layerSummary = parsed.layer().summary();
                    layerGrounded = layerGrounded(ctx, parsed.layer(), layerContent);
                    layerModel = LlmModelNames.cacheModel(model, response.model());
                }
            } catch (RuntimeException e) {
                if (stop.apply(e)) {
                    failed +=
                            (int)
                                    todo.subList(from, todo.size()).stream()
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
                    halted = true;
                    break;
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
        if (layerSummary == null && !halted && !wholeLayerInOneCall && !modules.isEmpty()) {
            try {
                LlmResponse response =
                        gate.call(request(ctx, group, layerBlocks(modules, rows, briefs)));
                tokens += response.inputTokens() + response.outputTokens();
                Parsed parsed = parse(response.content());
                if (parsed.layer() != null) {
                    layerSummary = parsed.layer().summary();
                    layerGrounded = layerGrounded(ctx, parsed.layer(), layerContent);
                    layerModel = LlmModelNames.cacheModel(model, response.model());
                }
            } catch (RuntimeException e) {
                stop.apply(e); // 예산 소진이면 호출자가 멈춘다. 층 요약 없이 모듈 요약은 남긴다
            }
        }
        int fileCount = modules.stream().mapToInt(m -> m.files().size()).sum();
        // 새로 쓴 층 요약은 층의 모든 모듈이 캐시해도 되는 완전한 요약일 때만 캐시 키를 단다 (AC15, Codex 리뷰)
        boolean layerComplete =
                layerFromCache
                        || modules.stream()
                                .allMatch(
                                        m ->
                                                rows.stream()
                                                        .anyMatch(
                                                                r ->
                                                                        r.moduleKey()
                                                                                        .equals(
                                                                                                m
                                                                                                        .key())
                                                                                && r.cacheKey()
                                                                                        != null));
        rows.add(
                new ModuleRow(
                        ctx.analysisId(),
                        ModuleRow.layerKey(group),
                        group.name(),
                        group.label(),
                        layerSummary,
                        fileCount,
                        layerGrounded,
                        layerSummary == null || !layerComplete ? null : layerCacheKey,
                        PROMPT_VERSION,
                        layerModel));
        return new Result(rows, failed, layerSummary == null && !modules.isEmpty() ? 1 : 0, tokens);
    }

    private static boolean layerGrounded(
            DigestGenerator.Context ctx, LayerDraft layer, String layerContent) {
        return GroundingChecker.missing(
                        GroundingChecker.names(layer.symbols(), layer.summary()),
                        layerContent,
                        ctx.knownNames())
                .isEmpty();
    }

    private LlmResponse call(
            DigestGenerator.Context ctx,
            LayerGroup group,
            List<ModuleGrouper.Module> part,
            Map<Long, DigestBrief> briefs) {
        StringBuilder blocks = new StringBuilder();
        for (int i = 0; i < part.size(); i++) {
            if (i > 0) {
                blocks.append("\n\n");
            }
            fileBlock(blocks, i + 1, part.get(i), briefs);
        }
        return gate.call(request(ctx, group, blocks.toString()));
    }

    /** 층 요약 전용 호출: 요약이 있는 모듈은 그 이름·요약 한 줄, 없는 모듈은 하위 파일 요약으로 층의 모든 모듈을 보낸다 (AC13). */
    private static String layerBlocks(
            List<ModuleGrouper.Module> modules,
            List<ModuleRow> rows,
            Map<Long, DigestBrief> briefs) {
        Map<String, ModuleRow> byKey = new HashMap<>();
        rows.forEach(r -> byKey.put(r.moduleKey(), r));
        StringBuilder blocks = new StringBuilder();
        for (int i = 0; i < modules.size(); i++) {
            if (i > 0) {
                blocks.append("\n\n");
            }
            ModuleGrouper.Module m = modules.get(i);
            ModuleRow r = byKey.get(m.key());
            if (r == null || r.summary() == null) {
                fileBlock(blocks, i + 1, m, briefs);
                continue;
            }
            blocks.append(
                            "<<<MODULE no=%d key=%s files=%d>>>\n"
                                    .formatted(
                                            i + 1,
                                            ExplainPrompts.escapeDelimiters(m.key()),
                                            m.files().size()))
                    .append("- (모듈 요약) ")
                    .append(
                            ExplainPrompts.escapeDelimiters(
                                    nonNull(r.name()) + " / " + nonNull(r.summary())))
                    .append("\n<<<END MODULE>>>");
        }
        return blocks.toString();
    }

    /** 모듈의 하위 파일 요약(DIGEST)이 모두 있는가. 하나라도 빠졌으면 그 모듈 요약은 다음 분석이 재사용하지 않는다. */
    private static boolean complete(ModuleGrouper.Module m, Map<Long, DigestBrief> briefs) {
        return m.files().stream().allMatch(f -> briefs.containsKey(f.id()));
    }

    private static void fileBlock(
            StringBuilder blocks, int no, ModuleGrouper.Module m, Map<Long, DigestBrief> briefs) {
        blocks.append(
                "<<<MODULE no=%d key=%s files=%d>>>\n"
                        .formatted(no, ExplainPrompts.escapeDelimiters(m.key()), m.files().size()));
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

    private LlmRequest request(DigestGenerator.Context ctx, LayerGroup group, String blocks) {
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
                                blocks));
        return new LlmRequest(LlmStage.MODULE, null, prompt, ctx.userId(), ctx.analysisId());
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
