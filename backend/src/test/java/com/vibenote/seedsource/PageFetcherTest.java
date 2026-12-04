package com.vibenote.seedsource;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import com.vibenote.seedsource.PageFetcher.Fetch;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 로컬 HTTP 서버로만 확인한다 (외부 네트워크 없음) */
class PageFetcherTest {

    private HttpServer server;
    private String base;
    private final AtomicInteger pageHits = new AtomicInteger();

    /** 시간 초과를 보지 않는 테스트는 넉넉한 제한을 쓴다. JVM이 막 뜬 첫 요청은 느린 PC·부하에서 500ms를 넘어 열림이 실패한다 (#278). */
    private PageFetcher fetcher;

    /** 시간 초과 테스트 전용. 서버가 1.5초 늦게 답하므로 부하가 있어도 결과가 같다. */
    private PageFetcher impatient;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
                "/page",
                ex -> {
                    pageHits.incrementAndGet();
                    respond(ex, 200, "text/html; charset=utf-8", "<main><p>본문</p></main>");
                });
        server.createContext("/missing", ex -> respond(ex, 404, "text/html", "없음"));
        server.createContext("/json", ex -> respond(ex, 200, "application/json", "{}"));
        server.createContext(
                "/moved",
                ex -> {
                    ex.getResponseHeaders().add("Location", "/page");
                    respond(ex, 301, "text/html", "");
                });
        server.createContext(
                "/away",
                ex -> {
                    ex.getResponseHeaders().add("Location", "https://evil.example/page");
                    respond(ex, 302, "text/html", "");
                });
        server.createContext(
                "/slow",
                ex -> {
                    try {
                        Thread.sleep(1_500);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    respond(ex, 200, "text/html", "<p>늦음</p>");
                });
        server.createContext(
                "/badlocation",
                ex -> {
                    ex.getResponseHeaders().add("Location", "/bad path with space");
                    respond(ex, 302, "text/html", "");
                });
        server.createContext(
                "/ftp",
                ex -> {
                    ex.getResponseHeaders().add("Location", "ftp://127.0.0.1/file");
                    respond(ex, 302, "text/html", "");
                });
        server.createContext("/big", ex -> respond(ex, 200, "text/html", "가".repeat(400)));
        server.createContext(
                "/slowbody",
                ex -> {
                    ex.getResponseHeaders().add("Content-Type", "text/html");
                    ex.sendResponseHeaders(200, 0);
                    try (OutputStream out = ex.getResponseBody()) {
                        out.write("<p>".getBytes(StandardCharsets.UTF_8));
                        out.flush();
                        Thread.sleep(1_500);
                        out.write("늦은 본문</p>".getBytes(StandardCharsets.UTF_8));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } catch (IOException ignored) {
                        // 클라이언트가 먼저 끊으면 쓰기가 실패한다
                    }
                    ex.close();
                });
        server.start();
        base = "http://127.0.0.1:" + server.getAddress().getPort();
        fetcher = new PageFetcher(Set.of("127.0.0.1"), Duration.ofSeconds(5));
        impatient = new PageFetcher(Set.of("127.0.0.1"), Duration.ofMillis(500));
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private static void respond(
            com.sun.net.httpserver.HttpExchange ex, int status, String type, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", type);
        ex.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream out = ex.getResponseBody()) {
                out.write(bytes);
            }
        }
        ex.close();
    }

    @Test
    void AC2_200_HTML이면_열림이다() {
        Fetch f = fetcher.fetch(base + "/page");

        assertThat(f.ok()).isTrue();
        assertThat(f.status()).isEqualTo(200);
        assertThat(f.html()).contains("본문");
        assertThat(f.note()).isNull();
    }

    @Test
    void AC2_허용_호스트_안의_리다이렉트는_따라가_최종_URL을_남긴다() {
        Fetch f = fetcher.fetch(base + "/moved");

        assertThat(f.ok()).isTrue();
        assertThat(f.finalUrl()).isEqualTo(base + "/page");
    }

    @Test
    void AC2_404는_열리지_않음이다() {
        Fetch f = fetcher.fetch(base + "/missing");

        assertThat(f.ok()).isFalse();
        assertThat(f.status()).isEqualTo(404);
        assertThat(f.note()).contains("404");
    }

    @Test
    void AC2_HTML이_아니면_열리지_않음이다() {
        Fetch f = fetcher.fetch(base + "/json");

        assertThat(f.ok()).isFalse();
        assertThat(f.note()).contains("HTML 아님").contains("application/json");
    }

    @Test
    void AC2_허용_밖_호스트로_리다이렉트하면_따라가지_않고_열리지_않음이다() {
        Fetch f = fetcher.fetch(base + "/away");

        assertThat(f.ok()).isFalse();
        assertThat(f.note()).contains("허용 밖 호스트").contains("evil.example");
    }

    @Test
    void AC2_타임아웃이면_열리지_않음이다() {
        Fetch f = impatient.fetch(base + "/slow");

        assertThat(f.ok()).isFalse();
        assertThat(f.note()).contains("타임아웃");
    }

    @Test
    void AC2_허용_밖_호스트는_요청하지_않는다() {
        Fetch f = fetcher.fetch("https://evil.example/x");

        assertThat(f.ok()).isFalse();
        assertThat(f.note()).contains("허용 밖 호스트");
    }

    @Test
    void AC2_조각만_다른_같은_URL은_한_번만_받는다() {
        fetcher.fetch(base + "/page#a");
        Fetch second = fetcher.fetch(base + "/page#b");

        assertThat(second.ok()).isTrue();
        assertThat(pageHits.get()).isEqualTo(1);
    }

    @Test
    void AC2_Location_형식이_잘못되면_열리지_않음이고_예외로_멈추지_않는다() {
        Fetch f = fetcher.fetch(base + "/badlocation");

        assertThat(f.ok()).isFalse();
        assertThat(f.note()).contains("URL 형식 오류");
    }

    @Test
    void AC2_http_https가_아닌_스킴으로는_따라가지_않는다() {
        Fetch f = fetcher.fetch(base + "/ftp");

        assertThat(f.ok()).isFalse();
        assertThat(f.note()).contains("http·https가 아닌 주소").contains("ftp");
    }

    @Test
    void AC2_본문이_상한을_넘으면_열리지_않음이다() {
        PageFetcher small = new PageFetcher(Set.of("127.0.0.1"), Duration.ofSeconds(5), 1_000);

        Fetch f = small.fetch(base + "/big");

        assertThat(f.ok()).isFalse();
        assertThat(f.note()).contains("본문이 너무 큼");
        assertThat(small.fetch(base + "/page").html()).contains("본문");
    }

    @Test
    void AC2_본문을_느리게_보내도_타임아웃으로_끝난다() {
        Fetch f = impatient.fetch(base + "/slowbody");

        assertThat(f.ok()).isFalse();
        assertThat(f.note()).contains("타임아웃");
    }
}
