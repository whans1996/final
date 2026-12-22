package com.vibenote.news;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** FR-1f AC74 기술블로그 RSS·Atom 읽기 (실제 피드는 부르지 않는다, MockRestServiceServer). */
class NewsFeedReaderTest {

    static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-22T03:00:00Z"), ZoneId.of("Asia/Seoul"));
    static final NewsProperties.Feed FEED =
            new NewsProperties.Feed("테스트 블로그", "https://blog.test/feed");

    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    final NewsFeedReader reader = new NewsFeedReader(builder, props(2), CLOCK, false);

    static NewsProperties props(int perFeed) {
        return new NewsProperties(
                "https://hn.test", 30, List.of(FEED), perFeed, Duration.ofSeconds(5), 20, 3);
    }

    static final String RSS =
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:content="http://purl.org/rss/1.0/modules/content/">
              <channel>
                <title>테스트 블로그</title>
                <link>https://blog.test</link>
                <item>
                  <title>  Spring Boot 4로 올린 이야기 &amp; 배운 점 </title>
                  <link>https://blog.test/posts/1</link>
                  <description><![CDATA[<p>첫 문단 <b>굵게</b>&nbsp;입니다.</p><script>alert(1)</script>]]></description>
                  <pubDate>Tue, 22 Dec 2026 01:00:00 +0000</pubDate>
                </item>
                <item>
                  <title>두 번째 글</title>
                  <link>javascript:alert(1)</link>
                  <description>나쁜 링크</description>
                </item>
                <item>
                  <title>세 번째 글</title>
                  <link>https://blog.test/posts/3</link>
                </item>
                <item>
                  <title>perFeed 밖</title>
                  <link>https://blog.test/posts/4</link>
                </item>
              </channel>
            </rss>
            """;

    static final String ATOM =
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>D2</title>
              <entry>
                <title>JVM 가비지 컬렉션 살펴보기</title>
                <link rel="alternate" href="https://d2.test/helloworld/1"/>
                <link rel="self" href="https://d2.test/self/1"/>
                <updated>2026-12-21T09:30:00+09:00</updated>
                <content type="html">&lt;p&gt;요약 글&lt;/p&gt;</content>
              </entry>
            </feed>
            """;

    @Test
    void AC74_RSS에서_제목_링크_발췌_발행시각을_읽고_나쁜_링크는_버린다() {
        server.expect(requestTo("https://blog.test/feed"))
                .andRespond(withSuccess(RSS, MediaType.APPLICATION_XML));

        List<FetchedNews> items = reader.read(FEED);

        // perFeed = 2: 쓸 수 있는 글을 앞에서 2개까지 (javascript: 링크는 건너뛴다)
        assertThat(items)
                .containsExactly(
                        new FetchedNews(
                                "테스트 블로그",
                                "https://blog.test/posts/1",
                                "Spring Boot 4로 올린 이야기 & 배운 점",
                                "첫 문단 굵게 입니다.",
                                LocalDateTime.of(2026, 12, 22, 10, 0)),
                        new FetchedNews(
                                "테스트 블로그", "https://blog.test/posts/3", "세 번째 글", null, null));
    }

    @Test
    void AC74_Atom은_alternate_링크와_updated를_쓴다() {
        server.expect(requestTo("https://blog.test/feed"))
                .andRespond(withSuccess(ATOM, MediaType.APPLICATION_ATOM_XML));

        assertThat(reader.read(FEED))
                .containsExactly(
                        new FetchedNews(
                                "테스트 블로그",
                                "https://d2.test/helloworld/1",
                                "JVM 가비지 컬렉션 살펴보기",
                                "요약 글",
                                LocalDateTime.of(2026, 12, 21, 9, 30)));
    }

    @Test
    void AC74_발췌는_200자까지만_남기고_미래_시각은_지금으로_바꾼다() {
        String body =
                """
                <rss><channel><item>
                  <title>긴 글</title>
                  <link>https://blog.test/long</link>
                  <description>%s</description>
                  <pubDate>Fri, 01 Jan 2027 00:00:00 GMT</pubDate>
                </item></channel></rss>
                """
                        .formatted("가".repeat(500));
        server.expect(requestTo("https://blog.test/feed"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_XML));

        FetchedNews item = reader.read(FEED).getFirst();

        assertThat(item.excerpt()).hasSize(200);
        assertThat(item.publishedAt()).isEqualTo(LocalDateTime.of(2026, 12, 22, 12, 0));
    }

    @Test
    void AC74_리다이렉트는_같은_호스트로만_따라가고_다른_호스트면_NewsFetchException이다() {
        HttpHeaders sameHost = new HttpHeaders();
        sameHost.setLocation(URI.create("/feed/"));
        server.expect(requestTo("https://blog.test/feed"))
                .andRespond(withStatus(HttpStatus.MOVED_PERMANENTLY).headers(sameHost));
        server.expect(requestTo("https://blog.test/feed/"))
                .andRespond(withSuccess(RSS, MediaType.APPLICATION_XML));

        assertThat(reader.read(FEED)).isNotEmpty();

        server.reset();
        HttpHeaders otherHost = new HttpHeaders();
        otherHost.setLocation(URI.create("http://169.254.169.254/latest"));
        server.expect(requestTo("https://blog.test/feed"))
                .andRespond(withStatus(HttpStatus.FOUND).headers(otherHost));
        assertThatThrownBy(() -> reader.read(FEED))
                .isInstanceOf(NewsFetchException.class)
                .hasMessage("REDIRECT_OTHER_HOST");
        assertThatThrownBy(
                        () ->
                                NewsHttp.redirectTarget(
                                        URI.create("https://blog.test/feed"),
                                        URI.create("https://blog.test/feed"),
                                        "file:///etc/passwd"))
                .isInstanceOf(NewsFetchException.class);
    }

    @Test
    void AC74_본문이_상한보다_크면_NewsFetchException이다() {
        byte[] big = new byte[NewsHttp.MAX_BYTES + 1];
        assertThatThrownBy(() -> NewsHttp.readCapped(new ByteArrayInputStream(big)))
                .isInstanceOf(NewsFetchException.class)
                .hasMessage("TOO_LARGE");
    }

    @Test
    void AC74_HTTP_오류와_XML이_아닌_본문과_DOCTYPE은_NewsFetchException이다() {
        server.expect(requestTo("https://blog.test/feed")).andRespond(withServerError());
        assertThatThrownBy(() -> reader.read(FEED))
                .isInstanceOf(NewsFetchException.class)
                .hasMessage("HTTP 500");

        assertThatThrownBy(() -> NewsFeedReader.parse("<html>".getBytes(), "s", 10, CLOCK))
                .isInstanceOf(NewsFetchException.class)
                .hasMessage("FORMAT");
        String xxe =
                "<?xml version=\"1.0\"?><!DOCTYPE rss [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>"
                        + "<rss><channel><item><title>&x;</title><link>https://a.test/1</link>"
                        + "</item></channel></rss>";
        assertThatThrownBy(() -> NewsFeedReader.parse(xxe.getBytes(), "s", 10, CLOCK))
                .isInstanceOf(NewsFetchException.class)
                .hasMessage("FORMAT");
    }
}
