package com.vibenote.seedsource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 카드 reference 페이지를 받는다 (K-3b AC2). 리다이렉트는 직접 따라가며 홉마다 호스트가 허용 목록(DS-01 출처) 안인지 본다. 200·HTML이면
 * 열림이다. 같은 URL(조각 제외)은 한 번만 받는다.
 */
final class PageFetcher {

    /**
     * @param ok 열림
     * @param status 마지막 응답 상태 (요청 전에 막혔거나 연결 실패면 0)
     * @param finalUrl 리다이렉트를 따라간 마지막 URL (조각 제외)
     * @param html 열렸을 때 본문
     * @param note 열리지 않은 이유 (열렸으면 null)
     */
    record Fetch(boolean ok, int status, String finalUrl, String html, String note) {}

    static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);
    private static final int MAX_REDIRECTS = 5;
    private static final String USER_AGENT = "VibeNote-seed-source-check/1.0";

    private final Set<String> allowedHosts;
    private final Duration timeout;
    private final HttpClient client;
    private final Map<String, Fetch> cache = new HashMap<>();

    PageFetcher(Set<String> allowedHosts, Duration timeout) {
        this.allowedHosts = Set.copyOf(allowedHosts);
        this.timeout = timeout;
        this.client =
                HttpClient.newBuilder()
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .connectTimeout(timeout)
                        .build();
    }

    Fetch fetch(String url) {
        String key = withoutFragment(url);
        return cache.computeIfAbsent(key, this::load);
    }

    static String withoutFragment(String url) {
        int hash = url.indexOf('#');
        return hash < 0 ? url : url.substring(0, hash);
    }

    static String fragment(String url) {
        int hash = url.indexOf('#');
        return hash < 0 || hash == url.length() - 1 ? null : url.substring(hash + 1);
    }

    private Fetch load(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            return new Fetch(false, 0, url, null, "URL 형식 오류");
        }
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            if (!allowedHosts.contains(host)) {
                return new Fetch(
                        false,
                        0,
                        uri.toString(),
                        null,
                        (hop == 0 ? "허용 밖 호스트: " : "허용 밖 호스트로 리다이렉트: ") + host);
            }
            HttpResponse<String> res;
            try {
                res =
                        client.send(
                                HttpRequest.newBuilder(uri)
                                        .timeout(timeout)
                                        .header("User-Agent", USER_AGENT)
                                        .header("Accept", "text/html")
                                        .GET()
                                        .build(),
                                HttpResponse.BodyHandlers.ofString());
            } catch (HttpTimeoutException e) {
                return new Fetch(
                        false,
                        0,
                        uri.toString(),
                        null,
                        "타임아웃("
                                + (timeout.toMillis() % 1000 == 0
                                        ? timeout.toSeconds() + "초"
                                        : timeout.toMillis() + "ms")
                                + ")");
            } catch (IOException e) {
                return new Fetch(
                        false, 0, uri.toString(), null, "연결 실패: " + e.getClass().getSimpleName());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return new Fetch(false, 0, uri.toString(), null, "중단됨");
            }
            int status = res.statusCode();
            if (status >= 300 && status < 400) {
                String location = res.headers().firstValue("Location").orElse(null);
                if (location == null) {
                    return new Fetch(
                            false, status, uri.toString(), null, status + " 리다이렉트에 Location 없음");
                }
                uri = URI.create(withoutFragment(uri.resolve(location).toString()));
                continue;
            }
            if (status != 200) {
                return new Fetch(false, status, uri.toString(), null, "HTTP " + status);
            }
            String type = res.headers().firstValue("Content-Type").orElse("");
            if (!type.toLowerCase(Locale.ROOT).contains("html")) {
                return new Fetch(false, status, uri.toString(), null, "HTML 아님 (" + type + ")");
            }
            return new Fetch(true, status, uri.toString(), res.body(), null);
        }
        return new Fetch(false, 0, uri.toString(), null, "리다이렉트가 " + MAX_REDIRECTS + "번을 넘음");
    }
}
