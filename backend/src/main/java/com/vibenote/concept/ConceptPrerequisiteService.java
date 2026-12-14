package com.vibenote.concept;

import com.vibenote.concept.dto.PrerequisiteItem;
import com.vibenote.learning.LearningQueryService;
import com.vibenote.learning.domain.ConceptLearningState;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 카드의 선수 개념 (WP-7 AC12, G9). 시드 frontmatter {@code prereq}가 만든 {@code concept_prerequisites} 중 공개
 * 카드만, 이름 순으로 주고 보는 회원의 학습함(L-1c) 여부를 붙인다. 비회원은 모두 학습함이 아니다.
 */
@Service
public class ConceptPrerequisiteService {

    private final ConceptMapper conceptMapper;
    private final LearningQueryService learningQueryService;

    public ConceptPrerequisiteService(
            ConceptMapper conceptMapper, LearningQueryService learningQueryService) {
        this.conceptMapper = conceptMapper;
        this.learningQueryService = learningQueryService;
    }

    /** 카드 id마다 선수 개념 목록. 없는 카드는 빈 목록이다. */
    @Transactional(readOnly = true)
    public Map<Long, List<PrerequisiteItem>> find(Long userId, Collection<Long> conceptIds) {
        if (conceptIds.isEmpty()) {
            return Map.of();
        }
        List<ConceptMapper.PrerequisiteRow> rows = conceptMapper.findPrerequisites(conceptIds);
        Map<Long, ConceptLearningState> states =
                userId == null || rows.isEmpty()
                        ? Map.of()
                        : learningQueryService.states(
                                userId,
                                rows.stream()
                                        .map(ConceptMapper.PrerequisiteRow::prereqId)
                                        .toList());
        Map<Long, List<PrerequisiteItem>> grouped =
                rows.stream()
                        .collect(
                                Collectors.groupingBy(
                                        ConceptMapper.PrerequisiteRow::conceptId,
                                        Collectors.mapping(
                                                r ->
                                                        new PrerequisiteItem(
                                                                r.prereqId(),
                                                                r.name(),
                                                                states.containsKey(r.prereqId())
                                                                        && states.get(r.prereqId())
                                                                                .learned()),
                                                Collectors.toList())));
        return conceptIds.stream()
                .distinct()
                .collect(Collectors.toMap(id -> id, id -> grouped.getOrDefault(id, List.of())));
    }

    /** 다음 개념으로 보일 카드 수 (UC-8 L4). */
    static final int NEXT_LIMIT = 5;

    /**
     * 이 카드를 선수로 갖는 공개 카드(다음 개념), 이름순 {@value #NEXT_LIMIT}장과 보는 회원의 학습함 여부 (UC-8 L4). 비회원은 모두 학습함이
     * 아니다.
     */
    @Transactional(readOnly = true)
    public List<PrerequisiteItem> findNext(Long userId, long conceptId) {
        List<ConceptMapper.DependentRow> rows = conceptMapper.findDependents(conceptId, NEXT_LIMIT);
        Map<Long, ConceptLearningState> states =
                userId == null || rows.isEmpty()
                        ? Map.of()
                        : learningQueryService.states(
                                userId, rows.stream().map(ConceptMapper.DependentRow::id).toList());
        return rows.stream()
                .map(
                        r ->
                                new PrerequisiteItem(
                                        r.id(),
                                        r.name(),
                                        states.containsKey(r.id()) && states.get(r.id()).learned()))
                .toList();
    }

    /** 카드 하나의 선수 개념. */
    @Transactional(readOnly = true)
    public List<PrerequisiteItem> find(Long userId, long conceptId) {
        return find(userId, List.of(conceptId)).get(conceptId);
    }
}
