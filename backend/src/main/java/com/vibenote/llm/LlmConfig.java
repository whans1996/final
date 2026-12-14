package com.vibenote.llm;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * {@code llm.provider}에 따라 {@link LlmClient} 빈을 <b>하나만</b> 조립한다 (F-00 AC1, F-27 AC1).
 *
 * <ul>
 *   <li>{@code mock}(기본): {@code Logging(Mock)}
 *   <li>{@code gms}: {@code Fallback(Logging(Gms), Logging(Ollama))} — GMS 실패 시 재시도 없이 Ollama(간이
 *       모드). GMS 자리는 {@code llm.gms.client}가 {@code spring-ai}(기본)면 {@link SpringAiGmsLlmClient},
 *       {@code rest}면 {@link GmsLlmClient} (WP-15 AC1)
 *   <li>{@code ollama}: {@code Fallback(Logging(Ollama))} — 실패를 {@code LLM_503}으로 바꾸려고 감싼다
 *   <li>{@code gemini}: {@code Fallback(Logging(Gemini))} — 평가 비교용. 폴백 없음
 *   <li>{@code openai}: {@code Fallback(Logging(OpenAI), Logging(Gms), Logging(Ollama))} — 같은 모델을
 *       OpenAI API로 직접 부르고, 실패하면 GMS(키가 있을 때만) → Ollama (O-1c, 결정로그 12-14). 두 자리 모두 OpenAI 호환
 *       클라이언트이고 사용량 기록 공급자는 {@code openai}·{@code gms}로 나뉜다
 * </ul>
 *
 * <p>호출 시도마다 사용량을 남기도록 공급자 하나하나를 {@link UsageLoggingLlmClient}로 감싼다. GMS·Ollama는 단계 출력 스키마({@link
 * LlmSchemas})로 형식을 강제한다.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(LlmProperties.class)
