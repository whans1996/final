package com.vibenote.coverletter;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.interview.CoverLetterInterviewQuestion;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 자소서 강조 문장으로 면접 질문 3개를 만든다 (FR-1f AC67): {@code COVER_LETTER_QUESTION} 1회 호출(형식 오류면 1회 재시도) → 검증 →
 * 면접 목록에 저장. 프롬프트에는 문장 글과 라벨·근거 위치만 넣고 코드 원문은 넣지 않는다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석). 요청 시 생성 실행기 스레드에서 돈다.
 */
@Component
public class CoverLetterQuestionGenerator {

    private static final Logger log = LoggerFactory.getLogger(CoverLetterQuestionGenerator.class);

    private final CoverLetterQuestionService service;
    private final AnalysisService analysisService;
    private final LlmClient llm;
    private final PromptTemplates templates;

    public CoverLetterQuestionGenerator(
            CoverLetterQuestionService service,
            AnalysisService analysisService,
            LlmClient llm,
            PromptTemplates templates) {
        this.service = service;
        this.analysisService = analysisService;
        this.llm = llm;
        this.templates = templates;
    }

    public void generate(long checkId, LocalDateTime requestedAt) {
        try {
            Optional<CoverLetterCheck> requested = service.findRequested(checkId, requestedAt);
            if (requested.isEmpty()) {
                return;
            }
            CoverLetterCheck check = requested.get();
            List<CoverLetterQuestionPrompts.Picked> picked = CoverLetterQuestionPrompts.pick(check);
            Optional<List<CoverLetterInterviewQuestion>> questions =
                    picked.isEmpty() ? Optional.empty() : call(check, picked);
            if (questions.isPresent()) {
                service.complete(checkId, check.getAnalysisId(), requestedAt, questions.get());
            } else {
                log.warn("자소서 {}: 면접 질문 형식 오류가 두 번 나 FAILED", checkId);
                markFailed(checkId, requestedAt);
            }
        } catch (RuntimeException e) {
            // 예외 메시지에 자소서 문장이 섞일 수 있어 종류만 남긴다 (WP-9 AC4와 같음)
            log.warn("자소서 {}: 면접 질문 만들기 실패 ({})", checkId, e.getClass().getName());
            markFailed(checkId, requestedAt);
        } catch (Error e) {
            log.error("자소서 {}: 면접 질문 만들기 치명적 오류", checkId);
            markFailed(checkId, requestedAt);
            throw e;
        }
    }

    private Optional<List<CoverLetterInterviewQuestion>> call(
            CoverLetterCheck check, List<CoverLetterQuestionPrompts.Picked> picked) {
        AnalysisDetail analysis = analysisService.findDetailForPipeline(check.getAnalysisId());
        String prompt =
                templates.render(
                        LlmStage.COVER_LETTER_QUESTION,
                        Map.of("sentences", CoverLetterQuestionPrompts.block(picked)));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.COVER_LETTER_QUESTION,
                        analysis.getLevel(),
                        prompt,
                        check.getUserId(),
                        check.getAnalysisId());
        return LlmJsonCall.call(
                llm,
                request,
                root -> CoverLetterQuestionPrompts.parse(root, check.getId(), picked));
    }

    private void markFailed(long checkId, LocalDateTime requestedAt) {
        try {
            service.markFailed(checkId, requestedAt);
        } catch (RuntimeException e) {
            log.error("자소서 {}: 면접 질문 FAILED 기록 실패", checkId);
        }
    }
}
