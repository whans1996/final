package com.vibenote.analysis.concept;

import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmBudget;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 개념 다시 뽑기 접수 (WP-5 AC35, C2). 개념 추출이 실패(FAILED)했거나 연결 0개(EMPTY)인 내 DONE 분석에서 추출 단계만 다시 돌린다. 분석당
 * {@code analysis.concept.max-reruns}회. 실행은 커밋 뒤 {@link ConceptRerunLauncher}가 맡는다.
 */
@Service
public class ConceptRerunService {

    private final AnalysisMapper analysisMapper;
    private final AnalysisConceptMapper conceptMapper;
    private final ConceptExtractProperties properties;
    private final LlmBudget llmBudget;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    ConceptRerunService(
            AnalysisMapper analysisMapper,
            AnalysisConceptMapper conceptMapper,
            ConceptExtractProperties properties,
            LlmBudget llmBudget,
            ApplicationEventPublisher events,
            Clock clock) {
        this.analysisMapper = analysisMapper;
        this.conceptMapper = conceptMapper;
        this.properties = properties;
        this.llmBudget = llmBudget;
        this.events = events;
        this.clock = clock;
    }

    /**
     * 분석 행을 잠가 같은 분석의 동시 요청은 하나만 RUNNING으로 만든다. 검사 순서는 404 → 409(DONE 아님) → 409(상태) → 429 → 503.
     */
    @Transactional
    public ConceptRerunResponse request(long userId, long analysisId) {
        AnalysisDetail analysis =
                analysisMapper
                        .lockOwnedDetail(analysisId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_009);
        }
        ConceptStatus status = analysis.getConceptStatus();
        if (status != ConceptStatus.FAILED && status != ConceptStatus.EMPTY) {
            throw new BusinessException(ErrorCode.ANALYSIS_030);
        }
        if (analysis.getConceptReruns() >= properties.maxReruns()) {
            throw new BusinessException(
                    ErrorCode.ANALYSIS_029,
                    ErrorCode.ANALYSIS_029
                            .message()
                            .replace("{limit}", String.valueOf(properties.maxReruns())),
                    null);
        }
        if (!llmBudget.available()) {
            throw new BusinessException(ErrorCode.LLM_001);
        }
        conceptMapper.startRerun(analysisId);
        events.publishEvent(new ConceptRerunRequestedEvent(analysisId));
        return new ConceptRerunResponse(
                ConceptStatus.RUNNING,
                Math.max(0, properties.maxReruns() - analysis.getConceptReruns() - 1));
    }

    /** RUNNING을 FAILED로 (실행기 거절). 커밋 이후 콜백에서도 불리므로 새 트랜잭션으로 쓴다. */
    @Transactional(
            propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void markFailed(long analysisId) {
        conceptMapper.finishRerun(analysisId, true, null);
    }

    /** attempt가 있으면 그 실행 번호일 때만 FAILED로 (UC-1) */
    @Transactional(
            propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void markFailed(long analysisId, Integer attempt) {
        conceptMapper.finishRerun(analysisId, true, attempt);
    }

    /** 다시 뽑기 실행 번호 (UC-1). 실행기에서 시작할 때 읽어 저장·실패에 넘긴다 */
    public Integer attempt(long analysisId) {
        return conceptMapper.findRerunAttempt(analysisId);
    }

    /** 재시작으로 중단된 다시 뽑기를 FAILED로 (WP-5 AC35, 흐름 failAllPending과 같음). 바꾼 수. */
    @Transactional
    public int failInterrupted() {
        return failInterrupted(null);
    }

    /** 시작한 뒤 그 시각보다 오래 멈춘 다시 뽑기만 (UC-1 S5 감시). {@code null}이면 모두 (재시작). */
    @Transactional
    public int failInterrupted(LocalDateTime before) {
        return conceptMapper.failRunningReruns(before);
    }

    /** 실행기에서 시작할 때 (UC-1 S2). 감시는 이 시각부터 잰다. */
    @Transactional
    public void markStarted(long id) {
        conceptMapper.markRerunStarted(id, LocalDateTime.now(clock));
    }
}
