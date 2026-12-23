package com.vibenote.analysis.explain;

import static com.vibenote.analysis.explain.LlmJsonCall.cut;
import static com.vibenote.analysis.explain.LlmJsonCall.text;

import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview.LayerRole;
import com.vibenote.analysis.explain.AnalysisOverview.ReadingStep;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.analysis.pipeline.AnalysisFailedException;
import com.vibenote.analysis.pipeline.Layer;
import com.vibenote.analysis.pipeline.UnsupportedFiles;
import com.vibenote.analysis.stack.StackDetector;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 프로젝트 개요를 LLM 1회로 만든다 (F-06 AC2·AC5·AC6·AC8). 개요가 없으면 파일 설명의 맥락도 없으므로 실패하면 분석을 멈춘다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석).
 */
@Component
public class OverviewExplainer {

    private static final Logger log = LoggerFactory.getLogger(OverviewExplainer.class);

    static final int MAX_SUMMARY = 800;
    static final int MAX_TECH = 10;
    static final int MAX_TECH_LENGTH = 40;
    static final int MAX_LAYER_ROLE = 300;
    static final int MAX_READING = 5;
    static final int MAX_REASON = 200;
    static final int MAX_METAPHOR_THEME = 30;
    static final int MAX_METAPHOR_MAPPINGS = 8;
    static final int MAX_METAPHOR_ROLE = 60;

    /** LLM 응답에서 받는 layer. 인덱스에만 있는 test·migration·doc은 뺀다 (F-26a 5.3절). */
    private static final Set<String> LAYERS =
            Arrays.stream(Layer.values())
                    .filter(l -> !l.indexOnly())
                    .map(Layer::value)
                    .collect(Collectors.toSet());

    /** 감지 DB가 있으면 모델 techStack에서 빼는 관계형 DB 이름 조각 (UC-3 Q6, 소문자·공백 없이). */
    private static final List<String> RELATIONAL_DB =
            List.of("mysql", "postgresql", "postgres", "sqlite", "mariadb", "h2");

    private final LlmClient llm;
    private final PromptTemplates templates;
    private final ExplainProperties properties;

    public OverviewExplainer(
            LlmClient llm, PromptTemplates templates, ExplainProperties properties) {
        this.llm = llm;
        this.templates = templates;
        this.properties = properties;
    }

    /**
     * @param files 선별 파일 (코드 블록·readingOrder 파일 id)
     * @param index 인덱스 전체 (README·파일 목록, F-26a 5.6절)
     * @return 검증·정리한 개요 + {@code apis}
     * @throws AnalysisFailedException LLM이 응답하지 못하면 LLM_503, 두 번 다 형식이 틀리면 LLM_502
     */
    public AnalysisOverview explain(
            Analysis analysis,
            List<AnalysisFile> files,
            List<AnalysisFile> index,
            List<ApiEndpoint> apis) {
        return explain(analysis, analysis.getLevel(), files, index, apis);
    }

