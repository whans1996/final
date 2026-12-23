package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.vibenote.analysis.fetch.FetchProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.unit.DataSize;
import org.springframework.web.client.RestClient;

/** FR-1h AC92·AC94 GitHub 커밋 작성자 조회 (실제 GitHub는 부르지 않는다, MockRestServiceServer). */
class GitHubAuthorFetcherTest {

    private static final String BASE = "https://api.github.test";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-21T10:00:00Z"));
    private final GitHubAuthorFetcher fetcher =
            new GitHubAuthorFetcher(builder, props(), clock, false);

    private static FetchProperties props() {
        return props(null);
    }

    private static FetchProperties props(String githubToken) {
        return new FetchProperties(
                BASE,
                "https://gitlab.test/api/v4",
                List.of("api.github.test"),
                githubToken,
                DataSize.ofMegabytes(200),
                Duration.ofSeconds(5),
                Duration.ofSeconds(60),
                3,
                Duration.ofSeconds(5));
    }

    @Test
    void AC92_파일마다_작성자_아이디별_커밋_수를_많은_순으로_센다() {
        server.expect(
                        requestTo(
                                BASE
                                        + "/repos/demo/app/commits?path=src%2Fa%2FA.java&per_page=100"))
                .andExpect(header("Accept", "application/vnd.github+json"))
                .andExpect(headerDoesNotExist("Authorization"))
                .andRespond(
                        withSuccess(
                                "[{\"author\":{\"login\":\"kim\"}},{\"author\":{\"login\":\"lee\"}},"
                                    + "{\"author\":{\"login\":\"lee\"}},{\"author\":null},{\"commit\":{}}]",
                                MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/repos/demo/app/commits?path=B.vue&per_page=100"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        Map<String, Map<String, Integer>> result =
                fetcher.fetch("demo/app", List.of("src/a/A.java", "B.vue"));

        assertThat(result.get("src/a/A.java"))
                .containsExactly(Map.entry("lee", 2), Map.entry("kim", 1));
        assertThat(result.get("B.vue")).isEmpty();
        server.verify();
    }

    @Test
    void AC94_GitHub_오류나_형식이_틀리면_실패한다() {
        server.expect(requestTo(BASE + "/repos/demo/app/commits?path=A&per_page=100"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> fetcher.fetch("demo/app", List.of("A")))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class);

        server.reset();
        server.expect(requestTo(BASE + "/repos/demo/app/commits?path=A&per_page=100"))
                .andRespond(withSuccess("{\"message\":\"x\"}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> fetcher.fetch("demo/app", List.of("A")))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class)
                .hasMessageNotContaining(BASE);
    }

    @Test
    void AC94_지난_1시간_호출이_60회를_넘으면_부르기_전에_실패하고_1시간_뒤_다시_열린다() {
        fetcher.reserve(GitHubAuthorFetcher.HOURLY_LIMIT - 1);
        assertThatThrownBy(() -> fetcher.fetch("demo/app", List.of("A", "B")))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class)
                .hasMessageContaining("60");
        server.verify(); // 한 번도 부르지 않았다

        clock.advance(Duration.ofMinutes(59));
        assertThatThrownBy(() -> fetcher.reserve(2))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class);
        clock.advance(Duration.ofMinutes(1));
        fetcher.reserve(GitHubAuthorFetcher.HOURLY_LIMIT);
    }

    @Test
    void AC94_첫_파일에서_실패하면_부르지_않은_몫은_한도에_세지_않는다() {
        server.expect(requestTo(BASE + "/repos/demo/app/commits?path=A&per_page=100"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> fetcher.fetch("demo/app", List.of("A", "B", "C")))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class);

        // 3회를 미리 셌지만 실제로 부른 것은 1회다 → 59회가 남는다
        fetcher.reserve(GitHubAuthorFetcher.HOURLY_LIMIT - 1);
        assertThatThrownBy(() -> fetcher.reserve(1))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class);
    }

    @Test
    void AC94_몇_파일을_받은_뒤_실패하면_받은_파일까지만_돌려주고_나머지_몫을_돌려준다() {
        server.expect(requestTo(BASE + "/repos/demo/app/commits?path=A&per_page=100"))
                .andRespond(
                        withSuccess(
                                "[{\"author\":{\"login\":\"kim\"}}]", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/repos/demo/app/commits?path=B&per_page=100"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        Map<String, Map<String, Integer>> result =
                fetcher.fetch("demo/app", List.of("A", "B", "C", "D"));

        assertThat(result).containsOnlyKeys("A");
        assertThat(result.get("A")).containsExactly(Map.entry("kim", 1));
        server.verify(); // C·D는 부르지 않았다
        // 부른 것은 A·B 2회 → 58회가 남는다
        fetcher.reserve(GitHubAuthorFetcher.HOURLY_LIMIT - 2);
        assertThatThrownBy(() -> fetcher.reserve(1))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class);
    }

    // ── 서버에 GitHub 토큰이 있을 때 (강사 리뷰 10번) ──

    private static final String TOKEN = "test-github-token-SECRET";

    private GitHubAuthorFetcher withToken() {
        return new GitHubAuthorFetcher(builder, props(TOKEN), clock, false);
    }

    private void expectRepo(String json) {
        server.expect(requestTo(BASE + "/repos/demo/app"))
                .andExpect(header("Authorization", "Bearer " + TOKEN))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"visibility\":\"public\",\"private\":false}", "{\"private\":false}"})
    void 토큰이_있으면_공개_저장소인지_확인한_뒤_토큰을_붙여_커밋을_부른다(String repo) {
        expectRepo(repo);
        server.expect(requestTo(BASE + "/repos/demo/app/commits?path=A&per_page=100"))
                .andExpect(header("Authorization", "Bearer " + TOKEN))
                .andRespond(
                        withSuccess(
                                "[{\"author\":{\"login\":\"kim\"}}]", MediaType.APPLICATION_JSON));

        assertThat(withToken().fetch("demo/app", List.of("A")))
                .containsExactly(Map.entry("A", Map.of("kim", 1)));
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"visibility\":\"private\",\"private\":true}",
                "{\"visibility\":\"internal\",\"private\":false}",
                "{\"private\":true}",
                "{}",
                "not json"
            })
    void 토큰이_있어도_공개_저장소가_아니면_커밋을_부르지_않고_실패한다(String repo) {
        expectRepo(repo);
        GitHubAuthorFetcher fetcher = withToken();

        // 커밋 주소는 기대에 없으므로 부르면 MockRestServiceServer가 AssertionError를 낸다
        assertThatThrownBy(() -> fetcher.fetch("demo/app", List.of("A", "B")))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class)
                .hasMessageNotContaining(TOKEN);
        server.verify();

        // 3회(공개 확인 + 파일 2)를 미리 셌지만 부른 것은 공개 확인 1회다
        fetcher.reserve(GitHubAuthorFetcher.TOKEN_HOURLY_LIMIT - 1);
        assertThatThrownBy(() -> fetcher.reserve(1))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class);
    }

    @Test
    void 토큰이_있으면_시간당_한도가_60회가_아니라_토큰_몫이고_공개_확인도_센다() {
        GitHubAuthorFetcher fetcher = withToken();
        // 파일 1개 = 공개 확인 1 + 커밋 1. 1회만 남으면 부르기 전에 실패한다
        fetcher.reserve(GitHubAuthorFetcher.TOKEN_HOURLY_LIMIT - 1);

        assertThatThrownBy(() -> fetcher.fetch("demo/app", List.of("A")))
                .isInstanceOf(GitHubAuthorFetcher.AuthorFetchException.class)
                .hasMessageContaining(String.valueOf(GitHubAuthorFetcher.TOKEN_HOURLY_LIMIT));
        server.verify(); // 한 번도 부르지 않았다
    }

    /** 앞으로만 가는 테스트 시계. */
    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
