package com.vibenote.interview;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * PENDING 답 하나의 피드백을 만든다: 입력 구성 → 프롬프트 → LLM 1회(형식 오류 시 1회 재시도) → 검증 → 복습 추가·저장 (I-1b AC1·AC4·AC5).
 * 실패하면 FAILED로 둔다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석). 짧은 작업 실행기({@code quickExecutor},
 * WP-2 AC27) 스레드에서 돈다.
 */
@Component
public class InterviewFeedbackGenerator {

    private static final Logger log = LoggerFactory.getLogger(InterviewFeedbackGenerator.class);

    private final InterviewFeedbackSaveService saveService;
    private final InterviewMapper mapper;
    private final AnalysisService analysisService;
    private final AnalysisConceptService conceptService;
    private final LlmClient llm;
    private final PromptTemplates templates;
    private final InterviewFeedbackProperties properties;
    private final InterviewMatchService matchService;
    private final CoverLetterSentenceSource coverLetterSentences;

    public InterviewFeedbackGenerator(
            InterviewFeedbackSaveService saveService,
            InterviewMapper mapper,
            AnalysisService analysisService,
            AnalysisConceptService conceptService,
            LlmClient llm,
            PromptTemplates templates,
            InterviewFeedbackProperties properties,
            InterviewMatchService matchService,
            CoverLetterSentenceSource coverLetterSentences) {
        this.saveService = saveService;
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.conceptService = conceptService;
        this.llm = llm;
        this.templates = templates;
        this.properties = properties;
        this.matchService = matchService;
        this.coverLetterSentences = coverLetterSentences;
    }

    public void generate(long answerId) {
        Integer attempt = null;
        try {
            Optional<InterviewAnswer> pending = saveService.findPending(answerId);
            if (pending.isEmpty()) {
                return;
            }
            attempt = pending.get().getAttempt();
            InterviewAnswer answer = pending.get();
            Optional<InterviewQuestionRow> question = mapper.findQuestion(answer.getQuestionId());
            Optional<AnalysisInterview> interview =
                    question.flatMap(q -> mapper.findById(q.getInterviewId()));
            if (question.isEmpty() || interview.isEmpty()) {
                // 분석 삭제로 질문이 지워졌으면 답도 CASCADE로 지워졌다 (다시 만들기는 #460부터 지우지 않고 보관한다)
                return;
            }
            long analysisId = interview.get().getAnalysisId();
            AnalysisDetail analysis = analysisService.findDetailForPipeline(analysisId);
            addFollowUpEvidence(answer, question.get());
            Optional<InterviewFeedbackParser.Parsed> parsed =
                    call(answer, question.get(), analysis);
            if (parsed.isPresent()) {
                // FR-1e AC53: 피드백이 끝나면 답변을 코드와 대조한다. 실패해도 피드백은 DONE으로 남긴다
                String asked =
                        Objects.requireNonNullElse(
                                answer.getFollowUpQuestion(), question.get().getQuestion());
                InterviewMatch match =
                        FeedbackAgreement.apply(
                                matchService
                                        .match(
                                                answer,
                                                asked,
                                                analysisId,
                                                analysis.getLevel(),
                                                coverLetterSentence(question.get()))
                                        .orElse(null),
                                answer.getAnswer(),
                                parsed.get().conceptErrors());
                saveService.complete(answerId, analysisId, parsed.get(), attempt, match);
            } else {
                log.warn("면접 답 {}: 형식 오류가 두 번 나 FAILED", answerId);
                markFailed(answerId, ErrorCode.LLM_502, attempt);
            }
        } catch (BusinessException e) {
            log.warn("면접 답 {}: LLM 실패로 FAILED ({})", answerId, e.getErrorCode());
            markFailed(answerId, e.getErrorCode(), attempt);
        } catch (RuntimeException e) {
            log.error("면접 답 {}: 예기치 못한 오류로 FAILED", answerId, e);
            markFailed(answerId, ErrorCode.ANALYSIS_500, attempt);
        } catch (Error e) {
            // PENDING으로 남으면 재시작 전까지 같은 질문에 답을 보낼 수 없어 FAILED로 바꾸고 스레드에는 그대로 알린다
            // (InterviewGenerator와 같음)
            log.error("면접 답 {}: 치명적 오류로 FAILED", answerId, e);
            markFailed(answerId, ErrorCode.ANALYSIS_500, attempt);
            throw e;
        }
    }

