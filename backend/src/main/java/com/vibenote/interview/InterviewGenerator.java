package com.vibenote.interview;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.version.ChangedPath;
import com.vibenote.analysis.version.VersionCompareService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import com.vibenote.team.TeamOwnershipReader;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * PENDING 면접 하나를 만든다: 입력 구성 → 프롬프트 → LLM 1회(형식 오류·유효 질문 부족 시 1회 재시도) → 검증·저장 (I-1a AC1·AC4). 실패하면
 * FAILED로 둔다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석). 요청 시 생성 실행기({@code flowExecutor})
 * 스레드에서 돈다.
 */
@Component
public class InterviewGenerator {

    private static final Logger log = LoggerFactory.getLogger(InterviewGenerator.class);

    private final InterviewSaveService saveService;
    private final AnalysisService analysisService;
    private final AnalysisConceptService conceptService;
    private final LlmClient llm;
    private final PromptTemplates templates;
    private final InterviewProperties properties;
    private final VersionCompareService versionCompareService;
    private final TeamOwnershipReader ownershipReader;

    /** 검증을 거친 질문과 그 프롬프트에 쓴 담당 폴더 (T-1b AC5). */
    private record Generated(List<GeneratedQuestion> questions, List<String> ownedPaths) {}

    public InterviewGenerator(
            InterviewSaveService saveService,
            AnalysisService analysisService,
            AnalysisConceptService conceptService,
            LlmClient llm,
            PromptTemplates templates,
            InterviewProperties properties,
            VersionCompareService versionCompareService,
            TeamOwnershipReader ownershipReader) {
        this.saveService = saveService;
        this.analysisService = analysisService;
        this.conceptService = conceptService;
        this.llm = llm;
        this.templates = templates;
        this.properties = properties;
        this.versionCompareService = versionCompareService;
        this.ownershipReader = ownershipReader;
    }

    public void generate(long interviewId) {
        Integer attempt = null;
        try {
            Optional<AnalysisInterview> pending = saveService.findPending(interviewId);
            if (pending.isEmpty()) {
                return;
            }
            attempt = pending.get().getAttempt();
            Optional<Generated> result = call(pending.get());
            if (result.isPresent()) {
                saveService.complete(
                        interviewId, result.get().questions(), result.get().ownedPaths(), attempt);
            } else {
                log.warn("면접 {}: 형식 오류가 두 번 나 FAILED", interviewId);
                markFailed(interviewId, ErrorCode.LLM_502, attempt);
            }
        } catch (BusinessException e) {
            log.warn("면접 {}: LLM 실패로 FAILED ({})", interviewId, e.getErrorCode());
            markFailed(interviewId, e.getErrorCode(), attempt);
        } catch (RuntimeException e) {
            log.error("면접 {}: 예기치 못한 오류로 FAILED", interviewId, e);
            markFailed(interviewId, ErrorCode.ANALYSIS_500, attempt);
        } catch (Error e) {
            // PENDING으로 남으면 재시작 전까지 다시 요청이 409라 FAILED로 바꾸고 스레드에는 그대로 알린다 (QuizRegenerationRunner와
            // 같음)
            log.error("면접 {}: 치명적 오류로 FAILED", interviewId, e);
            markFailed(interviewId, ErrorCode.ANALYSIS_500, attempt);
            throw e;
        }
    }

    /** PENDING일 때만 바꾸므로 면접을 읽기 전에 실패해도 부를 수 있다. 기록 실패는 재시작 복구(AC10)가 정리한다. */
    private void markFailed(long interviewId, ErrorCode code, Integer attempt) {
        try {
            saveService.markFailed(interviewId, code, attempt);
        } catch (RuntimeException e) {
            log.error("면접 {}: FAILED 기록 실패 ({})", interviewId, code, e);
        }
    }

    private Optional<Generated> call(AnalysisInterview interview) {
        AnalysisDetail analysis = analysisService.findDetailForPipeline(interview.getAnalysisId());
        // P-1b AC10: 바뀐 파일을 근거로 묻게 하므로 그 코드를 예산에 먼저 넣는다
        List<ChangedPath> changed = versionCompareService.changedSelectedFiles(analysis.getId());
        InterviewPrompts.Input input =
                InterviewPrompts.input(
                        analysis.getOverview(),
                        analysisService.findFiles(analysis.getId()),
                        conceptService.findForQuiz(analysis.getId()),
                        properties,
                        changed.stream().map(ChangedPath::path).collect(Collectors.toSet()),
                        // T-1b AC5: 담당 폴더는 요청 때가 아니라 지금(생성 시점) 읽는다
                        ownershipReader.findOwnedPaths(analysis.getId()));
        String prompt = prompt(templates, analysis, input, changed);
        LlmRequest request =
                new LlmRequest(
                        LlmStage.INTERVIEW,
                        analysis.getLevel(),
                        prompt,
                        analysis.getUserId(),
                        analysis.getId());
        return LlmJsonCall.call(
                        llm,
                        request,
                        root -> InterviewResponseParser.parse(root, input, properties))
                .map(questions -> new Generated(questions, input.ownedPaths()));
    }

    /** 질문 프롬프트. 평가 러너가 앱과 같은 글로 부르게 따로 둔다 (UX-17 AC43). */
    public static String prompt(
            PromptTemplates templates,
            Analysis analysis,
            InterviewPrompts.Input input,
            List<ChangedPath> changed) {
        return templates.render(
                LlmStage.INTERVIEW,
                analysis.getLevel(),
                Map.of(
                        "stack",
                        ExplainPrompts.stack(analysis.getStackSummary()),
                        "projectName",
                        ExplainPrompts.escapeDelimiters(
                                Objects.requireNonNullElse(analysis.getProjectName(), "")),
                        "overview",
                        input.overview(),
                        "fileList",
                        input.fileList(),
                        "concepts",
                        input.concepts(),
                        "files",
                        input.files().isEmpty() ? InterviewPrompts.NONE : input.files(),
                        "changedFiles",
                        InterviewPrompts.changedFiles(changed),
                        "ownershipSection",
                        InterviewPrompts.ownershipSection(input)));
    }
}
