package com.vibenote.team;

import com.vibenote.analysis.fetch.FetchProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * GitHub 커밋 작성자 조회 (FR-1h AC92·AC94). 파일마다 {@code GET /repos/{owner}/{repo}/commits?path=}를 한 번 불러
 * 커밋 작성자의 GitHub 아이디별 커밋 수를 센다 (기본 브랜치, 최근 100개). GitHub 한도를 넘지 않게 서버 전체에서 지난 1시간 호출 수를 막고, 모자라면
 * 부르기 전에 실패한다. 실패는 모두 {@link AuthorFetchException}이다.
 *
 * <p>서버에 GitHub 토큰({@link FetchProperties#githubToken()})이 있으면 붙이고 {@value #TOKEN_HOURLY_LIMIT}회,
 * 없으면 {@value #HOURLY_LIMIT}회까지 부른다. 서버 토큰은 비공개 저장소도 읽을 수 있으므로, 토큰을 쓸 때는 커밋을 보기 전에 공개 저장소인지 먼저 확인한다
 * (호출 1회 더).
 *
 * <p>부르지 않은 몫은 한도에 세지 않는다 (첫 파일에서 실패해도 30회가 사라지지 않게). 몇 파일을 받은 뒤 실패하거나 전체 마감을 넘기면 받은 파일까지만 돌려준다
 * (호출자가 저장하고 나머지는 다음에 이어서 받는다).
 */
@Component
public class GitHubAuthorFetcher {

    /** 토큰이 없을 때 서버 전체의 시간당 상한 (GitHub의 익명 한도, IP마다). */
    static final int HOURLY_LIMIT = 60;

    /** 토큰이 있을 때 이 기능이 쓸 몫. 토큰 한도(시간당 5,000회)를 저장소 받기({@code RepositoryArchiveFetcher})와 나눠 쓴다. */
    static final int TOKEN_HOURLY_LIMIT = 2000;

    static final int PER_PAGE = 100;

    /** 한 번 불러오기의 전체 마감 (서블릿 스레드를 오래 잡지 않게). */
    static final Duration TOTAL_DEADLINE = Duration.ofSeconds(40);

    private static final Logger log = LoggerFactory.getLogger(GitHubAuthorFetcher.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Duration WINDOW = Duration.ofHours(1);

    private final RestClient restClient;
    private final String apiBase;
    private final Clock clock;
    private final boolean authenticated;
    private final int hourlyLimit;
    private final Deque<Instant> calls = new ArrayDeque<>();

    @Autowired
    public GitHubAuthorFetcher(RestClient.Builder builder, FetchProperties props, Clock clock) {
        this(builder, props, clock, true);
    }

    /** {@code withTimeout}이 false면 빌더의 요청 팩토리를 그대로 쓴다 (MockRestServiceServer 테스트). */
    GitHubAuthorFetcher(
            RestClient.Builder builder, FetchProperties props, Clock clock, boolean withTimeout) {
        RestClient.Builder b = builder.clone();
        if (withTimeout) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(props.connectTimeout());
            factory.setReadTimeout(props.commitTimeout());
            b.requestFactory(factory);
        }
        this.authenticated = props.hasGithubToken();
        this.hourlyLimit = authenticated ? TOKEN_HOURLY_LIMIT : HOURLY_LIMIT;
        if (authenticated) {
            b.defaultHeader("Authorization", "Bearer " + props.githubToken());
        }
        this.restClient = b.build();
        this.apiBase = props.githubApiBase();
        this.clock = clock;
    }

    /**
     * 파일마다 작성자 아이디 → 커밋 수 (커밋 많은 순). 작성자가 GitHub 계정과 이어지지 않은 커밋은 세지 않는다 (그런 파일은 빈 맵).
     *
     * <p>결과에 없는 경로는 받지 못한 것이다: 한 파일도 받기 전에 실패하면 예외이고, 몇 파일을 받은 뒤 실패하거나 전체 마감을 넘기면 받은 파일까지만 돌려준다.
     *
     * @param repoPath {@code owner/repo}
     */
    public Map<String, Map<String, Integer>> fetch(String repoPath, List<String> paths) {
        if (paths.isEmpty()) return Map.of();
        int planned = paths.size() + (authenticated ? 1 : 0); // 공개 확인 1회
        reserve(planned);
        String[] parts = repoPath.split("/", 2);
        Map<String, Map<String, Integer>> result = new LinkedHashMap<>();
        // 파일마다 읽기 시간 제한이 있어도 30개를 차례로 부르면 요청 하나가 오래 걸린다. 전체 마감을 넘기면 멈춘다
        long deadline = System.nanoTime() + TOTAL_DEADLINE.toNanos();
        int called = 0;
        try {
            if (authenticated) {
                called++;
                requirePublic(parts[0], parts[1]);
            }
            for (String path : paths) {
                if (System.nanoTime() > deadline) {
                    log.warn("GitHub 커밋 작성자 조회 전체 마감 {}초를 넘김", TOTAL_DEADLINE.toSeconds());
                    break;
                }
                called++;
                try {
                    result.put(path, authorsOf(parts[0], parts[1], path));
                } catch (AuthorFetchException e) {
                    if (result.isEmpty()) throw e;
                    break; // 받은 파일까지만
                }
            }
            return result;
        } finally {
            release(planned - called);
        }
    }

    /** 지난 1시간 호출 수에 {@code count}를 더해 한도를 넘으면 실패한다. 넘지 않으면 미리 센다 (동시 요청이 한도를 함께 넘지 않게). */
    synchronized void reserve(int count) {
        Instant now = clock.instant();
        while (!calls.isEmpty() && !calls.peekFirst().isAfter(now.minus(WINDOW))) {
            calls.pollFirst();
        }
        if (calls.size() + count > hourlyLimit) {
            throw new AuthorFetchException(
                    "시간당 호출 한도 " + hourlyLimit + "회 (남은 " + (hourlyLimit - calls.size()) + "회)");
        }
        for (int i = 0; i < count; i++) {
            calls.addLast(now);
        }
    }

    /** 미리 센 것 가운데 부르지 않은 몫을 돌려준다. */
    synchronized void release(int count) {
        for (int i = 0; i < count && !calls.isEmpty(); i++) {
            calls.pollLast();
        }
    }

    /**
     * 공개 저장소가 아니면 실패한다. 판정은 {@code RepositoryArchiveFetcher}와 같다: {@code visibility}가 {@code
     * public}이거나, 그 필드가 없으면 {@code private: false}일 때만 공개다.
     */
    private void requirePublic(String owner, String repo) {
        JsonNode root;
        try {
            root = JSON.readTree(get(owner, repo, "/repos/{owner}/{repo}", owner, repo));
        } catch (JacksonException e) {
            throw new AuthorFetchException("GitHub 응답 형식");
        }
        JsonNode visibility = root.path("visibility");
        JsonNode isPrivate = root.path("private");
        boolean open =
                visibility.isMissingNode()
                        ? isPrivate.isBoolean() && !isPrivate.booleanValue()
                        : visibility.isString() && "public".equals(visibility.asString());
        if (!open) {
            throw new AuthorFetchException("공개 저장소가 아님");
        }
    }

    /** GitHub API를 한 번 부른다. 본문이 없으면 빈 문자열. */
    private String get(String owner, String repo, String uri, Object... variables) {
        try {
            String body =
                    restClient
                            .get()
                            .uri(apiBase + uri, variables)
                            .header("Accept", "application/vnd.github+json")
                            .header("X-GitHub-Api-Version", "2022-11-28")
                            .retrieve()
                            .body(String.class);
            return body == null ? "" : body;
        } catch (RestClientException e) {
            log.warn("GitHub 커밋 작성자 조회 실패: {}/{} {}", owner, repo, e.getClass().getSimpleName());
            throw new AuthorFetchException("GitHub 호출 실패");
        }
    }

    private Map<String, Integer> authorsOf(String owner, String repo, String path) {
        String body =
                get(
                        owner,
                        repo,
                        "/repos/{owner}/{repo}/commits?path={path}&per_page={n}",
                        owner,
                        repo,
                        path,
                        PER_PAGE);
        Map<String, Integer> counts = new LinkedHashMap<>();
        try {
            JsonNode root = JSON.readTree(body.isEmpty() ? "[]" : body);
            if (!root.isArray()) throw new AuthorFetchException("GitHub 응답 형식");
            for (JsonNode commit : root) {
                JsonNode login = commit.path("author").path("login");
                if (login.isString() && !login.asString().isBlank()) {
                    counts.merge(login.asString(), 1, Integer::sum);
                }
            }
        } catch (JacksonException e) {
            throw new AuthorFetchException("GitHub 응답 형식");
        }
        Map<String, Integer> sorted = new LinkedHashMap<>();
        counts.entrySet().stream()
                .sorted(
                        Map.Entry.<String, Integer>comparingByValue()
                                .reversed()
                                .thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }

    /** 한도·HTTP·형식 실패. 메시지에 주소·키를 담지 않는다. */
    public static class AuthorFetchException extends RuntimeException {
        public AuthorFetchException(String message) {
            super(message);
        }
    }
}