    /** FR-1f AC68: 자소서 질문이면 그 질문이 나온 자소서 문장. 읽지 못해도 대조는 한다 (문장 없이). */
    private String coverLetterSentence(InterviewQuestionRow question) {
        if (question.getCoverLetterId() == null || question.getCoverLetterSentenceNo() == null) {
            return null;
        }
        try {
            return coverLetterSentences
                    .sentence(question.getCoverLetterId(), question.getCoverLetterSentenceNo())
                    .orElse(null);
        } catch (RuntimeException e) {
            log.warn("면접 질문 {}: 자소서 문장을 읽지 못해 문장 없이 대조한다", question.getId());
            return null;
        }
    }

    /**
     * FR-1e AC57: 대조가 만든 꼬리 질문(원래 답 피드백의 {@code followUpEvidence})에 답했으면 그 줄을 근거 맨 앞에 더한다. 원래 질문
     * 근거만 넣으면 꼬리 질문이 가리킨 코드를 보지 않고 채점한다 (Codex 리뷰). 질문 행은 이 생성에서만 쓰는 사본이다.
     */
    private void addFollowUpEvidence(InterviewAnswer answer, InterviewQuestionRow question) {
        if (answer.getFollowUpOf() == null) {
            return;
        }
        InterviewEvidence extra =
                mapper.findAnswer(answer.getFollowUpOf())
                        .map(InterviewAnswer::getFeedback)
                        .map(StoredFeedback::followUpEvidence)
                        .orElse(null);
        if (extra == null) {
            return;
        }
        List<InterviewEvidence> merged = new ArrayList<>();
        merged.add(extra);
        if (question.getEvidence() != null) {
            for (InterviewEvidence e : question.getEvidence()) {
                if (!e.equals(extra)) {
                    merged.add(e);
                }
            }
        }
        question.setEvidence(merged.toArray(InterviewEvidence[]::new));
    }

    /** PENDING일 때만 바꾸므로 답을 읽기 전에 실패해도 부를 수 있다. 기록 실패는 재시작 복구(AC11)가 정리한다. */
    private void markFailed(long answerId, ErrorCode code, Integer attempt) {
        try {
            saveService.markFailed(answerId, code, attempt);
        } catch (RuntimeException e) {
            log.error("면접 답 {}: FAILED 기록 실패 ({})", answerId, code, e);
        }
    }

    /**
     * 선별 파일 + 질문 근거 중 선별 밖 파일. 흐름 면접 질문(UX-8a AC17)은 흐름 단계의 선별 밖 파일을 근거로 들 수 있어, 선별 파일만 읽으면 근거 코드가
     * 프롬프트에서 빠진다 (Codex 리뷰).
     */
    private List<AnalysisFile> evidenceFiles(InterviewQuestionRow question, long analysisId) {
        List<AnalysisFile> files = new ArrayList<>(analysisService.findFiles(analysisId));
        if (question.getEvidence() == null) {
            return files;
        }
        Set<Long> have = new HashSet<>();
        files.forEach(f -> have.add(f.getId()));
        Set<Long> outside = new HashSet<>();
        for (InterviewEvidence e : question.getEvidence()) {
            if (!have.contains(e.fileId())) {
                outside.add(e.fileId());
            }
        }
        files.addAll(analysisService.findFilesByIds(analysisId, outside));
        return files;
    }

    private Optional<InterviewFeedbackParser.Parsed> call(
            InterviewAnswer answer, InterviewQuestionRow question, AnalysisDetail analysis) {
        long analysisId = analysis.getId();
        InterviewFeedbackPrompts.Input input =
                InterviewFeedbackPrompts.input(
                        question,
                        evidenceFiles(question, analysisId),
                        conceptService.findForQuiz(analysisId),
                        answer.getAnswer(),
                        answer.getFollowUpQuestion(),
                        answer.getFollowUpKeyPoints() == null
                                ? null
                                : List.of(answer.getFollowUpKeyPoints()),
                        properties);
        String prompt =
                templates.render(
                        LlmStage.INTERVIEW_FEEDBACK,
                        analysis.getLevel(),
                        Map.of(
                                "stack",
                                ExplainPrompts.stack(analysis.getStackSummary()),
                                "projectName",
                                ExplainPrompts.escapeDelimiters(
                                        Objects.requireNonNullElse(analysis.getProjectName(), "")),
                                "question",
                                input.question(),
                                "keyPoints",
                                input.keyPoints(),
                                "concepts",
                                input.concepts(),
                                "evidence",
                                input.evidence(),
                                "answer",
                                input.answer()));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.INTERVIEW_FEEDBACK,
                        analysis.getLevel(),
                        prompt,
                        analysis.getUserId(),
                        analysis.getId());
        return LlmJsonCall.call(llm, request, root -> InterviewFeedbackParser.parse(root, input));
    }
}
