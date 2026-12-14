package com.vibenote.concept;

import com.vibenote.common.Level;
import com.vibenote.common.mybatis.LikeEscape;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.concept.domain.Concept;
import com.vibenote.concept.dto.ConceptAppearanceResponse;
import com.vibenote.concept.dto.ConceptDetailResponse;
import com.vibenote.concept.dto.ConceptSearchRequest;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import com.vibenote.concept.ncs.NcsUnitService;
import com.vibenote.concept.wish.ConceptWishService;
import com.vibenote.learning.LearningDayService;
import com.vibenote.learning.LearningQueryService;
import com.vibenote.user.UserService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 개념 카드 목록·검색 (F-09)·상세 (F-10). 공개(PUBLISHED) 카드만 다룬다 (NF-04). */
@Service
@Transactional(readOnly = true)
public class ConceptService {

    static final int RELATED_LIMIT = 4;

    private final ConceptMapper conceptMapper;
    private final ConceptQueryService conceptQueryService;
    private final ConceptWishService conceptWishService;
    private final UserService userService;
    private final NcsUnitService ncsUnitService;
    private final LearningDayService learningDayService;
    private final LearningQueryService learningQueryService;
    private final ConceptPrerequisiteService conceptPrerequisiteService;

    public ConceptService(
            ConceptMapper conceptMapper,
            ConceptQueryService conceptQueryService,
            ConceptWishService conceptWishService,
            UserService userService,
            NcsUnitService ncsUnitService,
            LearningDayService learningDayService,
            LearningQueryService learningQueryService,
            ConceptPrerequisiteService conceptPrerequisiteService) {
        this.conceptMapper = conceptMapper;
        this.conceptQueryService = conceptQueryService;
        this.conceptWishService = conceptWishService;
        this.userService = userService;
        this.ncsUnitService = ncsUnitService;
        this.learningDayService = learningDayService;
        this.learningQueryService = learningQueryService;
        this.conceptPrerequisiteService = conceptPrerequisiteService;
    }

    /**
     * 공개 카드 목록 (F-09). userId가 있고 활성 회원이면 기본 정렬이 내 수준 먼저다 (K-2a AC8). 비로그인·탈퇴 회원(깨진 토큰은 #376부터
     * 401)은 수준을 모르므로 POPULAR.
     */
    public PageResponse<ConceptSummaryResponse> search(
            ConceptSearchRequest search, PageQuery page, Long userId) {
        String keyword = LikeEscape.escape(search.keyword());
        Level viewerLevel = userService.findActiveLevel(userId);
        // 비회원은 학습 상태·내 카드 조건을 무시한다 (WP-13a AC2·AC8)
        String status = userId == null ? null : search.status();
        boolean mine = userId != null && search.mine();
        long total =
                conceptMapper.countPublished(
                        keyword,
                        search.category(),
                        search.difficultyValue(),
                        search.ncsUnit(),
                        userId,
                        status,
                        mine);
        List<ConceptSummaryResponse> items =
                total == 0
                        ? List.of()
                        : conceptMapper
                                .findPublished(
                                        keyword,
                                        search.category(),
                                        search.difficultyValue(),
                                        search.ncsUnit(),
                                        search.sortFor(viewerLevel),
                                        viewerLevel,
                                        userId,
                                        status,
                                        mine,
                                        page.size(),
                                        page.offset())
                                .stream()
                                .map(ConceptSummaryResponse::from)
                                .toList();
        return PageResponse.of(items, page, total);
    }

    /**
     * 공개 카드 상세 (F-10). userId가 null(비로그인·탈퇴 회원. 깨진 토큰은 #376부터 401)이면 등장 위치는 빈 배열이고 찜 여부는 false, 내
     * 수준은 null이다 (F-12 AC7, K-1 AC2), 학습 상태도 null이다 (WP-13a AC3). 없거나 비공개 카드면 CONCEPT_404 (AC2). 활성
     * 회원이 열면 그날 읽기로 센다 (WP-7 AC22). 그래서 이 메서드만 쓰기 트랜잭션이다.
     */
    @Transactional
    public ConceptDetailResponse getDetail(long id, Long userId) {
        Concept concept = conceptQueryService.getPublished(id);
        Level viewerLevel = userService.findActiveLevel(userId);
        if (viewerLevel != null) {
            learningDayService.recordRead(userId, id);
        }
        List<ConceptAppearanceResponse> appearances =
                userId == null
                        ? List.of()
                        : conceptMapper.findAppearances(id, userId).stream()
                                .map(ConceptAppearanceResponse::from)
                                .toList();
        return ConceptDetailResponse.of(
                concept,
                conceptWishService.isWished(id, userId),
                appearances,
                related(concept),
                viewerLevel,
                ncsUnitService.findByConcept(id),
                userId == null ? null : conceptMapper.findLearningStatus(id, userId),
                userId == null
                        ? null
                        : learningQueryService.myLearning(userId, List.of(id)).get(id),
                conceptPrerequisiteService.find(userId, id),
                conceptPrerequisiteService.findNext(userId, id));
    }

    /** 함께 등장한 카드를 먼저 담고, 모자란 자리를 같은 카테고리 인기순으로 채운다 (AC6·AC7). */
    private List<ConceptSummaryResponse> related(Concept concept) {
        List<Concept> picked =
                new ArrayList<>(conceptMapper.findCoOccurring(concept.getId(), RELATED_LIMIT));
        int remaining = RELATED_LIMIT - picked.size();
        if (remaining > 0) {
            List<Long> excludeIds = new ArrayList<>();
            excludeIds.add(concept.getId());
            picked.forEach(c -> excludeIds.add(c.getId()));
            picked.addAll(
                    conceptMapper.findSameCategoryPopular(
                            concept.getCategory(), excludeIds, remaining));
        }
        return picked.stream().map(ConceptSummaryResponse::from).toList();
    }
}
