package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** WP-11 AC23 Gemini 임베딩 일괄 호출 (MockRestServiceServer, 실제 호출 없음). */
class GeminiEmbeddingClientTest {

    static final String KEY = "test-gemini-key-SECRET";

    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    final List<LlmUsageLog> logs = new ArrayList<>();
    final GeminiEmbeddingClient client =
            new GeminiEmbeddingClient(builder, "https://gemini.test", KEY, "embed-test", logs::add);

    @Test
    void AC23_질문과_조각을_한_번에_보내고_벡터를_돌려주며_하루_상한에_1회로_센다() {
        server.expect(requestTo("https://gemini.test/v1beta/models/embed-test:batchEmbedContents"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", KEY))
                .andExpect(jsonPath("$.requests.length()").value(3))
                .andExpect(jsonPath("$.requests[0].model").value("models/embed-test"))
                .andExpect(jsonPath("$.requests[0].taskType").value("RETRIEVAL_QUERY"))
                .andExpect(jsonPath("$.requests[0].content.parts[0].text").value("질문"))
                .andExpect(jsonPath("$.requests[1].taskType").value("RETRIEVAL_DOCUMENT"))
                .andExpect(jsonPath("$.requests[2].content.parts[0].text").value("조각2"))
                .andExpect(jsonPath("$.requests[0].outputDimensionality").value(768))
                .andRespond(
                        withSuccess(
                                "{\"embeddings\":[{\"values\":[1,0]},{\"values\":[0.5,0.5]},{\"values\":[0,1]}]}",
                                MediaType.APPLICATION_JSON));

        List<float[]> vectors = client.embed("질문", List.of("조각1", "조각2"), 7L, 9L);

        server.verify();
        assertThat(vectors).hasSize(3);
        assertThat(vectors.get(1)).containsExactly(0.5f, 0.5f);
        assertThat(logs)
                .singleElement()
                .satisfies(
                        log -> {
                            assertThat(log.provider()).isEqualTo("gemini");
                            assertThat(log.stage()).isEqualTo("qa_embedding");
                            assertThat(log.success()).isTrue();
                            assertThat(log.userId()).isEqualTo(7L);
                            assertThat(log.analysisId()).isEqualTo(9L);
                            // 토큰 수를 주지 않는 API라 추정값으로 하루 토큰 예산에 센다 (AX-1 AC17, Codex 리뷰)
                            assertThat(log.inputTokens()).isEqualTo(4);
                        });
    }

    @Test
    void AC17_임베딩_토큰은_두_글자에_1토큰으로_보수적으로_추정한다_Codex_리뷰() {
        assertThat(GeminiEmbeddingClient.estimateTokens("abc", List.of("defg", "h".repeat(1000))))
                .isEqualTo(504);
        assertThat(GeminiEmbeddingClient.estimateTokens(null, List.of())).isZero();
    }

    @Test
    void AC24_실패와_개수가_다른_응답은_예외이고_실패도_기록하며_키를_남기지_않는다() {
        server.expect(requestTo("https://gemini.test/v1beta/models/embed-test:batchEmbedContents"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        assertThatThrownBy(() -> client.embed("질문", List.of(), null, null))
                .isInstanceOf(LlmUnavailableException.class)
                .hasMessageNotContaining(KEY);
        server.reset();
        server.expect(requestTo("https://gemini.test/v1beta/models/embed-test:batchEmbedContents"))
                .andRespond(withSuccess("{\"embeddings\":[]}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.embed("질문", List.of(), null, null))
                .isInstanceOf(LlmUnavailableException.class);

        assertThat(logs).hasSize(2).allSatisfy(l -> assertThat(l.success()).isFalse());
        assertThat(logs)
                .allSatisfy(
                        l -> assertThat(l.errorMessage()).doesNotContain(KEY).doesNotContain("질문"));
    }

    static LlmProperties props(String provider, String geminiKey) {
        return new LlmProperties(
                provider,
                new LlmProperties.Gms(null, "https://gms.test", null, null, Duration.ofSeconds(1)),
                new LlmProperties.Gemini(
                        geminiKey, "gen", "https://gemini.test", Duration.ofSeconds(1)),
                new LlmProperties.Ollama(
                        "http://localhost:11434", "m", Duration.ofSeconds(1), 1024));
    }

    @Test
    void AC24_mock이거나_키나_모델이_비면_Noop이고_아니면_Gemini() {
        LlmUsageLogMapper mapper = logs::add;
        assertThat(EmbeddingConfig.create(props("mock", KEY), builder, mapper, "m").enabled())
                .isFalse();
        assertThat(EmbeddingConfig.create(props("gms", ""), builder, mapper, "m").enabled())
                .isFalse();
        assertThat(EmbeddingConfig.create(props("gms", null), builder, mapper, "m").enabled())
                .isFalse();
        assertThat(EmbeddingConfig.create(props("gms", KEY), builder, mapper, " ").enabled())
                .isFalse();
        EmbeddingClient gemini =
                EmbeddingConfig.create(props("gms", KEY), builder, mapper, " embed-x ");
        assertThat(gemini).isInstanceOf(GeminiEmbeddingClient.class);
        assertThat(gemini.model()).isEqualTo("embed-x");
        assertThatThrownBy(() -> new NoopEmbeddingClient().embed("q", List.of(), null, null))
                .isInstanceOf(IllegalStateException.class);
    }
}
