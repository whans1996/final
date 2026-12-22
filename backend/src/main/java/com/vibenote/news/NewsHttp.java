package com.vibenote.news;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * 뉴스 출처 GET. 본문은 상한까지만 읽고, 실패는 사유 종류만 담은 {@link NewsFetchException}으로 바꾼다. 리다이렉트는 자동으로 따라가지 않고 같은
 * 호스트의 http·https로만 {@link #MAX_REDIRECTS}번까지 따라간다. 본문 읽기 전체 시간도 {@link #MAX_READ}로 자른다 (FR-1f 리뷰).
 */
final class NewsHttp {

    /** 피드 하나의 본문 상한 (기술블로그 피드는 본문 전체를 싣기도 한다). */
    static final int MAX_BYTES = 5 * 1024 * 1024;

    /** 따라갈 리다이렉트 수 (주소 끝 / 추가·http → https 같은 이동만). */
    static final int MAX_REDIRECTS = 3;

    /** 본문을 조금씩 오래 흘려 읽기 시간 제한을 피해도 이 시간이 지나면 멈춘다. */
    static final Duration MAX_READ = Duration.ofSeconds(30);

    private NewsHttp() {}

    /** {@code withTimeout}이 false면 빌더의 요청 팩토리를 그대로 쓴다 (MockRestServiceServer 테스트). */
    static RestClient client(
            RestClient.Builder builder, NewsProperties props, boolean withTimeout) {
        RestClient.Builder b =
                builder.clone()
                        .defaultHeader(
                                HttpHeaders.USER_AGENT, "Mozilla/5.0 (compatible; feed-reader)");
        if (withTimeout) {
            SimpleClientHttpRequestFactory factory =
                    new SimpleClientHttpRequestFactory() {
                        @Override
                        protected void prepareConnection(
                                HttpURLConnection connection, String method) throws IOException {
                            super.prepareConnection(connection, method);
                            connection.setInstanceFollowRedirects(false);
                        }
                    };
            factory.setConnectTimeout(props.timeout());
            factory.setReadTimeout(props.timeout());
            b.requestFactory(factory);
        }
        return b.build();
    }

    static byte[] get(RestClient client, URI uri, String accept) {
        URI current = uri;
        for (int hop = 0; ; hop++) {
            Fetched fetched = fetch(client, current, accept);
            if (fetched.body() != null) {
                return fetched.body();
            }
            if (hop >= MAX_REDIRECTS) {
                throw new NewsFetchException("TOO_MANY_REDIRECTS");
            }
            current = redirectTarget(uri, current, fetched.location());
        }
    }

    /** 리다이렉트 대상. 처음 주소와 같은 호스트의 http·https만 받는다. */
    static URI redirectTarget(URI origin, URI current, String location) {
        if (location == null || location.isBlank()) {
            throw new NewsFetchException("REDIRECT_NO_LOCATION");
        }
        URI next;
        try {
            next = current.resolve(location.strip());
        } catch (IllegalArgumentException e) {
            throw new NewsFetchException("REDIRECT_BAD_LOCATION");
        }
        String scheme = next.getScheme();
        if (!("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                || next.getHost() == null
                || !next.getHost()
                        .equalsIgnoreCase(Objects.requireNonNullElse(origin.getHost(), ""))) {
            throw new NewsFetchException("REDIRECT_OTHER_HOST");
        }
        return next;
    }

    /** 본문이나 리다이렉트 주소 중 하나. */
    private record Fetched(byte[] body, String location) {}

    private static Fetched fetch(RestClient client, URI uri, String accept) {
        try {
            return client.get()
                    .uri(uri)
                    .header(HttpHeaders.ACCEPT, accept)
                    .exchange(
                            (request, response) -> {
                                if (response.getStatusCode().is3xxRedirection()) {
                                    return new Fetched(
                                            null,
                                            response.getHeaders().getFirst(HttpHeaders.LOCATION));
                                }
                                if (response.getStatusCode().isError()) {
                                    throw new NewsFetchException(
                                            "HTTP " + response.getStatusCode().value());
                                }
                                return new Fetched(readCapped(response.getBody()), null);
                            });
        } catch (RestClientResponseException e) {
            throw new NewsFetchException("HTTP " + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new NewsFetchException(
                    e.getCause() instanceof SocketTimeoutException ? "TIMEOUT" : "IO");
        } catch (RestClientException e) {
            throw new NewsFetchException("CLIENT " + e.getClass().getSimpleName());
        }
    }

    /** 상한 크기·전체 시간 안에서만 읽는다. */
    static byte[] readCapped(InputStream in) throws IOException {
        long deadline = System.nanoTime() + MAX_READ.toNanos();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
            if (out.size() > MAX_BYTES) {
                throw new NewsFetchException("TOO_LARGE");
            }
            if (System.nanoTime() > deadline) {
                throw new NewsFetchException("TIMEOUT");
            }
        }
        return out.toByteArray();
    }
}
