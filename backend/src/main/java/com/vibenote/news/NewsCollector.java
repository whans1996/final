package com.vibenote.news;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 개발 뉴스 주기 수집 (FR-1f AC74). 3시간마다 Hacker News(DS-12)와 기업 기술블로그 피드(DS-13)에서 제목·링크·발췌·발행 시각을 {@code
 * news_items}에 쌓고(같은 링크는 한 번만), 새 글 제목에 개념 카드를 붙인다. 출처 하나가 실패해도 나머지는 받는다.
 */
@Component
public class NewsCollector {

    private static final Logger log = LoggerFactory.getLogger(NewsCollector.class);

    private final HackerNewsClient hackerNews;
    private final NewsFeedReader feedReader;
    private final NewsTagger tagger;
    private final NewsMapper newsMapper;
    private final NewsProperties props;

    public NewsCollector(
            HackerNewsClient hackerNews,
            NewsFeedReader feedReader,
            NewsTagger tagger,
            NewsMapper newsMapper,
            NewsProperties props) {
        this.hackerNews = hackerNews;
        this.feedReader = feedReader;
        this.tagger = tagger;
        this.newsMapper = newsMapper;
        this.props = props;
    }

    /** 기본 3시간마다(Asia/Seoul). {@code app.news.collect-cron}이 {@code -}이면 돌지 않는다 (통합 테스트). */
    @Scheduled(cron = "${app.news.collect-cron:0 0 */3 * * *}", zone = "Asia/Seoul")
    public void run() {
        try {
            collect();
        } catch (RuntimeException e) {
            log.warn("뉴스 수집 실패", e);
        }
    }

    /**
     * @return 새로 쌓은 글 수
     */
    public int collect() {
        List<FetchedNews> fetched = new ArrayList<>();
        try {
            fetched.addAll(hackerNews.top());
        } catch (NewsFetchException e) {
            log.warn("뉴스 출처 {}를 받지 못해 건너뛴다 ({})", NewsProperties.HACKER_NEWS, e.getMessage());
        }
        for (NewsProperties.Feed feed : props.feeds()) {
            try {
                fetched.addAll(feedReader.read(feed));
            } catch (NewsFetchException e) {
                log.warn("뉴스 출처 {}를 받지 못해 건너뛴다 ({})", feed.name(), e.getMessage());
            }
        }
        int added = 0;
        for (FetchedNews news : fetched) {
            added += newsMapper.insertIgnore(news);
        }
        // 한 묶음이 꽉 찼으면 남은 글이 있을 수 있어 상한까지 더 붙인다 (실패하면 0이라 멈춘다)
        int tagged = 0;
        for (int round = 0; round < props.tagRounds(); round++) {
            int n = tagger.tagUntagged();
            tagged += n;
            if (n < props.tagBatch()) {
                break;
            }
        }
        log.info("뉴스 수집: 읽음 {} · 새 글 {} · 개념 붙임 {}", fetched.size(), added, tagged);
        return added;
    }
}
