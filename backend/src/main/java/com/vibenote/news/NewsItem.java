package com.vibenote.news;

import java.time.LocalDateTime;
import java.util.List;

/**
 * {@code news_items} 행.
 *
 * @param conceptKeys NEWS_TAG가 붙인 시드 카드 이름. 아직 안 붙였으면 null
 */
public record NewsItem(
        long id,
        String source,
        String url,
        String title,
        String excerpt,
        LocalDateTime publishedAt,
        List<String> conceptKeys,
        LocalDateTime createdAt) {}