public class LlmConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    static final String PROVIDERS = "mock, gms, ollama, gemini, openai";
    static final String GMS_CLIENTS =
            LlmProperties.Gms.CLIENT_SPRING_AI + ", " + LlmProperties.Gms.CLIENT_REST;

    /** 공급자별 클라이언트를 비상 스위치·서비스 하루 상한 가드로 감싼다 (WP-2 AC19·AC20). */
    @Bean
    LlmClient llmClient(
            LlmProperties properties,
            RestClient.Builder restClientBuilder,
            LlmUsageLogMapper usageLogMapper,
            LlmBudget budget) {
        return new GuardedLlmClient(
                providerClient(properties, restClientBuilder, usageLogMapper), budget);
    }

    /**
     * 공급자 체인을 감싼 Spring AI {@code ChatModel} (WP-15 AC5). 코드 Q&A {@code ChatClient}가 이 위에서 돈다. 공급자와
     * 무관하게 (mock 포함) 같은 경로다.
     */
    @Bean
    LlmChatModel llmChatModel(LlmClient llmClient) {
        return new LlmChatModel(llmClient);
    }

    static LlmClient providerClient(
            LlmProperties properties,
            RestClient.Builder restClientBuilder,
            LlmUsageLogMapper usageLogMapper) {
        String provider = properties.provider().trim().toLowerCase(Locale.ROOT);
        return switch (provider) {
            case "mock" ->
                    new UsageLoggingLlmClient(
                            new MockLlmClient(), "mock", MockLlmClient.MODEL, usageLogMapper);
            case "gms" -> {
                LlmSchemas schemas = LlmSchemas.load();
                yield new FallbackLlmClient(
                        List.of(
                                gms(properties.gms(), schemas, restClientBuilder, usageLogMapper),
                                ollama(
                                        properties.ollama(),
                                        schemas,
                                        restClientBuilder,
                                        usageLogMapper)));
            }
            case "ollama" ->
                    new FallbackLlmClient(
                            List.of(
                                    ollama(
                                            properties.ollama(),
                                            LlmSchemas.load(),
                                            restClientBuilder,
                                            usageLogMapper)));
            case "openai" -> {
                LlmSchemas schemas = LlmSchemas.load();
                List<LlmClient> chain = new ArrayList<>();
                chain.add(openai(properties.openai(), schemas, restClientBuilder, usageLogMapper));
                // GMS 키는 폴백용이라 선택이다 (O-1c AC2). 있으면 남은 크레딧이 OpenAI 장애를 받는다
                if (!blank(properties.gms().apiKey())) {
                    chain.add(gms(properties.gms(), schemas, restClientBuilder, usageLogMapper));
                }
                chain.add(ollama(properties.ollama(), schemas, restClientBuilder, usageLogMapper));
                yield new FallbackLlmClient(chain);
            }
            case "gemini" ->
                    new FallbackLlmClient(
                            List.of(
                                    gemini(
                                            properties.gemini(),
                                            restClientBuilder,
                                            usageLogMapper)));
            default ->
                    throw new IllegalStateException(
                            "llm.provider(LLM_PROVIDER)는 "
                                    + PROVIDERS
                                    + " 중 하나여야 합니다: "
                                    + provider);
        };
    }

    /** SSAFY GMS (F-27). 검사·조립은 {@link #openAiCompatible}. */
    static LlmClient gms(
            LlmProperties.Gms props,
            LlmSchemas schemas,
            RestClient.Builder builder,
            LlmUsageLogMapper mapper) {
        return openAiCompatible(GMS, props, schemas, builder, mapper);
    }

    /** OpenAI 직접 호출 (O-1c). GMS와 같은 OpenAI 호환 클라이언트에 주소·키만 다르다. */
    static LlmClient openai(
            LlmProperties.OpenAi props,
            LlmSchemas schemas,
            RestClient.Builder builder,
            LlmUsageLogMapper mapper) {
        return openAiCompatible(OPENAI, props.compatible(), schemas, builder, mapper);
    }

    /** OpenAI 호환 공급자 한 자리의 이름들: 사용량 기록 공급자, 예외 접두어, 설정 접두어, 환경변수 이름 (O-1c AC3·AC4). */
    record Compatible(
            String provider,
            String label,
            String prefix,
            String keyEnv,
            String modelEnv,
            String clientEnv) {}

    static final Compatible GMS =
            new Compatible(
                    "gms",
                    GmsLlmClient.PROVIDER,
                    "llm.gms",
                    "GMS_API_KEY",
                    "GMS_MODEL",
                    "GMS_CLIENT");
    static final Compatible OPENAI =
            new Compatible(
                    "openai",
                    "OpenAI",
                    "llm.openai",
                    "OPENAI_API_KEY",
                    "OPENAI_MODEL",
                    "OPENAI_CLIENT");

    /**
     * 키 없음·빈 모델·없는 단계 키·빈 단계 모델은 기동 실패 (F-27 AC2·AC4, O-1c AC3). 메시지에 키 값을 넣지 않는다.
     *
     * <p>{@code .env}의 {@code GMS_MODEL=}은 기본값이 아니라 빈 문자열이 된다. 그대로 두면 GMS가 매번 400으로 거절해 모든 분석이 조용히
     * 간이 모드(Ollama)로 넘어가므로 기동 때 막는다.
     */
    static LlmClient openAiCompatible(
            Compatible names,
            LlmProperties.Gms props,
            LlmSchemas schemas,
            RestClient.Builder builder,
            LlmUsageLogMapper mapper) {
        if (blank(props.apiKey())) {
            throw new IllegalStateException(
                    "llm.provider=%s인데 %s가 비어 있습니다. .env에 키를 넣거나 LLM_PROVIDER를 mock으로 바꾸세요."
                            .formatted(names.provider(), names.keyEnv()));
        }
        if (blank(props.model())) {
            throw new IllegalStateException(
                    "%s.model이 비어 있습니다. .env의 %s= 줄을 지우거나 모델 이름을 넣으세요."
                            .formatted(names.prefix(), names.modelEnv()));
        }
        Set<String> stages =
                Arrays.stream(LlmStage.values()).map(LlmStage::key).collect(Collectors.toSet());
        Set<String> unknown = new TreeSet<>(props.stageModels().keySet());
        unknown.removeAll(stages);
        if (!unknown.isEmpty()) {
            throw new IllegalStateException(
                    names.prefix()
                            + ".stage-models에 없는 단계가 있습니다: "
                            + unknown
                            + ". 쓸 수 있는 단계: "
                            + new TreeSet<>(stages));
        }
        Set<String> blankStages =
                props.stageModels().entrySet().stream()
                        .filter(e -> blank(e.getValue()))
                        .map(Map.Entry::getKey)
                        .collect(Collectors.toCollection(TreeSet::new));
        if (!blankStages.isEmpty()) {
            throw new IllegalStateException(
                    names.prefix()
                            + ".stage-models에 모델 이름이 빈 단계가 있습니다: "
                            + blankStages
                            + ". 값을 넣거나 그 줄을 지우세요(기본 모델을 씁니다).");
        }
        String client = props.client().trim().toLowerCase(Locale.ROOT);
        return switch (client) {
            case LlmProperties.Gms.CLIENT_SPRING_AI -> {
                SpringAiGmsLlmClient springAi =
                        new SpringAiGmsLlmClient(names.label(), props, schemas);
                yield new UsageLoggingLlmClient(
                        springAi, names.provider(), springAi::modelFor, mapper);
            }
            case LlmProperties.Gms.CLIENT_REST -> {
                GmsLlmClient rest =
                        new GmsLlmClient(
                                names.label(),
                                withTimeout(builder, props.timeout()),
                                props,
                                schemas);
                yield new UsageLoggingLlmClient(rest, names.provider(), rest::modelFor, mapper);
            }
            default ->
                    throw new IllegalStateException(
                            "%s.client(%s)는 %s 중 하나여야 합니다: %s"
                                    .formatted(
                                            names.prefix(),
                                            names.clientEnv(),
                                            GMS_CLIENTS,
                                            client));
        };
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    static LlmClient gemini(
            LlmProperties.Gemini props, RestClient.Builder builder, LlmUsageLogMapper mapper) {
        if (props.apiKey() == null || props.apiKey().isBlank()) {
            throw new IllegalStateException(
                    "llm.provider=gemini인데 GEMINI_API_KEY가 비어 있습니다. .env에 키를 넣거나 LLM_PROVIDER를"
                            + " mock으로 바꾸세요.");
        }
        return new UsageLoggingLlmClient(
                new GeminiLlmClient(withTimeout(builder, props.timeout()), props),
                "gemini",
                props.model(),
                mapper);
    }

    static LlmClient ollama(
            LlmProperties.Ollama props,
            LlmSchemas schemas,
            RestClient.Builder builder,
            LlmUsageLogMapper mapper) {
        return new UsageLoggingLlmClient(
                new OllamaLlmClient(withTimeout(builder, props.timeout()), props, schemas),
                "ollama",
                props.model(),
                mapper);
    }

    /** 공급자마다 빌더를 복제해 타임아웃이 서로 섞이지 않게 한다. */
    static RestClient.Builder withTimeout(RestClient.Builder builder, Duration timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(timeout);
        return builder.clone().requestFactory(factory);
    }
}
