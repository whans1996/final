package com.vibenote.analysis.level;

import static com.vibenote.analysis.explain.LlmJsonCall.cut;
import static com.vibenote.analysis.explain.LlmJsonCall.text;

import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.ExplainProperties;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.flow.AnalysisFlow;
import com.vibenote.analysis.flow.FlowContextBuilder;
import com.vibenote.analysis.flow.FlowProperties;
import com.vibenote.analysis.flow.FlowStep;
import com.vibenote.analysis.level.LevelContent.StepText;
import com.vibenote.common.Level;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * DONE 흐름 하나의 요약·단계 글을 다른 수준으로 다시 쓴다 (WP-6 AC4, 단계 {@code flow_level}). 단계의
 * 개수·순서·layer·path·symbol은 원래 흐름 것을 그대로 두고 글만 받는다. 응답 단계 수나 번호가 원래와 다르면 형식 오류(1회 재시도 뒤 empty)다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석).
 */
@Component
public class FlowLevelExplainer {

    static final int MAX_SUMMARY = 500;
    static final int MAX_TITLE = 60;
    static final int MAX_DESCRIPTION = 600;

    private final LlmClient llm;
    private final PromptTemplates templates;
    private final FlowProperties properties;
    private final ExplainProperties explainProperties;

    public FlowLevelExplainer(
            LlmClient llm,
            PromptTemplates templates,
            FlowProperties properties,
            ExplainProperties explainProperties) {
        this.llm = llm;
        this.templates = templates;
        this.properties = properties;
        this.explainProperties = explainProperties;
    }

    /**
     * @param overviewSummary 그 수준의 개요 요약 (없으면 원래 개요 요약)
     * @param metaphor 입문 개요의 비유 (WP-6 AC16). 입문 템플릿만 쓴다. 없으면 null
     * @param files 선별 파일 + 선별 밖 controller·service·mapper ({@code
     *     AnalysisService#findApiAndFlowFiles})
     * @param api 흐름의 API (개요 {@code apis}). 없으면 단계 파일로 입력을 고른다
     * @return 두 번 다 형식이 틀리면 empty
     * @throws com.vibenote.common.exception.BusinessException LLM이 응답하지 못함
     */
    public Optional<LevelContent> explain(
            Analysis analysis,
            Level level,
            String overviewSummary,
            AnalysisOverview.Metaphor metaphor,
            AnalysisFlow flow,
            List<AnalysisFile> files,
            ApiEndpoint api) {
        List<FlowStep> steps = List.of(flow.getSteps());
        String prompt =
                templates.render(
                        LlmStage.FLOW_LEVEL,
                        level,
                        Map.of(
                                "stack",
                                ExplainPrompts.stack(analysis.getStackSummary()),
                                "projectName",
                                ExplainPrompts.escapeDelimiters(analysis.getProjectName()),
                                "endpoint",
                                ExplainPrompts.escapeDelimiters(flow.getEndpoint()),
                                "overviewSummary",
                                ExplainPrompts.escapeDelimiters(
                                        Objects.requireNonNullElse(overviewSummary, "")),
                                "projectMetaphor",
                                ExplainPrompts.metaphor(metaphor),
                                "steps",
                                steps(steps),
                                "files",
                                FlowContextBuilder.render(
                                        inputFiles(
                                                files,
                                                api,
                                                steps,
                                                flow.getScenario()
                                                        == com.vibenote.analysis.flow.FlowScenario
                                                                .FAILURE),
                                        explainProperties.maxFileChars(),
                                        properties.maxChars())));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.FLOW_LEVEL, level, prompt, analysis.getUserId(), analysis.getId());
        return LlmJsonCall.call(llm, request, root -> parse(root, steps.size()));
    }

    /** 단계 목록: {@code <<<STEP no=n layer=.. path=.. symbol=..>>>} + 원래 단계 이름. */
    static String steps(List<FlowStep> steps) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < steps.size(); i++) {
            FlowStep s = steps.get(i);
            if (i > 0) {
                out.append("\n\n");
            }
            out.append("<<<STEP no=")
                    .append(i + 1)
                    .append(" layer=")
                    .append(s.layer() == null ? "-" : s.layer())
                    .append(" path=")
                    .append(ExplainPrompts.escapeDelimiters(s.path()))
                    .append(" symbol=")
                    .append(s.symbol() == null ? "-" : ExplainPrompts.escapeDelimiters(s.symbol()))
                    .append(">>>\n원래 단계 이름: ")
                    .append(ExplainPrompts.escapeDelimiters(s.title()))
                    .append("\n<<<END STEP>>>");
        }
        return out.toString();
    }

    /** 원래 흐름 생성과 같은 입력 파일. API를 찾지 못하면 단계의 파일을 단계 순서로 쓴다. */
    private List<AnalysisFile> inputFiles(
            List<AnalysisFile> files, ApiEndpoint api, List<FlowStep> steps, boolean failure) {
        if (api != null) {
            // 실패 흐름이면 생성 때처럼 예외 처리기 파일도 넣는다 (#462 리뷰 권장 3)
            List<AnalysisFile> input =
                    FlowContextBuilder.inputFiles(
                            files, api.fileId(), properties.maxFiles(), failure);
            if (!input.isEmpty()) {
                return input;
            }
        }
        Map<String, AnalysisFile> byPath = new HashMap<>();
        files.forEach(f -> byPath.putIfAbsent(f.getPath(), f));
        Set<AnalysisFile> picked = new LinkedHashSet<>();
        for (FlowStep s : steps) {
            AnalysisFile f = byPath.get(s.path());
            if (f != null) {
                picked.add(f);
            }
        }
        return picked.stream().limit(properties.maxFiles()).toList();
    }

    /**
     * @throws InvalidResponseException 형식이 틀림 (요약 없음, 단계 수·번호가 원래와 다름, 글 없음)
     */
    static LevelContent parse(JsonNode root, int stepCount) {
        if (!root.isObject()) {
            throw new InvalidResponseException("객체가 아님");
        }
        String summary = text(root, "summary");
        if (summary.isBlank()) {
            throw new InvalidResponseException("summary가 비었음");
        }
        JsonNode items = root.get("steps");
        if (items == null || !items.isArray() || items.size() != stepCount) {
            throw new InvalidResponseException("steps 수가 원래 흐름과 다름");
        }
        List<StepText> steps = new ArrayList<>();
        for (int i = 0; i < stepCount; i++) {
            JsonNode item = items.get(i);
            JsonNode no = item.get("no");
            if (!item.isObject() || no == null || !no.isIntegralNumber() || no.asInt() != i + 1) {
                throw new InvalidResponseException("steps[].no가 원래 번호와 다름");
            }
            String title = text(item, "title");
            String description = text(item, "description");
            if (title.isBlank() || description.isBlank()) {
                throw new InvalidResponseException("steps[]의 글이 비었음");
            }
            steps.add(new StepText(cut(title, MAX_TITLE), cut(description, MAX_DESCRIPTION)));
        }
        return LevelContent.flow(cut(summary, MAX_SUMMARY), steps);
    }
}
