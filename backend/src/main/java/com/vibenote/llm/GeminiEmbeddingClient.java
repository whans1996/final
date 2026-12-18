package com.vibenote.llm;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/**
 * Gemini 임베딩 ({@code POST /v1beta/models/{model}:batchEmbedContents}, WP-11 AC23). 키는 {@code
 * x-goog-api-key} 헤더로만 보낸다. 호출 1회마다 {@code llm_usage_logs}에 공급자 {@code gemini} 1행을 남겨 서비스 하루
 * 상한({@link LlmBudget})에 1회로 센다. 실패는 재시도 없이 {@link LlmUnavailableException}이다. 키·질문·코드 원문을 로그에 남기지
 * 않는다.
 */
public class GeminiEmbeddingClient implements EmbeddingClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiEmbeddingClient.class);
    private static final String PROVIDER = "Gemini 임베딩";

    /** {@code llm_usage_logs.stage}. 생성 단계({@link LlmStage})와 따로 센다. */
    static final String USAGE_STAGE = "qa_embedding";

    /** 저장 크기를 줄이려고 차원을 줄인다 (gemini-embedding-001 기본 3072). */
    static final int DIMENSIONS = 768;

    private final RestClient restClient;
    private final String model;
    private final LlmUsageLogMapper usageLogMapper;

    /**
     * @param builder 타임아웃이 설정된 빌더. 테스트는 MockRestServiceServer를 묶은 빌더를 넘긴다
     */
    public GeminiEmbeddingClient(
            RestClient.Builder builder,
            String baseUrl,
            String apiKey,
            String model,
            LlmUsageLogMapper usageLogMapper) {
        this.restClient = builder.baseUrl(baseUrl).defaultHeader("x-goog-api-key", apiKey).build();
        this.model = model;
        this.usageLogMapper = usageLogMapper;
    }

    @Override
    public boolean enabled() {
        return true;
    }

    @Override
    public String model() {
        return model;
    }

    @Override
    public List<float[]> embed(String query, List<String> documents, Long userId, Long analysisId) {
        List<Map<String, Object>> requests = new ArrayList<>();
        requests.add(request(query, "RETRIEVAL_QUERY"));
        documents.forEach(d -> requests.add(request(d, "RETRIEVAL_DOCUMENT")));
        int estimated = estimateTokens(query, documents);
        long start = System.nanoTime();
        try {
            JsonNode body =
                    restClient
                            .post()
                            .uri("/v1beta/models/{model}:batchEmbedContents", model)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(Map.of("requests", requests))
                            .retrieve()
                            .body(JsonNode.class);
            List<float[]> vectors = parse(body, requests.size());
            record(userId, analysisId, start, estimated, true, null);
            return vectors;
        } catch (RestClientException e) {
            LlmUnavailableException failure = LlmUnavailableException.of(PROVIDER, e);
            record(userId, analysisId, start, 0, false, failure.getMessage());
            throw failure;
        } catch (LlmUnavailableException e) {
            // 응답은 받았으니(형식만 틀림) 쓴 것으로 센다
            record(userId, analysisId, start, estimated, false, e.getMessage());
            throw e;
        }
    }

    /**
     * 일괄 임베딩 응답에는 토큰 수가 없어 보수적으로 추정한다: 두 글자에 1토큰 (한글·코드가 섞여도 실제보다 많게). 하루 토큰 예산(AX-1 AC17)이 저장소 전체
     * 임베딩도 세게 한다 (Codex 리뷰).
     */
    static int estimateTokens(String query, List<String> documents) {
        long chars = query == null ? 0 : query.length();
        for (String d : documents) {
            chars += d == null ? 0 : d.length();
        }
        return (int) Math.min(Integer.MAX_VALUE, (chars + 1) / 2);
    }

    private Map<String, Object> request(String text, String taskType) {
        return Map.of(
                "model",
                "models/" + model,
                "content",
                Map.of("parts", List.of(Map.of("text", text))),
                "taskType",
                taskType,
                "outputDimensionality",
                DIMENSIONS);
    }

    private static List<float[]> parse(JsonNode body, int expected) {
        JsonNode embeddings = body == null ? null : body.get("embeddings");
        if (embeddings == null || !embeddings.isArray() || embeddings.size() != expected) {
            throw LlmUnavailableException.malformed(PROVIDER);
        }
        List<float[]> vectors = new ArrayList<>(expected);
        for (JsonNode e : embeddings) {
            JsonNode values = e.get("values");
            if (values == null || !values.isArray() || values.isEmpty()) {
                throw LlmUnavailableException.malformed(PROVIDER);
            }
            float[] v = new float[values.size()];
            for (int i = 0; i < v.length; i++) {
                v[i] = (float) values.get(i).asDouble();
            }
            vectors.add(v);
        }
        return vectors;
    }

    private void record(
            Long userId, Long analysisId, long start, int tokens, boolean ok, String error) {
        int latencyMs = (int) ((System.nanoTime() - start) / 1_000_000);
        try {
            usageLogMapper.insert(
                    new LlmUsageLog(
                            userId,
                            analysisId,
                            USAGE_STAGE,
                            "gemini",
                            model,
                            tokens,
                            0,
                            latencyMs,
                            ok,
                            error));
        } catch (RuntimeException e) {
            log.warn("llm_usage_logs 기록 실패 (임베딩): {}", e.getClass().getSimpleName());
        }
    }
}
