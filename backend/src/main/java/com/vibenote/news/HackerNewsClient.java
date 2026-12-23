package com.vibenote.news;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Hacker News 공개 API 읽기 (DS-12, FR-1f AC74). topstories 앞 {@code hackerNewsTop}개 가운데 외부 링크가 있는 글의
 * 제목·링크·발행 시각만 꺼낸다. 본문·댓글은 받지 않는다.
 */
@Component
public class HackerNewsClient {

    private static final Logger log = LoggerFactory.getLogger(HackerNewsClient.class);
    private static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final String ACCEPT = "application/json";

    private final RestClient restClient;
    private final NewsProperties props;
    private final Clock clock;

    @Autowired
    public HackerNewsClient(RestClient.Builder builder, NewsProperties props, Clock clock) {
        this(builder, props, clock, true);
    }

    HackerNewsClient(
            RestClient.Builder builder, NewsProperties props, Clock clock, boolean withTimeout) {
        this.restClient = NewsHttp.client(builder, props, withTimeout);
        this.props = props;
        this.clock = clock;
    }

    /**
     * @throws NewsFetchException 목록을 받지 못함 (글 하나를 못 받은 것은 건너뛴다)
     */
    public List<FetchedNews> top() {
        if (props.hackerNewsUrl() == null || props.hackerNewsUrl().isBlank()) {
            return List.of();
        }
        JsonNode ids = json(URI.create(props.hackerNewsUrl() + "/v0/topstories.json"));
        if (!ids.isArray()) {
            throw new NewsFetchException("FORMAT");
        }
        List<FetchedNews> out = new ArrayList<>();
        int skipped = 0;
        for (int i = 0; i < ids.size() && i < props.hackerNewsTop(); i++) {
            if (!ids.get(i).isIntegralNumber()) {
                continue;
            }
            try {
                FetchedNews item = item(ids.get(i).asLong());
                if (item != null) {
                    out.add(item);
                }
            } catch (NewsFetchException e) {
                skipped++;
            }
        }
        if (skipped > 0) {
            log.warn("Hacker News 글 {}개를 받지 못해 건너뛰었다", skipped);
        }
        return out;
    }

    private FetchedNews item(long id) {
        JsonNode node = json(URI.create(props.hackerNewsUrl() + "/v0/item/" + id + ".json"));
        if (!node.isObject()
                || !"story".equals(node.path("type").asString(""))
                || node.path("dead").asBoolean(false)
                || node.path("deleted").asBoolean(false)) {
            return null;
        }
        String url = NewsText.url(node.path("url").asString(null));
        String title = NewsText.title(node.path("title").asString(null));
        if (url == null || title == null) {
            return null;
        }
        JsonNode time = node.get("time");
        return new FetchedNews(
                NewsProperties.HACKER_NEWS,
                url,
                title,
                null,
                time != null && time.isIntegralNumber()
                        ? NewsText.time(Instant.ofEpochSecond(time.asLong()), clock)
                        : null);
    }

    private JsonNode json(URI uri) {
        byte[] body = NewsHttp.get(restClient, uri, ACCEPT);
        try {
            return JSON.readTree(body);
        } catch (JacksonException e) {
            throw new NewsFetchException("FORMAT");
        }
    }
}
