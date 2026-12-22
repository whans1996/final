package com.vibenote.news;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 개발 뉴스 수집 설정 ({@code app.news.*}, FR-1f AC73·AC74). 출처는 {@code data/datasets.json} DS-12(Hacker
 * News)· DS-13(기업 기술블로그 피드)에 등록한 것만 쓴다 ({@code NewsPropertiesTest}가 목록이 같은지 본다).
 *
 * @param hackerNewsUrl Hacker News API 주소 (테스트가 바꾼다). 비우면 부르지 않는다
 * @param hackerNewsTop topstories 앞에서 볼 글 수
 * @param feeds 기술블로그 RSS·Atom 피드
 * @param perFeed 피드마다 가져올 최신 글 수
 * @param timeout 연결·응답 대기 상한
 * @param tagBatch NEWS_TAG 호출 한 번에 개념을 붙일 제목 수
 * @param tagRounds 한 번 수집에서 NEWS_TAG를 부르는 최대 횟수. 남은 글이 한 묶음보다 적으면 그만 부른다 (첫 수집·글이 많이 들어온 때 오래된 글이
 *     계속 비어 있지 않게, FR-1f 리뷰)
 */
@ConfigurationProperties("app.news")
public record NewsProperties(
        @DefaultValue("https://hacker-news.firebaseio.com") String hackerNewsUrl,
        @DefaultValue("30") int hackerNewsTop,
        @DefaultValue List<Feed> feeds,
        @DefaultValue("10") int perFeed,
        @DefaultValue("5s") Duration timeout,
        @DefaultValue("20") int tagBatch,
        @DefaultValue("3") int tagRounds) {

    /** 출처 이름. */
    public static final String HACKER_NEWS = "Hacker News";

    /**
     * @param name 화면에 보이는 출처 이름 (30자 이내, DS-13 sources의 name)
     * @param url 피드 주소
     */
    public record Feed(String name, String url) {}
}
