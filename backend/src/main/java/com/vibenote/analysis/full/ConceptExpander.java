package com.vibenote.analysis.full;

import com.vibenote.analysis.concept.ConceptResponseParser;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.flow.FileSymbol;
import com.vibenote.analysis.flow.FileSymbols;
import com.vibenote.concept.ConceptStatus;
import com.vibenote.concept.domain.Concept;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/**
 * 개념 보강 (AX-1 AC28). 모듈 요약·선별 밖 파일의 역할과 이름@줄·기존 카드 목록을 보고 선별 밖 파일에서만 쓰인 개념을 받는다. 근거 줄이 실존하고 그 줄에 근거
 * 이름이 있어야 남기고, 카드 매칭은 개념 추출과 같은 이름·별칭 규칙이다. 카드 목록에 없는 개념은 버린다 (보강은 초안 카드를 만들지 않는다).
 *
 * <p>LLM은 트랜잭션 밖에서 부른다. 형식 오류는 한 번 다시 보낸다.
 */
@Component
class ConceptExpander {

    static final String PROMPT_VERSION = "concept-expand-v1";
    static final int MAX_FILES = 150;
    static final int MAX_SYMBOLS = 8;
    static final int CATALOG_CHARS = 6000;
    static final int MAX_NOTE = 300;

    private final LlmCallGate gate;
    private final PromptTemplates templates;
    private final FullRunProperties properties;

    ConceptExpander(LlmCallGate gate, PromptTemplates templates, FullRunProperties properties) {
        this.gate = gate;
        this.templates = templates;
        this.properties = properties;
    }

    /** 보강 개념 하나. lineHint는 {@code L12} 꼴. */
    record Expanded(long conceptId, long fileId, String lineHint, String contextNote) {}

    /**
     * @param failed 형식 오류 두 번·LLM 실패
     */
    record Result(List<Expanded> concepts, long tokens, boolean failed) {}

