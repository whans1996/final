package com.vibenote.news;

import java.time.LocalDateTime;

/**
 * 출처에서 읽은 글 하나 (정리 끝난 값).
 *
 * @param source 출처 이름
 * @param url 원문 주소 (http·https, 500자 이내)
 * @param title 제목 (300자 이내)
 * @param excerpt 요약 앞 200자, 없으면 null
 * @param publishedAt 발행 시각 (Asia/Seoul), 모르면 null
 */
public record FetchedNews(
        String source, String url, String title, String excerpt, LocalDateTime publishedAt) {}
