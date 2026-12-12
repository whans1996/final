package com.vibenote.interview;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import com.vibenote.team.TeamOwnershipReader;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * PENDING 소개 자료 하나를 만든다: 입력 구성 → 프롬프트 → LLM 1회(형식 오류·유효 항목 부족 시 1회 재시도) → 검증·저장 (I-2 AC1·AC4). 실패하면
 * FAILED로 둔다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석). 요청 시 생성 실행기({@code flowExecutor})
 * 스레드에서 돈다.
 */
@Component
public class PitchGenerator {

    private static final Logger log = LoggerFactory.getLogger(PitchGenerator.class);

    private final PitchSaveService saveService;
    private final AnalysisService analysisService;
    private final AnalysisConceptService conceptService;
    private final LlmClient llm;
    private final PromptTemplates templates;
    private final InterviewProperties interviewProperties;
    private final PitchProperties properties;
    private final TeamOwnershipReader ownershipReader;

    public PitchGenerator(
            PitchSaveService saveService,
            AnalysisService analysisService,
            AnalysisConceptService conceptService,
            LlmClient llm,
            PromptTemplates templates,
            InterviewProperties interviewProperties,
            PitchProperties properties,
            TeamOwnershipReader ownershipReader) {
        this.saveService = saveService;
        this.analysisService = analysisService;
        this.conceptService = conceptService;
        this.llm = llm;
        this.templates = templates;
        this.interviewProperties = interviewProperties;
        this.properties = properties;
        this.ownershipReader = ownershipReader;
    }

    public void generate(long pitchId) {
        Integer attempt = null;
        try {
            Optional<AnalysisPitch> pending = saveService.findPending(pitchId);
            if (pending.isEmpty()) {
                return;
            }
            attempt = pending.get().getAttempt();
            Optional<PitchContent> result = call(pending.get());
            if (result.isPresent()) {
                saveService.complete(pitchId, result.get(), attempt);
            } else {
                log.warn("소개 자료 {}: 형식 오류가 두 번 나 FAILED", pitchId);
                markFailed(pitchId, ErrorCode.LLM_502, attempt);
            }
        } catch (BusinessException e) {
            log.warn("소개 자료 {}: LLM 실패로 FAILED ({})", pitchId, e.getErrorCode());
            markFailed(pitchId, e.getErrorCode(), attempt);
        } catch (RuntimeException e) {
            log.error("소개 자료 {}: 예기치 못한 오류로 FAILED", pitchId, e);
            markFailed(pitchId, ErrorCode.ANALYSIS_500, attempt);
        } catch (Error e) {
            // PENDING으로 남으면 재시작 전까지 다시 요청이 409라 FAILED로 바꾸고 스레드에는 그대로 알린다 (InterviewGenerator와 같음)
            log.error("소개 자료 {}: 치명적 오류로 FAILED", pitchId, e);
            markFailed(pitchId, ErrorCode.ANALYSIS_500, attempt);
            throw e;
        }
    }

    /** PENDING일 때만 바꾸므로 자료를 읽기 전에 실패해도 부를 수 있다. 기록 실패는 재시작 복구(AC10)가 정리한다. */
    private void markFailed(long pitchId, ErrorCode code, Integer attempt) {
        try {
            saveService.markFailed(pitchId, code, attempt);
        } catch (RuntimeException e) {
            log.error("소개 자료 {}: FAILED 기록 실패 ({})", pitchId, code, e);
        }
    }

    private Optional<PitchContent> call(AnalysisPitch pitch) {
        AnalysisDetail analysis = analysisService.findDetailForPipeline(pitch.getAnalysisId());
        PitchPrompts.Input input =
                PitchPrompts.input(
                        analysis.getOverview(),
                        analysisService.findFiles(analysis.getId()),
                        conceptService.findForQuiz(analysis.getId()),
                        interviewProperties,
                        ownershipReader.findOwnedPaths(analysis.getId()));
        String prompt =
                templates.render(
                        LlmStage.PITCH,
                        analysis.getLevel(),
                        Map.of(
                                "projectName",
                                ExplainPrompts.escapeDelimiters(
                                        Objects.requireNonNullElse(analysis.getProjectName(), "")),
                                "overview",
                                input.overview(),
                                "fileList",
                                input.fileList(),
                                "concepts",
                                input.concepts(),
                                "code",
                                input.code(),
                                "ownershipSection",
                                PitchPrompts.ownershipSection(input)));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.PITCH,
                        analysis.getLevel(),
                        prompt,
                        analysis.getUserId(),
                        analysis.getId());
        return LlmJsonCall.call(
                llm, request, root -> PitchResponseParser.parse(root, input.base(), properties));
    }
}
