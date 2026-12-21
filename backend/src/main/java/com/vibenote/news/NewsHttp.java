package com.vibenote.news;

import java.net.SocketTimeoutException;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** 뉴스 출처 GET. 본문은 상한까지만 읽고, 실패는 사유 종류만 담은 {@link NewsFetchException}으로 바꾼다. */
final class NewsHttp {

    /** 피드 하나의 본문 상한 (기술블로그 피드는 본문 전체를 싣기도 한다). */
    static final int MAX_BYTES = 5 * 1024 * 1024;

    private NewsHttp() {}

    /** {@code withTimeout}이 false면 빌더의 요청 팩토리를 그대로 쓴다 (MockRestServiceServer 테스트). */
    static RestClient client(
            RestClient.Builder builder, NewsProperties props, boolean withTimeout) {
        RestClient.Builder b =
                builder.clone()
                        .defaultHeader(
                                HttpHeaders.USER_AGENT, "Mozilla/5.0 (compatible; feed-reader)");
        if (withTimeout) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(props.timeout());
            factory.setReadTimeout(props.timeout());
            b.requestFactory(factory);
        }
        return b.build();
    }

    static byte[] get(RestClient client, URI uri, String accept) {
        try {
            return client.get()
                    .uri(uri)
                    .header(HttpHeaders.ACCEPT, accept)
                    .exchange(
                            (request, response) -> {
                                if (response.getStatusCode().isError()) {
                                    throw new NewsFetchException(
                                            "HTTP " + response.getStatusCode().value());
                                }
                                byte[] body = response.getBody().readNBytes(MAX_BYTES + 1);
                                if (body.length > MAX_BYTES) {
                                    throw new NewsFetchException("TOO_LARGE");
                                }
                                return body;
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
}
