package com.vibenote.news;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** FR-1f AC74 Hacker News 읽기 (실제 API는 부르지 않는다, MockRestServiceServer). */
class HackerNewsClientTest {

    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    HackerNewsClient client(int top) {
        NewsProperties base = NewsFeedReaderTest.props(10);
        return new HackerNewsClient(
                builder,
                new NewsProperties(
                        base.hackerNewsUrl(),
                        top,
                        base.feeds(),
                        base.perFeed(),
                        base.timeout(),
                        base.tagBatch(),
                        base.tagRounds()),
                NewsFeedReaderTest.CLOCK,
                false);
    }

    void item(long id, String json) {
        server.expect(requestTo("https://hn.test/v0/item/" + id + ".json"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    @Test
    void AC74_topstories_앞에서_외부_링크가_있는_글만_읽는다() {
        server.expect(requestTo("https://hn.test/v0/topstories.json"))
                .andRespond(withSuccess("[11, 12, 13, 14, 15]", MediaType.APPLICATION_JSON));
        item(
                11,
                """
                {"id":11,"type":"story","title":"Show HN: A tiny SQL engine","url":"https://example.com/sql","time":1797811200}
                """);
        // 링크 없는 글(Ask HN)·채용 글·지워진 글은 건너뛴다
        item(12, "{\"id\":12,\"type\":\"story\",\"title\":\"Ask HN: 질문\",\"time\":1798000000}");
        item(
                13,
                "{\"id\":13,\"type\":\"job\",\"title\":\"Hiring\",\"url\":\"https://example.com/job\"}");
        server.expect(requestTo("https://hn.test/v0/item/14.json")).andRespond(withServerError());

        List<FetchedNews> items = client(4).top();

        assertThat(items)
                .containsExactly(
                        new FetchedNews(
                                "Hacker News",
                                "https://example.com/sql",
                                "Show HN: A tiny SQL engine",
                                null,
                                // 1797811200초 = 2026-12-21T00:00:00Z
                                LocalDateTime.of(2026, 12, 21, 9, 0)));
        server.verify();
    }

    @Test
    void AC74_목록을_못_받으면_NewsFetchException이다() {
        server.expect(requestTo("https://hn.test/v0/topstories.json"))
                .andRespond(withSuccess("{\"error\":1}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client(5).top())
                .isInstanceOf(NewsFetchException.class)
                .hasMessage("FORMAT");
    }
}
