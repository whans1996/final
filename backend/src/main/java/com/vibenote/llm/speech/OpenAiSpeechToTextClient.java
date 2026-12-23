package com.vibenote.llm.speech;

import com.vibenote.llm.LlmUnavailableException;
import com.vibenote.llm.LlmUsageLog;
import com.vibenote.llm.LlmUsageLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

/**
 * OpenAI 받아쓰기 ({@code POST /audio/transcriptions}, FR-1e AC59). 키는 {@code Authorization: Bearer}
 * 헤더로만 보낸다. 파일 이름은 사용자 파일 이름 대신 {@code audio.<형식>}으로 보낸다(공급자가 확장자로 형식을 안다). 호출 1회마다 공급자 {@code
 * openai} 사용량 1행을 남기고, 응답의 토큰 수를 적어 서비스 하루 토큰 예산에 센다 (AC66). 정확도를 높이려고 질문·코드 이름을 {@code prompt}로, 긴
 * 녹음을 말이 쉬는 곳에서 나누라고 {@code chunking_strategy=auto}를 함께 보낸다. 모델이 이 둘을 받지 않아 400이면 빼고 한 번 더 부른다. 그
 * 밖의 실패는 재시도 없이 {@link LlmUnavailableException}이다. 키·음성·받아쓴 글을 로그에 남기지 않는다.
 */
public class OpenAiSpeechToTextClient implements SpeechToTextClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiSpeechToTextClient.class);
    private static final String PROVIDER = "OpenAI 받아쓰기";

    private final RestClient restClient;
    private final String model;
    private final String language;
    private final LlmUsageLogMapper usageLogMapper;

    /**
     * @param builder 타임아웃이 설정된 빌더. 테스트는 MockRestServiceServer를 묶은 빌더를 넘긴다
     * @param language ISO-639-1 (예: {@code ko}). 비우면 보내지 않는다
     */
    public OpenAiSpeechToTextClient(
            RestClient.Builder builder,
            String baseUrl,
            String apiKey,
            String model,
            String language,
            LlmUsageLogMapper usageLogMapper) {
        this.restClient =
                builder.baseUrl(baseUrl).defaultHeader("Authorization", "Bearer " + apiKey).build();
        this.model = model;
        this.language = language;
        this.usageLogMapper = usageLogMapper;
    }

    @Override
    public boolean enabled() {
        return true;
    }

    @Override
    public Transcription transcribe(byte[] audio, String format, String hint, long userId) {
        long start = System.nanoTime();
        JsonNode body;
        try {
            try {
                body = call(audio, format, hint, true);
            } catch (HttpClientErrorException.BadRequest e) {
                body = call(audio, format, null, false);
            }
        } catch (RestClientException e) {
            LlmUnavailableException failure = failure(e);
            record(userId, start, 0, 0, false, failure.getMessage());
            throw failure;
        }
        JsonNode usage = body == null ? null : body.get("usage");
        int input = intOf(usage, "input_tokens");
        int output = intOf(usage, "output_tokens");
        JsonNode text = body == null ? null : body.get("text");
        if (text == null || !text.isString()) {
            // 응답은 받았으니(형식만 틀림) 쓴 토큰을 센다. 실패 행이라 하루 한도는 차감하지 않는다 (AC62)
            LlmUnavailableException failure = new LlmUnavailableException(PROVIDER + " 응답 형식 오류");
            record(userId, start, input, output, false, failure.getMessage());
            throw failure;
        }
        record(userId, start, input, output, true, null);
        Double seconds =
                usage != null && usage.has("seconds") && usage.get("seconds").isNumber()
                        ? usage.get("seconds").asDouble()
                        : null;
        return new Transcription(text.asString().strip(), seconds);
    }

    private JsonNode call(byte[] audio, String format, String hint, boolean chunked) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add(
                "file",
                new ByteArrayResource(audio) {
                    @Override
                    public String getFilename() {
                        return "audio." + format;
                    }
                });
        form.add("model", model);
        form.add("response_format", "json");
        if (language != null && !language.isBlank()) {
            form.add("language", language);
        }
        if (hint != null && !hint.isBlank()) {
            form.add("prompt", hint);
        }
        if (chunked) {
            form.add("chunking_strategy", "auto");
        }
        return restClient
                .post()
                .uri("/audio/transcriptions")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form)
                .retrieve()
                .body(JsonNode.class);
    }

    private static int intOf(JsonNode node, String field) {
        if (node == null || !node.has(field) || !node.get(field).isNumber()) {
            return 0;
        }
        return Math.max(0, node.get(field).asInt());
    }

    /** 상태 코드(예: {@code OpenAI 받아쓰기 429}) 또는 원인 종류로 줄인다. 응답 본문은 넣지 않는다. */
    private static LlmUnavailableException failure(RestClientException e) {
        if (e instanceof RestClientResponseException response) {
            return new LlmUnavailableException(PROVIDER + " " + response.getStatusCode().value());
        }
        if (e instanceof ResourceAccessException && e.getCause() != null) {
            return new LlmUnavailableException(
                    PROVIDER + " " + e.getCause().getClass().getSimpleName());
        }
        return new LlmUnavailableException(PROVIDER + " " + e.getClass().getSimpleName());
    }

    private void record(long userId, long start, int input, int output, boolean ok, String error) {
        int latencyMs = (int) ((System.nanoTime() - start) / 1_000_000);
        try {
            usageLogMapper.insert(
                    new LlmUsageLog(
                            userId,
                            null,
                            USAGE_STAGE,
                            "openai",
                            model,
                            input,
                            output,
                            latencyMs,
                            ok,
                            error));
        } catch (RuntimeException e) {
            log.warn("llm_usage_logs 기록 실패 (받아쓰기): {}", e.getClass().getSimpleName());
        }
    }
}
