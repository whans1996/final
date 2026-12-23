package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.sun.net.httpserver.HttpServer;
import com.vibenote.common.Level;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Spring AI {@code OpenAiChatModel} 기반 GMS 클라이언트 (WP-15 AC2·AC3). SDK가 okhttp라 {@code
 * MockRestServiceServer}를 못 쓰므로 JDK 내장 HTTP 서버를 가짜 GMS로 띄워 요청 본문·헤더·요청 수를 본다.
 */
class SpringAiGmsLlmClientTest {

    static final String KEY = "test-gms-key-SECRET";
    static final String PROMPT = "PROMPT-BODY-SECRET 이 코드를 설명하고 JSON으로 답하라";
    static final LlmSchemas SCHEMAS = LlmSchemas.load();
    static final JsonMapper JSON = JsonMapper.builder().build();

    HttpServer server;
    final List<Recorded> requests = new CopyOnWriteArrayList<>();
    volatile int status = 200;
    volatile String body;
    volatile long delayMillis;
    volatile String retryAfter;

    record Recorded(String path, String authorization, JsonNode body) {}

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
                "/",
                exchange -> {
                    byte[] in = exchange.getRequestBody().readAllBytes();
                    requests.add(
                            new Recorded(
                                    exchange.getRequestURI().getPath(),
                                    exchange.getRequestHeaders().getFirst("Authorization"),
                                    JSON.readTree(new String(in, StandardCharsets.UTF_8))));
                    if (delayMillis > 0) {
                        try {
                            Thread.sleep(delayMillis);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }
                    byte[] out = body.getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    if (retryAfter != null) {
                        exchange.getResponseHeaders().add("Retry-After", retryAfter);
                    }
                    try {
                        exchange.sendResponseHeaders(status, out.length);
                        try (OutputStream os = exchange.getResponseBody()) {
                            os.write(out);
                        }
                    } catch (IOException ignored) {
                        // 시간 초과로 클라이언트가 먼저 끊었다
                    }
                });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    SpringAiGmsLlmClient client(Map<String, String> stageModels, Duration timeout) {
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
        return new SpringAiGmsLlmClient(
                new LlmProperties.Gms(KEY, baseUrl, "model-a", stageModels, timeout), SCHEMAS);
    }

    SpringAiGmsLlmClient client(Map<String, String> stageModels) {
        return client(stageModels, Duration.ofSeconds(5));
    }

    /** openai-java가 요구하는 필드(id·object·created·model·choices)를 갖춘 응답. */
    static String completion(String model, String message, String finishReason) {
        return """
        {"id":"chatcmpl-1","object":"chat.completion","created":1765400000,"model":"%s",
         "choices":[{"index":0,"message":%s,"finish_reason":"%s","logprobs":null}],
         "usage":{"prompt_tokens":12,"completion_tokens":34,"total_tokens":46}}
        """
                .formatted(model, message, finishReason);
    }

    static String content(String text) {
        return "{\"role\":\"assistant\",\"content\":"
                + JSON.writeValueAsString(text)
                + ",\"refusal\":null}";
    }

    @Test
    void AC4_O1c_공급자_이름을_받으면_예외_접두어에_쓴다() {
        status = 429;
        body = "{\"error\":{\"message\":\"rate limited\",\"type\":\"requests\"}}";
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
        SpringAiGmsLlmClient openai =
                new SpringAiGmsLlmClient(
                        "OpenAI",
                        new LlmProperties.Gms(
                                KEY, baseUrl, "gpt-test", Map.of(), Duration.ofSeconds(5)),
                        SCHEMAS);

        assertThatThrownBy(
                        () ->
                                openai.complete(
                                        new LlmRequest(LlmStage.OVERVIEW, Level.JUNIOR, PROMPT)))
                .isInstanceOf(LlmUnavailableException.class)
                .hasMessage("OpenAI 429");
        assertThat(requests).hasSize(1);
    }

    @Test
    void AC2_단계_스키마를_strict로_보내고_응답을_LlmResponse로_바꾼다() {
        body = completion("model-a-2026-01-01", content("{\"summary\":\"요약\"}"), "stop");

        LlmResponse response =
                client(Map.of())
                        .complete(new LlmRequest(LlmStage.OVERVIEW, Level.BEGINNER, PROMPT));

        assertThat(response)
                .isEqualTo(new LlmResponse("{\"summary\":\"요약\"}", "model-a-2026-01-01", 12, 34));
        assertThat(requests).hasSize(1);
        Recorded sent = requests.getFirst();
        assertThat(sent.path()).isEqualTo("/v1/chat/completions");
        assertThat(sent.authorization()).isEqualTo("Bearer " + KEY);
        JsonNode req = sent.body();
        assertThat(req.path("model").asString()).isEqualTo("model-a");
        assertThat(req.path("messages")).hasSize(1);
        assertThat(req.path("messages").path(0).path("role").asString()).isEqualTo("user");
        assertThat(req.path("messages").path(0).path("content").asString()).isEqualTo(PROMPT);
        JsonNode format = req.path("response_format");
        assertThat(format.path("type").asString()).isEqualTo("json_schema");
        assertThat(format.path("json_schema").path("strict").asBoolean()).isTrue();
        // 스키마 이름은 Spring AI가 "json_schema"로 고정한다 (GmsLlmClient는 단계 키). 형식 강제에는 영향이 없다
        assertThat(format.path("json_schema").path("name").asString()).isEqualTo("json_schema");
        assertThat(format.path("json_schema").path("schema"))
                .isEqualTo(SCHEMAS.of(LlmStage.OVERVIEW));
        assertThat(req.has("temperature")).isFalse();
        assertThat(req.has("max_tokens")).isFalse();
        assertThat(req.has("stream")).isFalse();
    }