    /** 분석의 원래 수준이 아닌 {@code level}로 만든다 (WP-6 AC3 수준 전환). */
    public AnalysisOverview explain(
            Analysis analysis,
            Level level,
            List<AnalysisFile> files,
            List<AnalysisFile> index,
            List<ApiEndpoint> apis) {
        ExplainPrompts.OverviewInput input =
                ExplainPrompts.overviewInput(
                        files,
                        index,
                        apis,
                        unsupported(analysis.getUnsupportedExtensionsJson()),
                        properties.overviewMaxChars(),
                        properties.readmeMaxChars());
        StackDetector.Detected detected = StackDetector.detectIndex(index);
        String prompt =
                templates.render(
                        LlmStage.OVERVIEW,
                        level,
                        Map.of(
                                "buildSummary",
                                input.buildSummary(),
                                "stack",
                                ExplainPrompts.stack(analysis.getStackSummary()),
                                "projectName",
                                ExplainPrompts.escapeDelimiters(analysis.getProjectName()),
                                "readme",
                                input.readme(),
                                "fileTree",
                                input.fileTree(),
                                "apis",
                                input.apis(),
                                "sources",
                                input.sources(),
                                "userFocus",
                                ExplainPrompts.userFocus(analysis.getFocus())));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.OVERVIEW, level, prompt, analysis.getUserId(), analysis.getId());
        Map<String, Long> fileIds = new HashMap<>();
        files.forEach(f -> fileIds.putIfAbsent(f.getPath(), f.getId()));
        try {
            return LlmJsonCall.call(
                            llm,
                            request,
                            root -> parse(root, fileIds, apis, level == Level.BEGINNER, detected))
                    .orElseThrow(() -> new AnalysisFailedException(ErrorCode.LLM_502));
        } catch (BusinessException e) {
            if (e.getErrorCode() == ErrorCode.LLM_503) {
                throw new AnalysisFailedException(ErrorCode.LLM_503);
            }
            throw e;
        }
    }

    private static AnalysisOverview parse(
            JsonNode root,
            Map<String, Long> fileIds,
            List<ApiEndpoint> apis,
            boolean beginner,
            StackDetector.Detected detected) {
        if (!root.isObject()) {
            throw new InvalidResponseException("객체가 아님");
        }
        String summary = text(root, "summary");
        if (summary.isBlank()) {
            throw new InvalidResponseException("summary가 비어 있음");
        }
        JsonNode techStack = array(root, "techStack", true);
        JsonNode layers = array(root, "layers", true);
        JsonNode readingOrder = array(root, "readingOrder", false);

        List<String> modelTech = new ArrayList<>();
        for (JsonNode t : techStack) {
            if (!t.isString()) {
                throw new InvalidResponseException("techStack 항목이 문자열이 아님");
            }
            if (!t.asString().isBlank()) {
                modelTech.add(cut(t.asString().strip(), MAX_TECH_LENGTH));
            }
        }
        List<String> tech = mergeTech(detected, modelTech);

        List<LayerRole> layerRoles = new ArrayList<>();
        for (JsonNode l : layers) {
            JsonNode layer = l.get("layer");
            JsonNode role = l.get("role");
            if (layer != null
                    && layer.isString()
                    && LAYERS.contains(layer.asString())
                    && role != null
                    && role.isString()) {
                layerRoles.add(
                        new LayerRole(layer.asString(), cut(role.asString(), MAX_LAYER_ROLE)));
            }
        }

        List<ReadingStep> steps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int outside = 0;
        if (readingOrder != null) {
            for (JsonNode r : readingOrder) {
                JsonNode path = r.get("path");
                if (path != null && path.isString() && !fileIds.containsKey(path.asString())) {
                    outside++;
                }
                if (steps.size() >= MAX_READING
                        || path == null
                        || !path.isString()
                        || !fileIds.containsKey(path.asString())
                        || !seen.add(path.asString())) {
                    continue;
                }
                JsonNode reason = r.get("reason");
                steps.add(
                        new ReadingStep(
                                fileIds.get(path.asString()),
                                path.asString(),
                                reason != null && reason.isString()
                                        ? cut(reason.asString(), MAX_REASON)
                                        : ""));
            }
        }
        if (outside > 0) {
            // F-26b AC11(#156): 선별 파일이 아닌 경로는 상세를 열 수 없으므로 버린다. 분석은 계속한다
            log.info("개요 readingOrder에서 선별 밖 경로 {}개를 버림", outside);
        }
        return new AnalysisOverview(
                cut(summary, MAX_SUMMARY),
                tech,
                layerRoles,
                steps,
                List.copyOf(apis),
                beginner ? metaphor(root.get("metaphor")) : null);
    }

    /**
     * 감지한 이름(백엔드·프런트·DB·도구 순)을 앞에 두고 모델 항목을 대소문자 무시로 중복 없이 잇는다 (UC-3 Q6, {@value #MAX_TECH}개 상한).
     * 감지한 DB가 있으면 모델이 쓴 관계형 DB 이름은 뺀다 (코드에서 확인한 DB와 다른 이름을 지어내지 않게).
     */
    static List<String> mergeTech(StackDetector.Detected detected, List<String> modelTech) {
        boolean dbDetected = !detected.databases().isEmpty();
        Map<String, String> merged = new LinkedHashMap<>();
        for (String name : detected.all()) {
            merged.putIfAbsent(name.toLowerCase(Locale.ROOT), cut(name, MAX_TECH_LENGTH));
        }
        for (String name : modelTech) {
            String key = name.toLowerCase(Locale.ROOT);
            if (dbDetected && relationalDb(key) && !merged.containsKey(key)) {
                continue;
            }
            merged.putIfAbsent(key, name);
        }
        return merged.values().stream().limit(MAX_TECH).toList();
    }

    private static boolean relationalDb(String lowerName) {
        String compact = lowerName.replace(" ", "");
        return RELATIONAL_DB.stream()
                .anyMatch(db -> db.equals("h2") ? compact.equals("h2") : compact.contains(db));
    }

    /** {@code analyses.unsupported_extensions} JSON. 없거나 깨졌으면 빈 목록. */
    static List<UnsupportedFiles.Extension> unsupported(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return UnsupportedFiles.shown(
                    List.of(JSON.readValue(json, UnsupportedFiles.Extension[].class)));
        } catch (JacksonException e) {
            log.warn("unsupported_extensions를 읽지 못함: {}", e.getOriginalMessage());
            return List.of();
        }
    }

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** 입문 개요의 비유 (WP-6 AC15). 하나라도 규칙에 맞지 않으면 비유만 버리고(null) 개요는 그대로 쓴다. */
    static AnalysisOverview.Metaphor metaphor(JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        JsonNode theme = node.get("theme");
        JsonNode mappings = node.get("mappings");
        if (theme == null
                || !theme.isString()
                || !fits(theme.asString(), MAX_METAPHOR_THEME)
                || mappings == null
                || !mappings.isArray()
                || mappings.isEmpty()
                || mappings.size() > MAX_METAPHOR_MAPPINGS) {
            log.info("개요 비유가 규칙에 맞지 않아 버림");
            return null;
        }
        List<LayerRole> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (JsonNode m : mappings) {
            JsonNode layer = m.get("layer");
            JsonNode role = m.get("role");
            if (layer == null
                    || !layer.isString()
                    || !LAYERS.contains(layer.asString())
                    || role == null
                    || !role.isString()
                    || !fits(role.asString(), MAX_METAPHOR_ROLE)) {
                log.info("개요 비유가 규칙에 맞지 않아 버림");
                return null;
            }
            // 같은 레이어가 다시 오면 처음 역할만 남긴다 (FE 목록 키가 겹치지 않게, PR② 리뷰)
            if (seen.add(layer.asString())) {
                result.add(new LayerRole(layer.asString(), role.asString().strip()));
            }
        }
        return new AnalysisOverview.Metaphor(theme.asString().strip(), List.copyOf(result));
    }

    private static boolean fits(String value, int max) {
        String v = value.strip();
        return !v.isEmpty() && v.length() <= max;
    }

    /** 배열 필드. 필수가 아니면 없거나 null일 때 null을 돌려준다. */
    private static JsonNode array(JsonNode root, String field, boolean required) {
        JsonNode node = root.get(field);
        if (!required && (node == null || node.isNull())) {
            return null;
        }
        if (node == null || !node.isArray()) {
            throw new InvalidResponseException(field + "가 배열이 아님");
        }
        return node;
    }
}
