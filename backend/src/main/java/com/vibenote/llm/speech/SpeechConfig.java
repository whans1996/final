package com.vibenote.llm.speech;

import com.vibenote.llm.LlmProperties;
import com.vibenote.llm.LlmUsageLogMapper;
import java.time.Duration;
import java.util.Locale;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * {@link SpeechToTextClient} 빈 하나 (FR-1e AC63). {@code llm.provider}가 mock이면 {@link
 * MockSpeechToTextClient}(실제 호출 없음), 아니면 {@code OPENAI_API_KEY}가 있을 때 {@link
 * OpenAiSpeechToTextClient}, 없으면 {@link DisabledSpeechToTextClient}다. 받아쓰기는 공급자가 OpenAI뿐이라
 * GMS·Ollama 폴백이 없다.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SpeechProperties.class)
public class SpeechConfig {

    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    @Bean
    SpeechToTextClient speechToTextClient(
            LlmProperties llm,
            SpeechProperties speech,
            RestClient.Builder restClientBuilder,
            LlmUsageLogMapper usageLogMapper) {
        return create(llm, speech, restClientBuilder, usageLogMapper);
    }

    static SpeechToTextClient create(
            LlmProperties llm,
            SpeechProperties speech,
            RestClient.Builder builder,
            LlmUsageLogMapper usageLogMapper) {
        String provider = llm.provider().trim().toLowerCase(Locale.ROOT);
        if ("mock".equals(provider)) {
            return new MockSpeechToTextClient(usageLogMapper);
        }
        String key = llm.openai().apiKey();
        if (key == null || key.isBlank()) {
            return new DisabledSpeechToTextClient();
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(speech.timeout());
        return new OpenAiSpeechToTextClient(
                builder.clone().requestFactory(factory),
                llm.openai().baseUrl(),
                key.strip(),
                speech.model(),
                speech.language(),
                usageLogMapper);
    }
}
