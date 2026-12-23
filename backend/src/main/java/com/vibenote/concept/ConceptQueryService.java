package com.vibenote.concept;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.domain.Concept;
import com.vibenote.concept.domain.ConceptAppearance;
import com.vibenote.concept.dto.ConceptAppearanceResponse;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 다른 도메인(분석·찜·복습·추천)이 카드를 읽는 공통 조회 (F-00b). 일반 사용자에게는 PUBLISHED만 내보낸다 (NF-04). */
@Service
@Transactional(readOnly = true)
public class ConceptQueryService {

    private final ConceptMapper conceptMapper;

    public ConceptQueryService(ConceptMapper conceptMapper) {
        this.conceptMapper = conceptMapper;
    }

    /** PUBLISHED 카드. 없거나 DRAFT·HIDDEN이면 존재 여부를 드러내지 않고 CONCEPT_404 (AC2). */
    public Concept getPublished(long id) {
        return conceptMapper
                .findById(id)
                .filter(Concept::isPublished)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONCEPT_404));
    }

    /** ids 중 PUBLISHED 카드의 요약을 입력 순서대로 (중복·없는 id·비공개 카드는 뺀다, AC3). */
    public List<ConceptSummaryResponse> findPublishedSummaries(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<Long> distinctIds = List.copyOf(new LinkedHashSet<>(ids));
        Map<Long, Concept> byId =
                conceptMapper.findPublishedByIds(distinctIds).stream()
                        .collect(Collectors.toMap(Concept::getId, Function.identity()));
        return distinctIds.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .map(ConceptSummaryResponse::from)
                .toList();
    }

    /** ids 중 PUBLISHED 카드 전체(수준별 요약·본문·예제 포함), id → 카드 (WP-7 오늘 복습). */
    public Map<Long, Concept> findPublishedFull(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return conceptMapper.findPublishedFullByIds(List.copyOf(new LinkedHashSet<>(ids))).stream()
                .collect(Collectors.toMap(Concept::getId, Function.identity()));
    }

    /**
     * 카드마다 회원의 분석에서 가장 최근에 나온 위치, 카드 id → 위치 (NU-3 AC3). F-10 상세 등장 위치(최신순 첫 행)와 같은 조건·줄 판정이고, 나온
     * 적이 없는 카드는 빠진다. 쿼리 한 번이다.
     */
    @Transactional(readOnly = true)
    public Map<Long, ConceptAppearanceResponse> findLatestAppearances(
            long userId, java.util.Collection<Long> conceptIds) {
        if (conceptIds.isEmpty()) {
            return Map.of();
        }
        return conceptMapper.findLatestAppearances(conceptIds, userId).stream()
                .collect(
                        Collectors.toMap(
                                ConceptAppearance::getConceptId,
                                ConceptAppearanceResponse::from,
                                (first, second) -> first));
    }

    /** PUBLISHED 카드 전체의 요약, id 오름차순 (F-16 추천 후보). */
    public List<ConceptSummaryResponse> findAllPublishedSummaries() {
        return conceptMapper.findAllPublishedSummaries().stream()
                .map(ConceptSummaryResponse::from)
                .toList();
    }

    /** 회원이 찜한 PUBLISHED 카드. id·category만 채운다 (F-16 찜한 분야 신호·찜 카드 제외). */
    public List<Concept> findWishedByUser(long userId) {
        return conceptMapper.findWishedByUser(userId);
    }
}
