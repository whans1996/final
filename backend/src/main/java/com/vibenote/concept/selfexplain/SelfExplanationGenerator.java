package com.vibenote.concept.selfexplain;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.domain.Concept;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * PENDING 설명 하나를 처리한다: 카드(내 수준 요약·본문)와 내 글로 프롬프트 → LLM 1회(형식 오류면 1회 더) → 검증·저장 (WP-7 AC32, 6절).
 * 실패하면 FAILED로 두고 하루 한도에 세지 않는다 (AC33). 로그에는 설명 id와 오류 코드만 남기고 내 글을 남기지 않는다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석). 짧은 작업 실행기 스레드에서 돈다.
 */
@Component
public class SelfExplanationGenerator {

    private static final Logger log = LoggerFactory.getLogger(SelfExplanationGenerator.class);

    private final SelfExplanationSaveService saveService;
    private final ConceptQueryService conceptQueryService;
    private final LlmClient llm;
    private final PromptTemplates templates;

    public SelfExplanationGenerator(
            SelfExplanationSaveService saveService,
            ConceptQueryService conceptQueryService,
            LlmClient llm,
            PromptTemplates templates) {
        this.saveService = saveService;
        this.conceptQueryService = conceptQueryService;
        this.llm = llm;
        this.templates = templates;
    }

    public void generate(long id) {
        try {
            Optional<SelfExplanation> pending = saveService.findPending(id);
            if (pending.isEmpty()) {
                return;
            }
            Optional<SelfExplanationResult> result = call(pending.get());
            if (result.isPresent()) {
                saveService.complete(id, result.get());
            } else {
                log.warn("설명 피드백 {}: 형식 오류가 두 번 나 FAILED", id);
                markFailed(id, ErrorCode.LLM_502);
            }
        } catch (BusinessException e) {
            log.warn("설명 피드백 {}: 실패로 FAILED ({})", id, e.getErrorCode());
            markFailed(id, e.getErrorCode());
        } catch (RuntimeException e) {
            // 예외 메시지에 내 글이 섞일 수 있어 종류만 남긴다
            log.error("설명 피드백 {}: 예기치 못한 오류로 FAILED ({})", id, e.getClass().getName());
            markFailed(id, ErrorCode.ANALYSIS_500);
        } catch (Error e) {
            log.error("설명 피드백 {}: 치명적 오류로 FAILED", id);
            markFailed(id, ErrorCode.ANALYSIS_500);
            throw e;
        }
    }

    private void markFailed(long id, ErrorCode code) {
        try {
            saveService.markFailed(id, code);
        } catch (RuntimeException e) {
            log.error("설명 피드백 {}: FAILED 기록 실패 ({})", id, code);
        }
    }

    private Optional<SelfExplanationResult> call(SelfExplanation explanation) {
        Concept concept = conceptQueryService.getPublished(explanation.getConceptId());
        String summary =
                Objects.requireNonNullElse(
                        concept.summaryFor(explanation.getLevel()), concept.getSummary());
        String body =
                Objects.requireNonNullElse(
                        concept.bodyFor(explanation.getLevel()),
                        Objects.requireNonNullElse(concept.getBody(), ""));
        String prompt =
                templates.render(
                        LlmStage.SELF_EXPLAIN,
                        explanation.getLevel(),
                        Map.of(
                                "conceptName", ExplainPrompts.escapeDelimiters(concept.getName()),
                                "conceptSummary", ExplainPrompts.escapeDelimiters(summary),
                                "conceptBody", ExplainPrompts.escapeDelimiters(body),
                                "explanation",
                                        ExplainPrompts.escapeDelimiters(explanation.getText())));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.SELF_EXPLAIN,
                        explanation.getLevel(),
                        prompt,
                        explanation.getUserId(),
                        null);
        return LlmJsonCall.call(llm, request, SelfExplanationParser::parse);
    }
}
