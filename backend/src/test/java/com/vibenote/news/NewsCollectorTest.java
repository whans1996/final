package com.vibenote.news;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.IntegrationTestBase;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

/** FR-1f AC74 주기 수집 (실제 출처는 부르지 않는다: 가짜 HTTP + mock LLM fixture). */
@Transactional
class NewsCollectorTest extends IntegrationTestBase {

    static final NewsProperties.Feed BLOG =
            new NewsProperties.Feed("테스트 블로그", "https://blog.test/feed");
    static final NewsProperties.Feed DOWN =
            new NewsProperties.Feed("죽은 블로그", "https://down.test/feed");
    static final NewsProperties PROPS =
            new NewsProperties(
                    "https://hn.test", 30, List.of(DOWN, BLOG), 10, Duration.ofSeconds(5), 20, 3);

    @Autowired LlmClient llm;
    @Autowired PromptTemplates templates;
    @Autowired ConceptQueryService conceptQueryService;
    @Autowired NewsMapper newsMapper;
    @Autowired JdbcTemplate jdbc;

    final RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server;
    final List<LlmRequest> llmRequests = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockRestServiceServer.bindTo(builder).ignoreExpectOrder(true).build();
        jdbc.update("DELETE FROM news_items");
    }

    NewsCollector collector(LlmClient client) {
        return collector(client, PROPS);
    }

    NewsCollector collector(LlmClient client, NewsProperties props) {
        LlmClient recording =
                request -> {
                    llmRequests.add(request);
                    return client.complete(request);
                };
        return new NewsCollector(
                new HackerNewsClient(builder, props, NewsFeedReaderTest.CLOCK, false),
                new NewsFeedReader(builder, props, NewsFeedReaderTest.CLOCK, false),
                new NewsTagger(recording, templates, conceptQueryService, newsMapper, props),
                newsMapper,
                props);
    }

    void expectSources() {
        server.expect(requestTo("https://hn.test/v0/topstories.json"))
                .andRespond(withSuccess("[11]", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://hn.test/v0/item/11.json"))
                .andRespond(
                        withSuccess(
                                "{\"id\":11,\"type\":\"story\",\"title\":\"A tiny SQL engine\","
                                    + "\"url\":\"https://example.com/sql\",\"time\":1797811200}",
                                MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://down.test/feed")).andRespond(withServerError());
        server.expect(requestTo("https://blog.test/feed"))
                .andRespond(withSuccess(NewsFeedReaderTest.RSS, MediaType.APPLICATION_XML));
    }

    @Test
    void AC74_제목_링크_발췌_발행시각을_쌓고_실패한_출처는_건너뛰고_개념을_붙인다() {
        expectSources();

        int added = collector(llm).collect();

        // HN 1 + 블로그 3 (javascript: 링크 글은 버림), 죽은 블로그는 건너뜀
        assertThat(added).isEqualTo(4);
        List<Map<String, Object>> rows =
                jdbc.queryForList(
                        "SELECT source, url, title, excerpt, published_at, concept_keys FROM"
                                + " news_items ORDER BY COALESCE(published_at, created_at) DESC, id"
                                + " DESC");
        assertThat(rows)
                .extracting(r -> r.get("url"))
                .containsExactlyInAnyOrder(
                        "https://example.com/sql",
                        "https://blog.test/posts/1",
                        "https://blog.test/posts/3",
                        "https://blog.test/posts/4");
        Map<String, Object> first =
                rows.stream()
                        .filter(r -> "https://blog.test/posts/1".equals(r.get("url")))
                        .findFirst()
                        .orElseThrow();
        assertThat(first.get("source")).isEqualTo("테스트 블로그");
        assertThat(first.get("title")).isEqualTo("Spring Boot 4로 올린 이야기 & 배운 점");
        assertThat(first.get("excerpt")).isEqualTo("첫 문단 굵게 입니다.");
        assertThat(first.get("published_at").toString()).startsWith("2026-12-22");
        // NEWS_TAG 호출 1회에 제목만 보낸다 (발췌·링크 없음). mock fixture가 1~3번에 시드 카드 이름을 붙인다
        assertThat(llmRequests).hasSize(1);
        LlmRequest request = llmRequests.getFirst();
        assertThat(request.stage()).isEqualTo(LlmStage.NEWS_TAG);
        assertThat(request.prompt())
                .contains("A tiny SQL engine")
                .contains("RestClient (외부 API 호출)")
                .doesNotContain("첫 문단")
                .doesNotContain("https://blog.test");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM news_items WHERE concept_keys IS NULL",
                                Integer.class))
                .isZero();
        assertThat(
                        jdbc.queryForList(
                                "SELECT CAST(concept_keys AS CHAR) FROM news_items", String.class))
                .anySatisfy(keys -> assertThat(keys).contains("RestClient (외부 API 호출)"))
                .anySatisfy(keys -> assertThat(keys).contains("@Scheduled 스케줄링"))
                .anySatisfy(keys -> assertThat(keys).isEqualTo("[]"));
    }

    @Test
    void AC74_다시_돌아도_같은_링크는_한_번만_쌓고_붙인_글은_다시_묻지_않는다() {
        expectSources();
        collector(llm).collect();
        server.reset();
        expectSources();
        llmRequests.clear();

        int added = collector(llm).collect();

        assertThat(added).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM news_items", Integer.class))
                .isEqualTo(4);
        assertThat(llmRequests).isEmpty();
    }

    @Test
    void AC74_한_묶음이_꽉_차면_상한_횟수까지_더_붙이고_남은_글은_다음_수집으로_넘긴다() {
        expectSources();
        NewsProperties small =
                new NewsProperties(
                        "https://hn.test",
                        30,
                        List.of(DOWN, BLOG),
                        10,
                        Duration.ofSeconds(5),
                        1,
                        2);

        assertThat(collector(llm, small).collect()).isEqualTo(4);

        // 묶음 1개씩 2번까지만 부르고 나머지 2개는 다음 수집 때 붙인다
        assertThat(llmRequests).hasSize(2);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM news_items WHERE concept_keys IS NULL",
                                Integer.class))
                .isEqualTo(2);
    }

    @Test
    void AC74_LLM이_실패하면_글은_남기고_다음_수집_때_다시_붙인다() {
        expectSources();
        LlmClient broken =
                request -> {
                    throw new IllegalStateException("LLM_503");
                };

        assertThat(collector(broken).collect()).isEqualTo(4);

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM news_items WHERE concept_keys IS NULL",
                                Integer.class))
                .isEqualTo(4);

        // 형식이 틀린 응답(목록 밖 키·범위 밖 번호)은 버리고 빈 배열로 남긴다
        server.reset();
        expectSources();
        LlmClient odd =
                request ->
                        new LlmResponse(
                                "{\"tags\":[{\"index\":1,\"conceptKeys\":[\"없는 카드\"]},"
                                        + "{\"index\":99,\"conceptKeys\":[\"@Scheduled 스케줄링\"]}]}",
                                "mock",
                                0,
                                0);
        collector(odd).collect();
        assertThat(
                        jdbc.queryForList(
                                "SELECT CAST(concept_keys AS CHAR) FROM news_items", String.class))
                .hasSize(4)
                .allSatisfy(keys -> assertThat(keys).isEqualTo("[]"));
    }
}