    /**
     * @param catalog 카드 전체 (상태 무관, 이름 매칭에 숨긴 카드도 쓴다)
     * @param linked 이 분석에 이미 연결된 카드 id
     * @param modules 저장된 모듈 요약
     * @param candidates 선별 밖 코드 파일 (원문 포함)
     * @param briefs 파일 id → 붙은 요약
     * @param stop 예산 소진이면 true (예외를 삼키고 실패로 센다)
     */
    Result expand(
            DigestGenerator.Context ctx,
            List<Concept> catalog,
            Set<Long> linked,
            List<ModuleRow> modules,
            List<FullRunFile> candidates,
            Map<Long, DigestBrief> briefs,
            Function<RuntimeException, Boolean> stop) {
        List<Concept> listed =
                catalog.stream()
                        .filter(c -> c.getStatus() != ConceptStatus.HIDDEN)
                        .filter(c -> !linked.contains(c.getId()))
                        .sorted(Comparator.comparing(Concept::getId))
                        .toList();
        List<FullRunFile> files =
                candidates.stream()
                        .filter(f -> !f.selected() && f.content() != null)
                        .sorted(Comparator.comparing(FullRunFile::path))
                        .limit(MAX_FILES)
                        .toList();
        if (listed.isEmpty() || files.isEmpty()) {
            return new Result(List.of(), 0, false);
        }
        String catalogText =
                ExplainPrompts.limitLines(
                        listed.stream()
                                .map(
                                        c ->
                                                ExplainPrompts.escapeDelimiters(
                                                        c.getId()
                                                                + " | "
                                                                + c.getName().replaceAll("\\R", " ")
                                                                + " | "
                                                                + c.getCategory()))
                                .toList(),
                        CATALOG_CHARS,
                        "개");
        Set<Long> catalogIds = new HashSet<>();
        catalogText
                .lines()
                .map(l -> l.split(" \\| ", 2)[0])
                .filter(id -> id.matches("\\d{1,18}"))
                .forEach(id -> catalogIds.add(Long.parseLong(id)));
        String prompt =
                templates.render(
                        LlmStage.CONCEPT_EXPAND,
                        Map.of(
                                "projectName",
                                ExplainPrompts.escapeDelimiters(nonNull(ctx.projectName())),
                                "stack",
                                ExplainPrompts.stack(ctx.stack()),
                                "maxConcepts",
                                String.valueOf(properties.maxConcepts()),
                                "catalog",
                                catalogText,
                                "linked",
                                linkedText(catalog, linked),
                                "modules",
                                modulesText(modules),
                                "files",
                                filesText(files, briefs)));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.CONCEPT_EXPAND, null, prompt, ctx.userId(), ctx.analysisId());
        long tokens = 0;
        for (int attempt = 0; attempt < 2; attempt++) {
            LlmResponse response;
            try {
                response = gate.call(request);
            } catch (RuntimeException e) {
                stop.apply(e);
                return new Result(List.of(), tokens, true);
            }
            tokens += response.inputTokens() + response.outputTokens();
            try {
                JsonNode root = FullRunJson.JSON.readTree(response.content());
                JsonNode items = root.get("concepts");
                if (items == null || !items.isArray()) {
                    continue;
                }
                return new Result(parse(items, catalog, catalogIds, linked, files), tokens, false);
            } catch (JacksonException e) {
                // 형식 오류는 한 번 다시 보낸다
            }
        }
        return new Result(List.of(), tokens, true);
    }

    private List<Expanded> parse(
            JsonNode items,
            List<Concept> catalog,
            Set<Long> catalogIds,
            Set<Long> linked,
            List<FullRunFile> files) {
        List<Expanded> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>(linked);
        for (JsonNode item : items) {
            if (out.size() >= properties.maxConcepts()) {
                break;
            }
            int fileNo = item.path("fileNo").isIntegralNumber() ? item.path("fileNo").asInt() : 0;
            int line = item.path("line").isIntegralNumber() ? item.path("line").asInt() : 0;
            String symbol = text(item, "symbol");
            if (fileNo < 1 || fileNo > files.size() || symbol.isBlank()) {
                continue;
            }
            FullRunFile file = files.get(fileNo - 1);
            List<String> lines = file.content().lines().toList();
            if (!GroundingChecker.validEvidence(lines, line, line, symbol)) {
                continue;
            }
            Long conceptId = conceptId(item, catalog, catalogIds);
            if (conceptId == null || !seen.add(conceptId)) {
                continue;
            }
            String note = text(item, "contextNote").strip();
            out.add(
                    new Expanded(
                            conceptId,
                            file.id(),
                            "L" + line,
                            note.isEmpty()
                                    ? null
                                    : note.substring(0, Math.min(MAX_NOTE, note.length()))));
        }
        return out;
    }

    private static Long conceptId(JsonNode item, List<Concept> catalog, Set<Long> catalogIds) {
        JsonNode id = item.get("conceptId");
        if (id != null && id.isIntegralNumber() && id.canConvertToLong()) {
            return catalogIds.contains(id.asLong()) ? id.asLong() : null;
        }
        return ConceptResponseParser.matchExisting(text(item, "name"), catalog)
                .map(Concept::getId)
                .orElse(null);
    }

    private static String linkedText(List<Concept> catalog, Set<Long> linked) {
        List<String> names =
                catalog.stream()
                        .filter(c -> linked.contains(c.getId()))
                        .map(c -> "- " + ExplainPrompts.escapeDelimiters(c.getName()))
                        .toList();
        return names.isEmpty() ? "(없음)" : String.join("\n", names);
    }

    private static String modulesText(List<ModuleRow> modules) {
        List<String> lines = new ArrayList<>();
        for (ModuleRow m : modules) {
            if (m.summary() == null || m.moduleKey().startsWith("#")) {
                continue;
            }
            lines.add(
                    "- " + ExplainPrompts.escapeDelimiters(nonNull(m.name()) + ": " + m.summary()));
        }
        return lines.isEmpty() ? "(없음)" : String.join("\n", lines);
    }

    /** {@code 번호. 경로 [층] 역할 / 이름@줄, ...}. 이름은 코드에서 뽑은 선언이다. */
    static String filesText(List<FullRunFile> files, Map<Long, DigestBrief> briefs) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < files.size(); i++) {
            FullRunFile f = files.get(i);
            DigestBrief brief = briefs.get(f.id());
            Set<String> symbols = new LinkedHashSet<>();
            for (FileSymbol s : FileSymbols.list(f.content(), f.path())) {
                if (symbols.size() == MAX_SYMBOLS) {
                    break;
                }
                symbols.add(s.name() + "@" + s.startLine());
            }
            out.append(i + 1)
                    .append(". ")
                    .append(ExplainPrompts.escapeDelimiters(f.path()))
                    .append(" [")
                    .append(f.layer())
                    .append("] ")
                    .append(
                            ExplainPrompts.escapeDelimiters(
                                    brief == null || brief.role() == null
                                            ? "-"
                                            : brief.role().replaceAll("\\R", " ")))
                    .append(" / ")
                    .append(symbols.isEmpty() ? "-" : String.join(", ", symbols))
                    .append('\n');
        }
        return out.toString().strip();
    }

    private static String text(JsonNode item, String field) {
        JsonNode v = item.get(field);
        return v != null && v.isString() ? v.asString() : "";
    }

    private static String nonNull(String s) {
        return s == null ? "" : s;
    }
}
