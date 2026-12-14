package com.vibenote.analysis.concept;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.concept.ConceptDraftService;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 개념 추출 단계만 다시 돌린다 (WP-5 AC35). LLM은 트랜잭션 밖에서 부르고, 저장은 {@link ConceptLinkService#saveRerun}이 한
 * 트랜잭션으로 한다. 손으로 단 연결·숨긴 연결은 그대로 두고 AI 연결만 더한다.
 */
@Component
public class ConceptRerunJob {

    private static final Logger log = LoggerFactory.getLogger(ConceptRerunJob.class);

    private final AnalysisService analysisService;
    private final ConceptDraftService conceptDraftService;
    private final ConceptExtractor conceptExtractor;
    private final ConceptLinkService conceptLinkService;
    private final ConceptRerunService rerunService;

    ConceptRerunJob(
            AnalysisService analysisService,
            ConceptDraftService conceptDraftService,
            ConceptExtractor conceptExtractor,
            ConceptLinkService conceptLinkService,
            ConceptRerunService rerunService) {
        this.analysisService = analysisService;
        this.conceptDraftService = conceptDraftService;
        this.conceptExtractor = conceptExtractor;
        this.conceptLinkService = conceptLinkService;
        this.rerunService = rerunService;
    }

    public void run(long analysisId) {
        // UC-1: 이 실행의 번호. 감시가 실패시킨 뒤 다시 요청되면 번호가 바뀌어 이 실행의 저장·실패 기록은 버려진다
        Integer attempt = null;
        try {
            attempt = rerunService.attempt(analysisId);
            Analysis analysis = analysisService.findForPipeline(analysisId);
            Optional<List<ExtractedConcept>> items =
                    conceptExtractor.tryExtract(
                            analysis,
                            conceptDraftService.findAllForMatching(),
                            analysisService.findFiles(analysisId));
            conceptLinkService.saveRerun(analysisId, items.orElse(null), attempt);
        } catch (RuntimeException e) {
            log.error("분석 {} 개념 다시 뽑기: 예기치 못한 오류로 FAILED", analysisId, e);
            rerunService.markFailed(analysisId, attempt);
        }
    }
}
