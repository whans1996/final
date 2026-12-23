package com.vibenote.analysis.concept;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.concept.AnalysisConceptMapper.LinkRow;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.ConceptStatus;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 내 분석에 연결된 개념 조회 (F-08 AC7)와 숨기기·직접 연결 (WP-7 AC28). LLM을 부르지 않는다. */
@Service
public class AnalysisConceptService {

    private final AnalysisService analysisService;
    private final AnalysisConceptMapper mapper;
    private final ConceptQueryService conceptQueryService;
    private final Clock clock;

    public AnalysisConceptService(
            AnalysisService analysisService,
            AnalysisConceptMapper mapper,
            ConceptQueryService conceptQueryService,
            Clock clock) {
        this.analysisService = analysisService;
        this.mapper = mapper;
        this.conceptQueryService = conceptQueryService;
        this.clock = clock;
    }

    /**
     * 공개 카드만 위치와 함께, 검수 대기 초안은 수만. 주인이 숨긴 연결은 목록에서 빼고 주인에게만 {@code hiddenConcepts}로 준다 (WP-7 AC28).
     * 볼 수 있는 분석(F-19)이 아니면 ANALYSIS_404.
     */
    @Transactional(readOnly = true)
    public AnalysisConceptsResponse getConcepts(AnalysisViewer viewer, long analysisId) {
        Analysis analysis = analysisService.checkViewable(viewer, analysisId);
        boolean owner = viewer.isOwnerOf(analysis.getUserId());
        List<LinkRow> links = mapper.findByAnalysis(analysisId);
        Map<Long, ConceptSummaryResponse> published =
                conceptQueryService
                        .findPublishedSummaries(
                                links.stream()
                                        .filter(
                                                l ->
                                                        ConceptStatus.PUBLISHED
                                                                .name()
                                                                .equals(l.status()))
                                        .map(LinkRow::conceptId)
                                        .toList())
                        .stream()
                        .collect(Collectors.toMap(ConceptSummaryResponse::id, Function.identity()));
        List<AnalysisConceptItem> items =
                links.stream()
                        .filter(l -> !l.hidden() && published.containsKey(l.conceptId()))
                        // 자체 점검: 선별 밖 파일의 경로·줄·메모는 주인에게만 (WP-1 AC3, AX-1 AC21). 카드 이름은 그대로 준다
                        .map(l -> owner || l.selected() ? l : l.withoutFile())
                        .map(
                                l -> {
                                    ConceptLocation at =
                                            ConceptLocationGrader.grade(
                                                    l.lineHint(), l.lineCount());
                                    return new AnalysisConceptItem(
                                            published.get(l.conceptId()),
                                            l.fileId(),
                                            l.filePath(),
                                            l.lineHint(),
                                            l.contextNote(),
                                            l.source(),
                                            at.startLine(),
                                            at.endLine(),
                                            at.grade());
                                })
                        .toList();
        List<HiddenConceptItem> hidden =
                owner
                        ? links.stream()
                                .filter(l -> l.hidden() && published.containsKey(l.conceptId()))
                                .map(
                                        l ->
                                                new HiddenConceptItem(
                                                        l.conceptId(),
                                                        published.get(l.conceptId()).name()))
                                .toList()
                        : List.of();
        int pending =
                (int)
                        links.stream()
                                .filter(l -> ConceptStatus.DRAFT.name().equals(l.status()))
                                .count();
        return new AnalysisConceptsResponse(items, pending, hidden);
    }

    /**
     * 내 분석의 개념 연결을 숨기거나 되살리고 바뀐 개념 탭을 준다 (WP-7 AC28).
     *
     * @throws BusinessException ANALYSIS_404 내 미삭제 분석이 아님, CONCEPT_404 그 분석에 없는 연결
     */
    @Transactional
    public AnalysisConceptsResponse setHidden(
            long userId, long analysisId, long conceptId, boolean hidden) {
        analysisService.checkOwned(userId, analysisId);
        LocalDateTime hiddenAt = hidden ? LocalDateTime.now(clock).withNano(0) : null;
        if (mapper.updateHidden(analysisId, conceptId, hiddenAt) == 0) {
            throw new BusinessException(ErrorCode.CONCEPT_404);
        }
        return getConcepts(AnalysisViewer.member(userId), analysisId);
    }

    /**
     * 내 분석에 공개 카드를 직접 연결(source MANUAL)하고 바뀐 개념 탭을 준다 (WP-7 AC28).
     *
     * @throws BusinessException ANALYSIS_404 내 미삭제 분석이 아님, ANALYSIS_024 끝나지 않은 분석, CONCEPT_404 공개
     *     카드가 아님, ANALYSIS_001 이 분석의 파일이 아님, ANALYSIS_023 이미 연결됨(숨긴 연결 포함)
     */
    @Transactional
    public AnalysisConceptsResponse link(
            long userId, long analysisId, long conceptId, Long fileId) {
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_024);
        }
        conceptQueryService.getPublished(conceptId);
        if (fileId != null) {
            analysisService.getFile(AnalysisViewer.member(userId), analysisId, fileId);
        }
        try {
            mapper.insertManual(analysisId, conceptId, fileId);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.ANALYSIS_023);
        }
        return getConcepts(AnalysisViewer.member(userId), analysisId);
    }

    /** 이 분석에 연결된 카드 id (숨긴 연결 포함, AX-1 AC28). 전체 실행이 부르므로 소유를 확인하지 않는다. */
    @Transactional(readOnly = true)
    public java.util.Set<Long> findLinkedIds(long analysisId) {
        return new java.util.HashSet<>(mapper.findLinkedConceptIds(analysisId));
    }

    /**
     * 보강 연결을 {@code origin=EXPANDED}로 남기고 (이미 있는 카드는 건너뜀), 연결이 생겼으면 EMPTY 개념 상태를 READY로 바꾼다 (AX-1
     * AC28). 넣은 연결 수.
     */
    @Transactional
    public int saveExpanded(long analysisId, List<ExpandedLink> links) {
        if (links.isEmpty()) {
            return 0;
        }
        int inserted = mapper.insertExpanded(analysisId, links);
        if (inserted > 0) {
            mapper.markExpandedReady(analysisId);
        }
        return inserted;
    }

    /** 퀴즈 프롬프트에 넣을 연결 개념 (F-14 AC2). 파이프라인이 부르므로 소유를 확인하지 않는다. */
    @Transactional(readOnly = true)
    public List<LinkedConcept> findForQuiz(long analysisId) {
        return mapper.findForQuiz(analysisId);
    }
}
