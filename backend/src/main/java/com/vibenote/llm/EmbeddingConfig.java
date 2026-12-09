package com.vibenote.llm;

import java.time.Duration;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * {@link EmbeddingClient} 빈 하나 (WP-11 K2). {@code llm.provider}가 mock이거나 {@code GEMINI_API_KEY}가 비면
 * {@link NoopEmbeddingClient}라 코드 Q&A는 키워드 순서로 답한다 (AC24). 모델은 {@code llm.gemini.embedding-model}.
 */
@Configuration(proxyBeanMethods = false)
public class EmbeddingConfig {

    static final Duration TIMEOUT = Duration.ofSeconds(10);

    @Bean
    EmbeddingClient embeddingClient(
            LlmProperties properties,
            RestClient.Builder restClientBuilder,
            LlmUsageLogMapper usageLogMapper,
            @Value("${llm.gemini.embedding-model:gemini-embedding-001}") String model) {
        return create(properties, restClientBuilder, usageLogMapper, model);
    }

    static EmbeddingClient create(
            LlmProperties properties,
            RestClient.Builder builder,
            LlmUsageLogMapper usageLogMapper,
            String model) {
        String provider = properties.provider().trim().toLowerCase(Locale.ROOT);
        String key = properties.gemini().apiKey();
        if ("mock".equals(provider)
                || key == null
                || key.isBlank()
                || model == null
                || model.isBlank()) {
            return new NoopEmbeddingClient();
        }
        return new GeminiEmbeddingClient(
                LlmConfig.withTimeout(builder, TIMEOUT),
                properties.gemini().baseUrl(),
                key,
                model.strip(),
                usageLogMapper);
    }
}
