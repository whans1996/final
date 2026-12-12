package com.vibenote.analysis.flow;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.ExplainProperties;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmMarkers;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * PENDING 흐름 하나를 만든다: 입력 파일 추적 → 프롬프트 → LLM 1회(형식 오류 시 1회 재시도) → 검증·저장 (F-07 AC1·AC5). 실패하면 그 흐름만
 * FAILED로 둔다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석). 흐름 실행기({@code flowExecutor}) 스레드에서
 * 돈다.
 */
@Component
public class FlowGenerator {

    private static final Logger log = LoggerFactory.getLogger(FlowGenerator.class);

    /**
     * 실패 경로 흐름의 프롬프트 줄 (WP-5 AC23, 템플릿 {@code {{scenarioInstruction}}}). 정상 경로는 빈 문자열. Mock LLM은 이
     * 줄로 실패 경로 fixture를 고른다.
     */
    public static final String FAILURE_INSTRUCTION = LlmMarkers.FLOW_FAILURE;

    private final FlowService flowService;
    private final AnalysisService analysisService;
    private final LlmClient llm;
    private final PromptTemplates templates;
    private final FlowProperties properties;
    private final ExplainProperties explainProperties;

    public FlowGenerator(
            FlowService flowService,
            AnalysisService analysisService,
            LlmClient llm,
            PromptTemplates templates,
            FlowProperties properties,
            ExplainProperties explainProperties) {
        this.flowService = flowService;
        this.analysisService = analysisService;
        this.llm = llm;
        this.templates = templates;
        this.properties = properties;
        this.explainProperties = explainProperties;
    }

    public void generate(long flowId) {
        Integer attempt = null;
        try {
            Optional<AnalysisFlow> pending = flowService.findPending(flowId);
            if (pending.isEmpty()) {
                return;
            }
            attempt = pending.get().getAttempt();
            Optional<FlowResult> result = call(pending.get());
            if (result.isPresent()) {
                flowService.complete(flowId, result.get(), attempt);
            } else {
                log.warn("흐름 {}: 형식 오류가 두 번 나 FAILED", flowId);
                markFailed(flowId, ErrorCode.LLM_502, attempt);
            }
        } catch (BusinessException e) {
            log.warn("흐름 {}: LLM 실패로 FAILED ({})", flowId, e.getErrorCode());
            markFailed(flowId, e.getErrorCode(), attempt);
        } catch (RuntimeException e) {
            log.error("흐름 {}: 예기치 못한 오류로 FAILED", flowId, e);
            markFailed(flowId, ErrorCode.ANALYSIS_500, attempt);
        }
    }

    /** PENDING일 때만 바꾸므로 흐름을 읽기 전에 실패해도 부를 수 있다. 기록 실패는 재시작 복구(AC11)가 정리한다. */
    private void markFailed(long flowId, ErrorCode code, Integer attempt) {
        try {
            flowService.markFailed(flowId, code, attempt);
        } catch (RuntimeException e) {
            log.error("흐름 {}: FAILED 기록 실패 ({})", flowId, code, e);
        }
    }

    private Optional<FlowResult> call(AnalysisFlow flow) {
        AnalysisDetail analysis =
                flowService
                        .findAnalysis(flow.getAnalysisId())
                        .orElseThrow(() -> new IllegalStateException("분석 없음"));
        if (analysis.getOverview() == null) {
            throw new IllegalStateException("개요 없음: 분석 " + analysis.getId());
        }
        ApiEndpoint api =
                analysis.getOverview().apis().stream()
                        .filter(a -> FlowService.key(a).equals(flow.getEndpoint()))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("개요에 없는 API"));
        return create(
                new FlowSource(
                        analysis.getProjectName(),
                        analysis.getStackSummary(),
                        analysis.getLevel(),
                        analysis.getOverview().summary(),
                        analysis.getOverview().metaphor(),
                        analysis.getUserId(),
                        analysis.getId()),
                api,
                flow.getScenario(),
                analysisService.findApiAndFlowFiles(analysis.getId()));
    }

    /**
     * 흐름 하나를 DB 없이 만든다: 입력 파일 추적 → 프롬프트 → LLM 1회(형식 오류 시 1회 재시도) → 검증. 평가 러너도 앱과 같은 경로로 부른다 (E-1
     * AC1).
     *
     * @param files 선별 파일 + 선별 밖 controller·service·mapper 파일 (F-26b AC9, {@code
     *     AnalysisService#findApiAndFlowFiles}). 응답 단계의 fileId는 선별 파일에만 붙인다 (선별 밖 파일 상세는 열 수 없다)
     * @return 형식 오류가 두 번 나면 empty
     */
    public Optional<FlowResult> create(
            FlowSource source, ApiEndpoint api, List<AnalysisFile> files) {
        return create(source, api, FlowScenario.NORMAL, files);
    }

    /** 시나리오를 고른 흐름 (WP-5 AC23). FAILURE면 프롬프트에 {@link #FAILURE_INSTRUCTION}을 넣고 단계 0개를 받는다. */
    public Optional<FlowResult> create(
            FlowSource source, ApiEndpoint api, FlowScenario scenario, List<AnalysisFile> files) {
        boolean failure = scenario == FlowScenario.FAILURE;
        List<AnalysisFile> input =
                FlowContextBuilder.inputFiles(files, api.fileId(), properties.maxFiles(), failure);
        if (input.isEmpty()) {
            throw new IllegalStateException("controller 파일 없음: " + api.fileId());
        }
        String prompt =
                templates.render(
                        LlmStage.FLOW,
                        source.level(),
                        Map.of(
                                "stack",
                                ExplainPrompts.stack(source.stackSummary()),
                                "projectName",
                                ExplainPrompts.escapeDelimiters(source.projectName()),
                                "endpoint",
                                ExplainPrompts.escapeDelimiters(FlowService.key(api)),
                                "overviewSummary",
                                ExplainPrompts.escapeDelimiters(
                                        Objects.requireNonNullElse(source.overviewSummary(), "")),
                                "projectMetaphor",
                                ExplainPrompts.metaphor(source.metaphor()),
                                "scenarioInstruction",
                                failure ? FAILURE_INSTRUCTION : "",
                                "files",
                                FlowContextBuilder.render(
                                        input,
                                        explainProperties.maxFileChars(),
                                        properties.maxChars())));
        List<AnalysisFile> selected = files.stream().filter(AnalysisFile::isSelected).toList();
        LlmRequest request =
                new LlmRequest(
                        LlmStage.FLOW,
                        source.level(),
                        prompt,
                        source.userId(),
                        source.analysisId());
        return LlmJsonCall.call(
                llm,
                request,
                root -> FlowResponseParser.parse(root, selected, properties.maxSteps(), failure));
    }

    /**
     * 흐름 프롬프트에 들어가는 분석 정보. 평가 러너는 {@code userId}·{@code analysisId}를 null로 둔다. {@code
     * stackSummary}는 감지한 스택(WP-4 AC25, 없으면 null). {@code metaphor}는 입문 개요의 비유(WP-6 AC16, 없으면 null)로
     * 입문 템플릿만 쓴다.
     */
    public record FlowSource(
            String projectName,
            String stackSummary,
            Level level,
            String overviewSummary,
            AnalysisOverview.Metaphor metaphor,
            Long userId,
            Long analysisId) {}
}
