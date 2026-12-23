package com.vibenote.seedsource;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.vibenote.llm.LiveLlmClients;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmProperties;
import com.vibenote.seedsource.SourceCheckJob.Options;
import com.vibenote.seedsource.SourceCheckJob.Summary;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.StandardEnvironment;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 시드 카드 출처 대조 수동 러너 (K-3b AC9). 실제 공식 문서를 받고 GMS 크레딧(또는 Gemini 요금)을 쓰므로 {@code test}에서 빠지고 사람이 요청할
 * 때만 돈다.
 *
 * <pre>
 * LLM_PROVIDER=gms ./gradlew seedSource [-Pcard=&lt;slug|category/slug&gt;] [-Pcategory=&lt;c&gt;] [-Pcards=a/b,c/d]
 *     [-Plimit=N] [-Pforce] [-Pjudge=gms|gemini|none] [-PpauseMs=1000]
 * </pre>
 *
 * {@code -Pjudge=gemini}(K-3d만, 결정로그 12-03)는 {@code GEMINI_API_KEY}·{@code llm.gemini.model}로 판정하고
 * 전체 실행을 막는다. 결과는 {@code data/seed/source-check.json}(커밋), 판정에 쓴 단락은 {@code
 * .harness/seed-source/pages/}(커밋 안 함). reference가 403이면 사람이 저장한 {@code
 * .harness/seed-source/saved/<host>/<경로>}를 읽는다 (K-3d AC5, 커밋 안 함). 키는 앱과 같이 {@code
 * ~/.vibenote/.env}에서 읽고 출력하지 않는다.
 */
@Tag("seed-source")
class SeedSourceRunner {

    private static final Path ROOT = Path.of("..").toAbsolutePath().normalize();

    @Test
    void 출처_대조() throws Exception {
        SeedSourceSettings s = SeedSourceSettings.from(k -> System.getProperty("seedSource." + k));
        LlmClient llm = null;
        String model = null;
        LlmProperties.Gms gms = null;
        if ("gemini".equals(s.judgeWith())) {
            LlmProperties props = binder().bindOrCreate("llm", LlmProperties.class);
            String key = props.gemini().apiKey();
            assumeTrue(key != null && !key.isBlank(), "GEMINI_API_KEY가 없어 건너뜀");
            llm = LiveLlmClients.gemini(props.gemini());
            model = props.gemini().model();
            System.out.println("판정 모델: " + model + " (Gemini, K-3d)");
        } else if (s.judge()) {
            LlmProperties props = binder().bindOrCreate("llm", LlmProperties.class);
            s.requireProvider(props.provider());
            Optional<LlmClient> client = LiveLlmClients.single(props);
            assumeTrue(client.isPresent(), "GMS_API_KEY가 없어 건너뜀");
            llm = client.get();
            model = props.gms().stageModels().getOrDefault("seed_source", props.gms().model());
            System.out.println("판정 모델: " + model + " (GMS)");
            gms = props.gms();
            System.out.println("GMS key-info(전)=" + keyInfo(gms));
        }

        List<SeedCard> cards = s.select(SeedCard.readAll(ROOT.resolve("data/seed/concepts")));
        assumeTrue(!cards.isEmpty(), "고른 카드가 없음");
        PageFetcher fetcher = new PageFetcher(allowedHosts(), PageFetcher.DEFAULT_TIMEOUT);
        SavedPages saved =
                new SavedPages(ROOT.resolve(".harness/seed-source/saved"), fetcher::fetch);
        SourceCheckJob job =
                new SourceCheckJob(
                        saved::fetch,
                        llm,
                        ROOT.resolve("data/seed/source-check.json"),
                        ROOT.resolve(".harness/seed-source/pages"),
                        System.out::println);
        Summary r =
                job.run(
                        cards,
                        new Options(
                                s.judge(),
                                s.force(),
                                s.limit(),
                                s.pauseMs(),
                                model,
                                LocalDate.now(ZoneId.of("Asia/Seoul")).toString(),
                                s.isFullRun()));
        System.out.printf(
                "%n출처 대조: 카드 %d장 · 판정 %d · 그대로 %d · limit로 건너뜀 %d · 열리지 않음 %d · 판정 실패 %d · 플래그 %d ·"
                    + " 호출 %d회 · 입력 %,d / 출력 %,d 토큰%n결과: data/seed/source-check.json · 보고서: node"
                    + " scripts/seed-check.mjs%n",
                cards.size(),
                r.judged(),
                r.kept(),
                r.skippedByLimit(),
                r.openFailed(),
                r.failed(),
                r.flagged(),
                r.calls(),
                r.inputTokens(),
                r.outputTokens());
        if (gms != null) System.out.println("GMS key-info(후)=" + keyInfo(gms));
    }

    /** 잔여 크레딧 (LlmLiveTest와 같은 방식). 키 값은 출력하지 않는다. 실패해도 실행을 멈추지 않는다 */
    private static String keyInfo(LlmProperties.Gms gms) {
        try {
            HttpClient client =
                    HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            HttpRequest req =
                    HttpRequest.newBuilder(
                                    URI.create(
                                            gms.baseUrl()
                                                    .replaceFirst(
                                                            "/gmsapi/.*$", "/gmsapi/key-info")))
                            .timeout(Duration.ofSeconds(10))
                            .header("Authorization", "Bearer " + gms.apiKey())
                            .GET()
                            .build();
            return client.send(req, HttpResponse.BodyHandlers.ofString()).body();
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return "조회 실패 " + e.getClass().getSimpleName();
        }
    }

    /** {@code data/datasets.json} DS-01 출처의 호스트 (K-3a AC4 형식 검사와 같은 목록) */
    static Set<String> allowedHosts() {
        JsonNode datasets =
                JsonMapper.builder().build().readTree(ROOT.resolve("data/datasets.json").toFile());
        Set<String> hosts = new HashSet<>();
        for (JsonNode d : datasets.isArray() ? datasets : datasets.path("datasets")) {
            if (!"DS-01".equals(d.path("id").asString(""))) continue;
            for (JsonNode src : d.path("sources")) {
                hosts.add(
                        URI.create(src.path("url").asString()).getHost().toLowerCase(Locale.ROOT));
            }
        }
        if (hosts.isEmpty()) throw new IllegalStateException("datasets.json에서 DS-01 출처를 찾지 못했습니다");
        return hosts;
    }

    private static Binder binder() {
        StandardEnvironment environment = new StandardEnvironment();
        ConfigDataEnvironmentPostProcessor.applyTo(environment);
        return Binder.get(environment);
    }
}
