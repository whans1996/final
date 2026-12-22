package com.vibenote.news;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import com.vibenote.news.dto.NewsConceptResponse;
import com.vibenote.news.dto.NewsItemResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 개발 뉴스 목록 (FR-1f AC75). */
@Service
public class NewsService {

    public static final int DEFAULT_LIMIT = 20;
    public static final int MAX_LIMIT = 50;

    /** 내 개념과 겹치는 글을 찾는 범위: 최신 글 이만큼 안에서 겹치는 글을 위로 올린다. */
    static final int WINDOW = 100;

    private final NewsMapper newsMapper;
    private final ConceptQueryService conceptQueryService;

    public NewsService(NewsMapper newsMapper, ConceptQueryService conceptQueryService) {
        this.newsMapper = newsMapper;
        this.conceptQueryService = conceptQueryService;
    }

    /** 최신 {@value #WINDOW}개 안에서 내 분석 개념과 겹치는 글을 먼저, 그 안에서는 최신순으로 {@code limit}개. */
    @Transactional(readOnly = true)
    public List<NewsItemResponse> list(long userId, Integer limit) {
        int size = limit == null ? DEFAULT_LIMIT : limit;
        if (size < 1 || size > MAX_LIMIT) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("limit", "1 이상 " + MAX_LIMIT + " 이하여야 합니다."));
        }
        List<NewsItem> items = newsMapper.findLatest(WINDOW);
        if (items.isEmpty()) {
            return List.of();
        }
        Map<String, Long> published = new HashMap<>();
        for (ConceptSummaryResponse card : conceptQueryService.findAllPublishedSummaries()) {
            published.put(card.name(), card.id());
        }
        Map<Long, Long> mine = new HashMap<>();
        for (NewsMapper.MyConcept c : newsMapper.findMyConcepts(userId)) {
            mine.put(c.conceptId(), c.analysisId());
        }
        List<NewsItemResponse> related = new ArrayList<>();
        List<NewsItemResponse> rest = new ArrayList<>();
        for (NewsItem item : items) {
            List<NewsConceptResponse> concepts = new ArrayList<>();
            boolean overlap = false;
            for (String key : item.conceptKeys() == null ? List.<String>of() : item.conceptKeys()) {
                // 숨기거나 지운 카드는 뺀다
                Long id = published.get(key);
                if (id != null) {
                    Long analysisId = mine.get(id);
                    overlap |= analysisId != null;
                    concepts.add(new NewsConceptResponse(id, key, analysisId != null, analysisId));
                }
            }
            (overlap ? related : rest)
                    .add(
                            new NewsItemResponse(
                                    item.id(),
                                    item.source(),
                                    item.title(),
                                    item.url(),
                                    item.excerpt(),
                                    item.publishedAt() == null
                                            ? null
                                            : item.publishedAt()
                                                    .atZone(ClockConfig.ZONE)
                                                    .toOffsetDateTime(),
                                    List.copyOf(concepts),
                                    overlap));
        }
        related.addAll(rest);
        return related.size() > size ? List.copyOf(related.subList(0, size)) : related;
    }
}
