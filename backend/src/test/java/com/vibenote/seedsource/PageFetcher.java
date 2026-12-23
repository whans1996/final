package com.vibenote.seedsource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
     * @param via 직접 받지 않고 읽은 방법. {@code "saved"} = 403이라 사람이 저장한 페이지를 읽음 (K-3d AC5), 직접 받았으면 null
     */
    record Fetch(boolean ok, int status, String finalUrl, String html, String note, String via) {

        Fetch(boolean ok, int status, String finalUrl, String html, String note) {
            this(ok, status, finalUrl, html, note, null);
        }
    }

    static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    /** 본문 상한. 공식 문서 한 페이지는 이보다 훨씬 작다 (느리게 끝없이 보내는 응답에 메모리를 쓰지 않게) */
    static final int DEFAULT_MAX_BYTES = 5 * 1024 * 1024;

    private static final int MAX_REDIRECTS = 5;
    private static final String USER_AGENT = "VibeNote-seed-source-check/1.0";
    private static final Pattern CHARSET = Pattern.compile("(?i)charset=\"?([\\w.:-]+)");

    private final Set<String> allowedHosts;
    private final Duration timeout;
    private final int maxBytes;
    private final HttpClient client;
    private final Map<String, Fetch> cache = new HashMap<>();

    PageFetcher(Set<String> allowedHosts, Duration timeout) {
        this(allowedHosts, timeout, DEFAULT_MAX_BYTES);
    }

    PageFetcher(Set<String> allowedHosts, Duration timeout, int maxBytes) {
        this.allowedHosts = Set.copyOf(allowedHosts);
        this.timeout = timeout;
        this.maxBytes = maxBytes;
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
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!scheme.equals("https") && !scheme.equals("http")) {
                return new Fetch(false, 0, uri.toString(), null, "http·https가 아닌 주소: " + scheme);
            }
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            if (!allowedHosts.contains(host)) {
                return new Fetch(
                        false,
                        0,
                        uri.toString(),
                        null,
                        (hop == 0 ? "허용 밖 호스트: " : "허용 밖 호스트로 리다이렉트: ") + host);
            }
            HttpResponse<InputStream> res;
            try {
                res =
                        client.send(
                                HttpRequest.newBuilder(uri)
                                        .timeout(timeout)
                                        .header("User-Agent", USER_AGENT)
                                        .header("Accept", "text/html")
                                        .GET()
                                        .build(),
                                HttpResponse.BodyHandlers.ofInputStream());
            } catch (HttpTimeoutException e) {
                return new Fetch(false, 0, uri.toString(), null, "타임아웃(" + seconds(timeout) + ")");
            } catch (IOException e) {
                return new Fetch(
                        false, 0, uri.toString(), null, "연결 실패: " + e.getClass().getSimpleName());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return new Fetch(false, 0, uri.toString(), null, "중단됨");
            } catch (IllegalArgumentException e) {
                return new Fetch(false, 0, uri.toString(), null, "URL 형식 오류");
            }
            int status = res.statusCode();
            String type = res.headers().firstValue("Content-Type").orElse("");
            // 상태·형식을 먼저 본다: 리다이렉트·오류·HTML 아닌 응답의 본문은 읽지 않는다
            if (status != 200 || !type.toLowerCase(Locale.ROOT).contains("html"))
                closeQuietly(res.body());
            if (status >= 300 && status < 400) {
                String location = res.headers().firstValue("Location").orElse(null);
                if (location == null) {
                    return new Fetch(
                            false, status, uri.toString(), null, status + " 리다이렉트에 Location 없음");
                }
                try {
                    uri = URI.create(withoutFragment(uri.resolve(location).toString()));
                } catch (IllegalArgumentException e) {
                    return new Fetch(false, status, uri.toString(), null, "리다이렉트 URL 형식 오류");
                }
                continue;
            }
            if (status != 200) {
                return new Fetch(false, status, uri.toString(), null, "HTTP " + status);
            }
            if (!type.toLowerCase(Locale.ROOT).contains("html")) {
                return new Fetch(false, status, uri.toString(), null, "HTML 아님 (" + type + ")");
            }
            byte[] bytes;
            try {
                bytes = readBody(res.body());
            } catch (TimeoutException e) {
                return new Fetch(
                        false, status, uri.toString(), null, "타임아웃(본문, " + seconds(timeout) + ")");
            } catch (IOException e) {
                return new Fetch(
                        false,
                        status,
                        uri.toString(),
                        null,
                        "연결 실패: " + e.getClass().getSimpleName());
            }
            if (bytes.length > maxBytes) {
                return new Fetch(
                        false, status, uri.toString(), null, "본문이 너무 큼 (" + maxBytes + "바이트 초과)");
            }
            return new Fetch(true, status, uri.toString(), new String(bytes, charset(type)), null);
        }
        return new Fetch(false, 0, uri.toString(), null, "리다이렉트가 " + MAX_REDIRECTS + "번을 넘음");
    }

    /**
     * 본문을 상한(maxBytes+1)까지 읽는다. 요청 타임아웃은 응답 헤더까지만 걸리므로 본문 읽기에도 같은 시간 상한을 둔다 (넘으면 스트림을 닫아 읽기를 끝낸다)
     */
    private byte[] readBody(InputStream in) throws IOException, TimeoutException {
        CompletableFuture<byte[]> read =
                CompletableFuture.supplyAsync(
                        () -> {
                            try {
                                return in.readNBytes(maxBytes + 1);
                            } catch (IOException e) {
                                throw new UncheckedIOException(e);
                            }
                        });
        try {
            return read.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof UncheckedIOException u) throw u.getCause();
            throw new IOException(e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        } finally {
            closeQuietly(in);
        }
    }

    private static void closeQuietly(InputStream in) {
        try {
            in.close();
        } catch (IOException ignored) {
            // 닫기 실패는 결과에 영향이 없다
        }
    }

    private static Charset charset(String contentType) {
        Matcher m = CHARSET.matcher(contentType);
        if (m.find()) {
            try {
                return Charset.forName(m.group(1));
            } catch (IllegalArgumentException e) {
                return StandardCharsets.UTF_8;
            }
        }
        return StandardCharsets.UTF_8;
    }

    private static String seconds(Duration d) {
        return d.toMillis() % 1000 == 0 ? d.toSeconds() + "초" : d.toMillis() + "ms";
    }
}
