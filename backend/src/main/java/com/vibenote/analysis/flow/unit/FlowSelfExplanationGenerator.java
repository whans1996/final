package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.full.ConfigValueStripper;
import com.vibenote.analysis.full.RouteStep;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.selfexplain.SelfExplanationSaveService;
import com.vibenote.concept.selfexplain.SelfExplanationStatus;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * PENDING 흐름 단위 설명 하나를 처리한다: 흐름 단계 코드(줄 번호)·경로 문장·내 글로 프롬프트 → LLM {@code flow_self_explain} 1회(형식
 * 오류면 1회 더) → 검증·통과 계산·저장 (UX-8a AC15). 실패하면 FAILED로 두고 하루 한도에 세지 않는다. 로그에 내 글을 남기지 않는다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다. 짧은 작업 실행기 스레드에서 돈다.
 */
@Component
public class FlowSelfExplanationGenerator {

    private static final Logger log = LoggerFactory.getLogger(FlowSelfExplanationGenerator.class);

    private final FlowSelfExplanationMapper mapper;
    private final FlowUnitMapper units;
    private final SelfExplanationSaveService saveService;
    private final LlmClient llm;
    private final PromptTemplates templates;
    private final Clock clock;

    public FlowSelfExplanationGenerator(
            FlowSelfExplanationMapper mapper,
            FlowUnitMapper units,
            SelfExplanationSaveService saveService,
            LlmClient llm,
            PromptTemplates templates,
            Clock clock) {
        this.mapper = mapper;
        this.units = units;
        this.saveService = saveService;
        this.llm = llm;
        this.templates = templates;
        this.clock = clock;
    }

    public void generate(long id) {
        try {
            Optional<FlowSelfExplanation> pending =
                    mapper.findById(id)
                            .filter(e -> e.getStatus() == SelfExplanationStatus.PENDING)
                            .filter(e -> e.getText() != null && e.getFlowUnitId() != null);
            if (pending.isEmpty()) {
                return;
            }
            FlowSelfExplanation e = pending.get();
            Optional<FlowUnitRow> unit = units.findUnit(e.getAnalysisId(), e.getFlowUnitId());
            if (unit.isEmpty()) {
                markFailed(id, ErrorCode.ANALYSIS_500);
                return;
            }
            Optional<FlowSelfExplanationResult> result = call(e, unit.get());
            if (result.isPresent()) {
                mapper.complete(
                        id,
                        result.get(),
                        result.get().passed(),
                        LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
            } else {
                log.warn("흐름 설명 첨삭 {}: 형식 오류가 두 번 나 FAILED", id);
                markFailed(id, ErrorCode.LLM_502);
            }
        } catch (BusinessException e) {
            log.warn("흐름 설명 첨삭 {}: 실패로 FAILED ({})", id, e.getErrorCode());
            markFailed(id, e.getErrorCode());
        } catch (RuntimeException e) {
            log.error("흐름 설명 첨삭 {}: 예기치 못한 오류로 FAILED ({})", id, e.getClass().getName());
            markFailed(id, ErrorCode.ANALYSIS_500);
        } catch (Error e) {
            log.error("흐름 설명 첨삭 {}: 치명적 오류로 FAILED", id);
            markFailed(id, ErrorCode.ANALYSIS_500);
            throw e;
        }
    }

    private void markFailed(long id, ErrorCode code) {
        try {
            saveService.markFailed(id, code);
        } catch (RuntimeException e) {
            log.error("흐름 설명 첨삭 {}: FAILED 기록 실패 ({})", id, code);
        }
    }

    private Optional<FlowSelfExplanationResult> call(FlowSelfExplanation e, FlowUnitRow unit) {
        List<RouteStep> steps = unit.stepList().stream().map(FlowUnitStep::asRouteStep).toList();
        Map<Long, String> contents = new HashMap<>();
        List<Long> ids = steps.stream().map(RouteStep::fileId).distinct().toList();
        if (!ids.isEmpty()) {
            mapper.findContents(e.getAnalysisId(), ids)
                    .forEach(
                            f ->
                                    contents.put(
                                            f.id(),
                                            ConfigValueStripper.strip(f.path(), f.content())));
        }
        return review(
                new Target(
                        e.getAnalysisId(),
                        e.getUserId(),
                        e.getLevel(),
                        projectName(e),
                        unit.title(),
                        unit.method() + " " + unit.path()),
                steps,
                contents,
                e.getText());
    }

    /**
     * 첨삭 대상 흐름.
     *
     * @param endpoint {@code METHOD path}
     */
    public record Target(
            long analysisId,
            Long userId,
            Level level,
            String projectName,
            String title,
            String endpoint) {}

    /**
     * 흐름 단계 코드(줄 번호)와 내 글로 LLM {@code flow_self_explain}을 한 번(형식 오류면 한 번 더) 부르고 검증한다. 형식 오류가 두 번이면
     * empty. 평가 러너(AC22)도 이 메서드를 쓴다.
     *
     * @param contents 단계 파일 id → 원문 (설정 파일은 값을 지운 본문)
     */
    public Optional<FlowSelfExplanationResult> review(
            Target target, List<RouteStep> steps, Map<Long, String> contents, String text) {
        Map<Integer, int[]> ranges = new HashMap<>();
        StringBuilder block = new StringBuilder();
        for (RouteStep s : steps) {
            String content = contents.get(s.fileId());
            ranges.put(s.order(), FlowSelfExplanationParser.range(s, content));
            block.append("<<<STEP order=")
                    .append(s.order())
                    .append(" layer=")
                    .append(s.layer())
                    .append(" file=")
                    .append(ExplainPrompts.escapeDelimiters(s.path()))
                    .append(" symbol=")
                    .append(ExplainPrompts.escapeDelimiters(String.valueOf(s.symbol())))
                    .append(">>>\n");
            if (s.sentence() != null) {
                block.append("경로 문장: ")
                        .append(ExplainPrompts.escapeDelimiters(s.sentence()))
                        .append('\n');
            }
            block.append(
                            ExplainPrompts.escapeDelimiters(
                                    FlowCode.numbered(content, s, FlowCode.STEP_CHARS)))
                    .append("<<<END STEP>>>\n\n");
        }
        String prompt =
                templates.render(
                        LlmStage.FLOW_SELF_EXPLAIN,
                        Map.of(
                                "projectName",
                                ExplainPrompts.escapeDelimiters(target.projectName()),
                                "title",
                                ExplainPrompts.escapeDelimiters(target.title()),
                                "endpoint",
                                ExplainPrompts.escapeDelimiters(target.endpoint()),
                                "level",
                                FlowUnitGenerator.levelText(target.level()),
                                "steps",
                                block.toString(),
                                "explanation",
                                ExplainPrompts.escapeDelimiters(text)));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.FLOW_SELF_EXPLAIN,
                        target.level(),
                        prompt,
                        target.userId(),
                        target.analysisId());
        return LlmJsonCall.call(
                llm, request, root -> FlowSelfExplanationParser.parse(root, text, ranges));
    }

    private String projectName(FlowSelfExplanation e) {
        return units.findProjectName(e.getAnalysisId()).orElse("");
    }
}