    @Test
    void AC2_단계별_모델이_있으면_그_모델로_보내고_없으면_기본_모델이다() {
        body = completion("served", content("{}"), "stop");
        SpringAiGmsLlmClient client = client(Map.of("qa", "model-b"));

        client.complete(new LlmRequest(LlmStage.QA, Level.JUNIOR, PROMPT));
        client.complete(new LlmRequest(LlmStage.FILE, Level.JUNIOR, PROMPT));

        assertThat(requests.get(0).body().path("model").asString()).isEqualTo("model-b");
        assertThat(
                        requests.get(0)
                                .body()
                                .path("response_format")
                                .path("json_schema")
                                .path("schema"))
                .isEqualTo(SCHEMAS.of(LlmStage.QA));
        assertThat(requests.get(1).body().path("model").asString()).isEqualTo("model-a");
        assertThat(client.modelFor(LlmStage.QA)).isEqualTo("model-b");
        assertThat(client.modelFor(LlmStage.FILE)).isEqualTo("model-a");
    }

    @Test
    void AC2_응답에_model이_비어_있으면_보낸_모델을_쓴다() {
        body = completion("", content("{}"), "stop");

        LlmResponse response =
                client(Map.of()).complete(new LlmRequest(LlmStage.FILE, Level.JUNIOR, PROMPT));

        assertThat(response.model()).isEqualTo("model-a");
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 429, 500, 503})
    void AC3_오류_상태는_재시도_없이_LlmUnavailableException이고_키와_프롬프트가_없다(int code) {
        status = code;
        body = "{\"error\":{\"message\":\"echo " + PROMPT + KEY + "\",\"type\":\"x\"}}";

        assertThatThrownBy(
                        () ->
                                client(Map.of())
                                        .complete(
                                                new LlmRequest(
                                                        LlmStage.CONCEPT, Level.SENIOR, PROMPT)))
                .isInstanceOf(LlmUnavailableException.class)
                .hasMessage("GMS " + code)
                .hasNoCause();
        assertThat(requests).hasSize(1);
    }

    /** 강사 리뷰 18번: 공급자가 알려 준 대기 시간을 LlmCallGate까지 넘긴다 (AX-1 AC16). null 자리에는 헤더 없음을 뜻하는 빈 칸을 쓴다. */
    @ParameterizedTest(name = "Retry-After=[{0}]")
    @CsvSource({"7, 7", ", ", "'Wed, 23 Dec 2026 10:00:00 GMT', "})
    void AX1_AC16_429의_Retry_After_초를_넘기고_없거나_날짜면_null이다(String header, Long seconds) {
        status = 429;
        retryAfter = header;
        body = "{\"error\":{\"message\":\"rate limited\",\"type\":\"requests\"}}";

        LlmUnavailableException e =
                catchThrowableOfType(
                        LlmUnavailableException.class,
                        () ->
                                client(Map.of())
                                        .complete(
                                                new LlmRequest(
                                                        LlmStage.FILE, Level.JUNIOR, PROMPT)));

        assertThat(e.isRateLimited()).isTrue();
        assertThat(e.retryAfter()).isEqualTo(seconds == null ? null : Duration.ofSeconds(seconds));
        assertThat(requests).hasSize(1);
    }

    @Test
    void AC3_시간_초과는_재시도_없이_LlmUnavailableException이다() {
        body = completion("model-a", content("{}"), "stop");
        delayMillis = 2_000;

        assertThatThrownBy(
                        () ->
                                client(Map.of(), Duration.ofMillis(300))
                                        .complete(
                                                new LlmRequest(
                                                        LlmStage.CONCEPT, Level.SENIOR, PROMPT)))
                .isInstanceOf(LlmUnavailableException.class)
                .hasNoCause()
                .satisfies(
                        e ->
                                assertThat(e.getMessage())
                                        .startsWith("GMS ")
                                        .doesNotContain(KEY)
                                        .doesNotContain("127.0.0.1"));
        assertThat(requests).hasSize(1);
    }

    static Stream<Arguments> unusableBodies() {
        return Stream.of(
                Arguments.of(
                        "choices 없음",
                        """
                        {"id":"c","object":"chat.completion","created":1,"model":"m","choices":[]}
                        """,
                        "GMS 응답 형식 오류"),
                Arguments.of(
                        "거부",
                        completion(
                                "m",
                                "{\"role\":\"assistant\",\"content\":null,\"refusal\":"
                                        + JSON.writeValueAsString("I can't help with " + PROMPT)
                                        + "}",
                                "stop"),
                        "GMS 응답 거부"),
                Arguments.of("잘림", completion("m", content("{\"summ"), "length"), "GMS 응답 잘림"),
                Arguments.of(
                        "content 없음",
                        completion("m", "{\"role\":\"assistant\",\"refusal\":null}", "stop"),
                        "GMS 응답 형식 오류"),
                Arguments.of("빈 content", completion("m", content(""), "stop"), "GMS 응답 형식 오류"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unusableBodies")
    void AC3_쓸_수_없는_응답은_LlmUnavailableException이고_프롬프트가_없다(
            String name, String response, String message) {
        body = response;

        assertThatThrownBy(
                        () ->
                                client(Map.of())
                                        .complete(
                                                new LlmRequest(
                                                        LlmStage.OVERVIEW, Level.SENIOR, PROMPT)))
                .isInstanceOf(LlmUnavailableException.class)
                .hasMessage(message)
                .hasNoCause();
        assertThat(requests).hasSize(1);
    }
}
