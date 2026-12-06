package com.vibenote.showcase;

import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.concept.ConceptService;
import com.vibenote.showcase.dto.PublicAnalysisItemResponse;
import com.vibenote.showcase.dto.ShowcaseSearchRequest;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 공개 분석 목록 (WP-13a U8 프로필 절·P14 쇼케이스). 미삭제·공개·DONE·주인 ACTIVE인 분석만 (WP-1 viewable의 공개 갈래와 같은 조건).
 */
@Service
@Transactional(readOnly = true)
public class ShowcaseService {

    private final ShowcaseMapper showcaseMapper;

    public ShowcaseService(ShowcaseMapper showcaseMapper) {
        this.showcaseMapper = showcaseMapper;
    }

    public PageResponse<PublicAnalysisItemResponse> search(
            ShowcaseSearchRequest search, PageQuery page) {
        String keyword =
                search.keyword() == null ? null : ConceptService.escapeLike(search.keyword());
        long total = showcaseMapper.countPublic(search.userId(), keyword);
        List<PublicAnalysisItemResponse> items =
                total == 0
                        ? List.of()
                        : showcaseMapper
                                .findPublic(search.userId(), keyword, page.size(), page.offset())
                                .stream()
                                .map(PublicAnalysisItemResponse::from)
                                .toList();
        return PageResponse.of(items, page, total);
    }
}
