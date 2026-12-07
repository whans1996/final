package com.vibenote.coverletter;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.interview.InterviewPrompts;
import com.vibenote.interview.InterviewProperties;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import com.vibenote.team.TeamOwnershipReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * PENDING 자소서 검증 하나를 처리한다: 입력 구성(면접 질문 입력 재사용) → 프롬프트 → LLM 1회(형식 오류면 1회 더) → 검증·저장 (WP-9 6절). 실패하면
 * FAILED로 둔다. 로그에는 검증 id와 오류 코드만 남기고 자소서 문장을 남기지 않는다 (AC4).
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석). 요청 시 생성 실행기 스레드에서 돈다.
 */
@Component
public class CoverLetterGenerator {

    private static final Logger log = LoggerFactory.getLogger(CoverLetterGenerator.class);

    private final CoverLetterSaveService saveService;
    private final AnalysisService analysisService;
    private final AnalysisConceptService conceptService;
    private final LlmClient llm;
    private final PromptTemplates templates;
    private final InterviewProperties properties;
    private final TeamOwnershipReader ownershipReader;

    public CoverLetterGenerator(
            CoverLetterSaveService saveService,
            AnalysisService analysisService,
            AnalysisConceptService conceptService,
            LlmClient llm,
            PromptTemplates templates,
            InterviewProperties properties,
            TeamOwnershipReader ownershipReader) {
        this.saveService = saveService;
        this.analysisService = analysisService;
        this.conceptService = conceptService;
        this.llm = llm;
        this.templates = templates;
        this.properties = properties;
        this.ownershipReader = ownershipReader;
    }

    private record Generated(CoverLetterResult result, List<String> ownedPaths) {}

    public void generate(long checkId) {
        try {
            Optional<CoverLetterCheck> pending = saveService.findPending(checkId);
            if (pending.isEmpty()) {
                return;
            }
            Optional<Generated> result = call(pending.get());
            if (result.isPresent()) {
                saveService.complete(checkId, result.get().result(), result.get().ownedPaths());
            } else {
                log.warn("자소서 검증 {}: 형식 오류가 두 번 나 FAILED", checkId);
                markFailed(checkId, ErrorCode.LLM_502);
            }
        } catch (BusinessException e) {
            log.warn("자소서 검증 {}: LLM 실패로 FAILED ({})", checkId, e.getErrorCode());
            markFailed(checkId, e.getErrorCode());
        } catch (RuntimeException e) {
            // 예외 메시지에 원문이 섞일 수 있어 종류만 남긴다 (AC4)
            log.error("자소서 검증 {}: 예기치 못한 오류로 FAILED ({})", checkId, e.getClass().getName());
            markFailed(checkId, ErrorCode.ANALYSIS_500);
        } catch (Error e) {
            log.error("자소서 검증 {}: 치명적 오류로 FAILED", checkId);
            markFailed(checkId, ErrorCode.ANALYSIS_500);
            throw e;
        }
    }

    private void markFailed(long checkId, ErrorCode code) {
        try {
            saveService.markFailed(checkId, code);
        } catch (RuntimeException e) {
            log.error("자소서 검증 {}: FAILED 기록 실패 ({})", checkId, code);
        }
    }

    private Optional<Generated> call(CoverLetterCheck check) {
        AnalysisDetail analysis = analysisService.findDetailForPipeline(check.getAnalysisId());
        InterviewPrompts.Input input =
                InterviewPrompts.input(
                        analysis.getOverview(),
                        analysisService.findFiles(analysis.getId()),
                        conceptService.findForQuiz(analysis.getId()),
                        properties,
                        Set.of(),
                        ownershipReader.findOwnedPaths(analysis.getId()));
        boolean material = check.getMode() == CoverLetterMode.MATERIAL;
        LlmStage stage = material ? LlmStage.COVER_LETTER_MATERIAL : LlmStage.COVER_LETTER;
        Map<String, String> values = new HashMap<>();
        values.put(
                "projectName",
                ExplainPrompts.escapeDelimiters(
                        Objects.requireNonNullElse(analysis.getProjectName(), "")));
        values.put("overview", input.overview());
        values.put("fileList", input.fileList());
        values.put("concepts", input.concepts());
        values.put("files", input.files().isEmpty() ? CoverLetterPrompts.NONE : input.files());
        values.put("ownershipSection", CoverLetterPrompts.ownershipSection(input));
        List<String> sentences = List.of();
        if (!material) {
            sentences = CoverLetterSentences.split(check.getOriginalText());
            values.put("coverLetter", CoverLetterPrompts.coverLetter(sentences));
        }
        String prompt = templates.render(stage, analysis.getLevel(), values);
        LlmRequest request =
                new LlmRequest(
                        stage, analysis.getLevel(), prompt, analysis.getUserId(), analysis.getId());
        List<String> split = sentences;
        return LlmJsonCall.call(
                        llm,
                        request,
                        root ->
                                material
                                        ? CoverLetterResponseParser.parseMaterial(root, input)
                                        : CoverLetterResponseParser.parseCheck(root, input, split))
                .map(r -> new Generated(r, input.ownedPaths()));
    }
}
