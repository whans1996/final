package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.client.RestClient;

class LlmConfigTest {

    final ApplicationContextRunner runner =
            new ApplicationContextRunner()
                    .withUserConfiguration(LlmConfig.class)
                    .withBean(RestClient.Builder.class, RestClient::builder)
                    .withBean(LlmUsageLogMapper.class, () -> log -> {})
                    .withBean(
                            LlmBudget.class,
                            () ->
                                    new LlmBudget(
                                            false, 1500, since -> 0L, java.time.Clock.systemUTC()))
                    .withPropertyValues(
                            "llm.gemini.model=gemini-test",
                            "llm.ollama.model=qwen-test",
                            "llm.gms.model=gpt-test");

    static Stream<Arguments> providers() {
        return Stream.of(
                Arguments.of(null, "Guarded(Logging(Mock))"),
                Arguments.of("mock", "Guarded(Logging(Mock))"),
                Arguments.of("ollama", "Guarded(Fallback(Logging(Ollama)))"),
                // WP-15 AC1: gms 기본은 Spring AI 클라이언트 (llm.gms.client=spring-ai)
                Arguments.of("gms", "Guarded(Fallback(Logging(SpringAiGms), Logging(Ollama)))"),
                Arguments.of("gemini", "Guarded(Fallback(Logging(Gemini)))"));
    }

    @ParameterizedTest(name = "provider={0}")
    @MethodSource("providers")
    void AC1_provider별로_LlmClient가_하나만_조립된다(String provider, String expected) {
        ApplicationContextRunner configured =
                provider == null
                        ? runner
                        : runner.withPropertyValues(
                                "llm.provider=" + provider,
                                "llm.gemini.api-key=test-key",
                                "llm.gms.api-key=test-key");

        configured.run(
                context -> {
                    assertThat(context).hasSingleBean(LlmClient.class);
                    assertThat(shape(context.getBean(LlmClient.class))).isEqualTo(expected);
                });
    }

    @Test
    void AC8_gemini인데_키가_없으면_기동_실패() {
        runner.withPropertyValues("llm.provider=gemini", "llm.gemini.api-key=")
                .run(
                        context -> {
                            assertThat(context).hasFailed();
                            assertThat(context.getStartupFailure())
                                    .rootCause()
                                    .hasMessageContaining("GEMINI_API_KEY");
                        });
    }

    @Test
    void AC2_gms인데_키가_없으면_키_이름과_해결_방법만_적고_기동_실패() {
        runner.withPropertyValues("llm.provider=gms", "llm.gms.api-key=")
                .run(
                        context -> {
                            assertThat(context).hasFailed();
                            assertThat(context.getStartupFailure())
                                    .rootCause()
                                    .isInstanceOf(IllegalStateException.class)
                                    .hasMessageContaining("GMS_API_KEY")
                                    .hasMessageContaining("LLM_PROVIDER");
                        });
    }

    @Test
    void AC4_stage_models에_없는_단계_키는_기동_실패() {
        runner.withPropertyValues(
                        "llm.provider=gms",
                        "llm.gms.api-key=test-key",
                        "llm.gms.stage-models.quiz=model-b",
                        "llm.gms.stage-models.summary=model-c")
                .run(
                        context -> {
                            assertThat(context).hasFailed();
                            assertThat(context.getStartupFailure())
                                    .rootCause()
                                    .hasMessageContaining("summary")
                                    .hasMessageContaining("stage-models");
                        });
    }

    @Test
    void AC2_gms인데_모델이_비어_있으면_기동_실패() {
        // .env의 GMS_MODEL= 은 기본값이 아니라 ""로 바뀐다. 그대로 두면 GMS가 매번 400이고 조용히 간이 모드가 된다.
        runner.withPropertyValues("llm.provider=gms", "llm.gms.api-key=test-key", "llm.gms.model=")
                .run(
                        context -> {
                            assertThat(context).hasFailed();
                            assertThat(context.getStartupFailure())
                                    .rootCause()
                                    .isInstanceOf(IllegalStateException.class)
                                    .hasMessageContaining("GMS_MODEL");
                        });
    }

    @Test
    void AC4_stage_models_값이_비어_있으면_기동_실패() {
        runner.withPropertyValues(
                        "llm.provider=gms",
                        "llm.gms.api-key=test-key",
                        "llm.gms.stage-models.quiz= ")
                .run(
                        context -> {
                            assertThat(context).hasFailed();
                            assertThat(context.getStartupFailure())
                                    .rootCause()
                                    .hasMessageContaining("quiz")
                                    .hasMessageContaining("stage-models");
                        });
    }

    @Test
    void AC4_stage_models가_바인딩된다() {
        runner.withPropertyValues(
                        "llm.provider=gms",
                        "llm.gms.api-key=test-key",
                        "llm.gms.stage-models.quiz=model-b")
                .run(
                        context -> {
                            assertThat(context).hasNotFailed();
                            assertThat(context.getBean(LlmProperties.class).gms().stageModels())
                                    .containsExactly(java.util.Map.entry("quiz", "model-b"));
                        });
    }

    @ParameterizedTest(name = "client={0}")
    @org.junit.jupiter.params.provider.CsvSource(
            delimiter = '|',
            value = {
                "spring-ai| Guarded(Fallback(Logging(SpringAiGms), Logging(Ollama)))",
                "SPRING-AI| Guarded(Fallback(Logging(SpringAiGms), Logging(Ollama)))",
                "rest| Guarded(Fallback(Logging(Gms), Logging(Ollama)))"
            })
    void AC1_WP15_gms_client로_Spring_AI와_RestClient를_고른다(String client, String expected) {
        runner.withPropertyValues(
                        "llm.provider=gms", "llm.gms.api-key=test-key", "llm.gms.client=" + client)
                .run(
                        context ->
                                assertThat(shape(context.getBean(LlmClient.class)))
                                        .isEqualTo(expected));
    }

    @Test
    void AC1_WP15_gms_client가_다른_값이면_쓸_수_있는_값만_적고_기동_실패() {
        runner.withPropertyValues(
                        "llm.provider=gms",
                        "llm.gms.api-key=test-key-SECRET",
                        "llm.gms.client=openai-sdk")
                .run(
                        context -> {
                            assertThat(context).hasFailed();
                            assertThat(context.getStartupFailure())
                                    .rootCause()
                                    .isInstanceOf(IllegalStateException.class)
                                    .hasMessageContaining("GMS_CLIENT")
                                    .hasMessageContaining("spring-ai, rest")
                                    .hasMessageContaining("openai-sdk")
                                    .hasMessageNotContaining("test-key-SECRET");
                        });
    }

    @ParameterizedTest(name = "client={0}")
    @org.junit.jupiter.params.provider.ValueSource(strings = {"spring-ai", "rest"})
    void AC1_WP15_두_클라이언트_모두_키_검사를_그대로_한다(String client) {
        runner.withPropertyValues(
                        "llm.provider=gms", "llm.gms.api-key=", "llm.gms.client=" + client)
                .run(
                        context ->
                                assertThat(context.getStartupFailure())
                                        .rootCause()
                                        .hasMessageContaining("GMS_API_KEY"));
        runner.withPropertyValues(
                        "llm.provider=gms",
                        "llm.gms.api-key=k",
                        "llm.gms.client=" + client,
                        "llm.gms.stage-models.nope=m")
                .run(
                        context ->
                                assertThat(context.getStartupFailure())
                                        .rootCause()
                                        .hasMessageContaining("nope"));
    }

    @Test
    void AC4_WP15_mock이면_OpenAiChatModel이_없고_자동_구성_모듈도_없다() {
        // starter·autoconfigure를 넣지 않았으니 Spring AI 자동 구성 클래스가 classpath에 없다
        assertThat(
                        org.springframework.util.ClassUtils.isPresent(
                                "org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration",
                                null))
                .isFalse();
        runner.run(
                context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(
                                    context.getBeansOfType(
                                            org.springframework.ai.openai.OpenAiChatModel.class))
                            .isEmpty();
                    assertThat(shape(context.getBean(LlmClient.class))).doesNotContain("SpringAi");
                });
    }

    @Test
    void 알_수_없는_provider면_기동_실패() {
        runner.withPropertyValues("llm.provider=anthropic")
                .run(
                        context -> {
                            assertThat(context).hasFailed();
                            assertThat(context.getStartupFailure())
                                    .rootCause()
                                    .hasMessageContaining("anthropic")
                                    .hasMessageContaining("mock, gms, ollama, gemini, openai")
                                    .hasMessageContaining("LLM_PROVIDER");
                        });
    }

    @Test
    void AC1_O1c_openai면_OpenAI_GMS_Ollama_순서로_조립하고_공급자_이름을_나눠_기록한다() {
        runner.withPropertyValues(
                        "llm.provider=openai",
                        "llm.openai.api-key=openai-key",
                        "llm.openai.model=gpt-test",
                        "llm.gms.api-key=gms-key")
                .run(
                        context -> {
                            LlmClient client = context.getBean(LlmClient.class);
                            assertThat(shape(client))
                                    .isEqualTo(
                                            "Guarded(Fallback(Logging(SpringAiGms),"
                                                    + " Logging(SpringAiGms), Logging(Ollama)))");
                            assertThat(providers(client))
                                    .containsExactly("openai", "gms", "ollama");
                        });
    }

    @ParameterizedTest(name = "client={0}")
    @org.junit.jupiter.params.provider.ValueSource(strings = {"spring-ai", "rest"})
    void AC1_O1c_OpenAI_자리는_OpenAI_주소로_GMS_자리는_GMS_주소로_부른다(String client) {
        runner.withPropertyValues(
                        "llm.provider=openai",
                        "llm.openai.api-key=openai-key",
                        "llm.openai.client=" + client,
                        "llm.gms.api-key=gms-key",
                        "llm.gms.base-url=https://gms.example/gmsapi/api.openai.com/v1",
                        "llm.gms.client=" + client)
                .run(
                        context ->
                                assertThat(baseUrls(context.getBean(LlmClient.class)))
                                        .containsExactly(
                                                "https://api.openai.com/v1",
                                                "https://gms.example/gmsapi/api.openai.com/v1"));
    }

    @ParameterizedTest(name = "openai={0}, gms={1}")
    @org.junit.jupiter.params.provider.CsvSource(
            delimiter = '|',
            value = {
                "spring-ai| rest| Guarded(Fallback(Logging(SpringAiGms), Logging(Gms),"
                        + " Logging(Ollama)))",
                "rest| spring-ai| Guarded(Fallback(Logging(Gms), Logging(SpringAiGms),"
                        + " Logging(Ollama)))"
            })
    void AC1_O1c_두_자리의_client를_따로_고른다(String openai, String gms, String expected) {
        runner.withPropertyValues(
                        "llm.provider=openai",
                        "llm.openai.api-key=openai-key",
                        "llm.openai.model=gpt-test",
                        "llm.openai.client=" + openai,
                        "llm.gms.api-key=gms-key",
                        "llm.gms.client=" + gms)
                .run(
                        context ->
                                assertThat(shape(context.getBean(LlmClient.class)))
                                        .isEqualTo(expected));
    }

    @Test
    void AC2_O1c_GMS_키가_없으면_GMS를_빼고_기동한다() {
        runner.withPropertyValues(
                        "llm.provider=openai",
                        "llm.openai.api-key=openai-key",
                        "llm.openai.model=gpt-test",
                        "llm.gms.api-key=")
                .run(
                        context -> {
                            assertThat(context).hasNotFailed();
                            assertThat(providers(context.getBean(LlmClient.class)))
                                    .containsExactly("openai", "ollama");
                        });
    }

    @Test
    void AC3_O1c_OpenAI_키가_없으면_키_이름만_적고_기동_실패() {
        runner.withPropertyValues(
                        "llm.provider=openai",
                        "llm.openai.api-key=",
                        "llm.openai.model=gpt-test",
                        "llm.gms.api-key=gms-key-SECRET")
                .run(
                        context -> {
                            assertThat(context).hasFailed();
                            assertThat(context.getStartupFailure())
                                    .rootCause()
                                    .isInstanceOf(IllegalStateException.class)
                                    .hasMessageContaining("OPENAI_API_KEY")
                                    .hasMessageContaining("LLM_PROVIDER")
                                    .hasMessageNotContaining("GMS_API_KEY")
                                    .hasMessageNotContaining("SECRET");
                        });
    }

    @Test
    void AC3_O1c_OpenAI_모델이_비었거나_단계_키가_틀리면_llm_openai_이름으로_기동_실패() {
        runner.withPropertyValues(
                        "llm.provider=openai", "llm.openai.api-key=k", "llm.openai.model=")
                .run(
                        context ->
                                assertThat(context.getStartupFailure())
                                        .rootCause()
                                        .hasMessageContaining("llm.openai.model")
                                        .hasMessageContaining("OPENAI_MODEL"));
        runner.withPropertyValues(
                        "llm.provider=openai",
                        "llm.openai.api-key=k",
                        "llm.openai.model=m",
                        "llm.openai.stage-models.nope=m")
                .run(
                        context ->
                                assertThat(context.getStartupFailure())
                                        .rootCause()
                                        .hasMessageContaining("llm.openai.stage-models")
                                        .hasMessageContaining("nope"));
    }

    @Test
    void AC2_O1c_gms_provider는_OpenAI_설정과_무관하게_그대로다() {
        runner.withPropertyValues(
                        "llm.provider=gms", "llm.gms.api-key=test-key", "llm.openai.api-key=")
                .run(
                        context ->
                                assertThat(providers(context.getBean(LlmClient.class)))
                                        .containsExactly("gms", "ollama"));
    }

    /** 사슬에서 OpenAI 호환 자리가 부르는 주소를 순서대로 (Ollama 제외). */
    static java.util.List<String> baseUrls(LlmClient client) {
        if (client instanceof GuardedLlmClient guarded) {
            return baseUrls(guarded.delegate());
        }
        if (client instanceof FallbackLlmClient fallback) {
            return fallback.chain().stream().flatMap(c -> baseUrls(c).stream()).toList();
        }
        if (client instanceof UsageLoggingLlmClient logging) {
            return baseUrls(logging.delegate());
        }
        if (client instanceof SpringAiGmsLlmClient springAi) {
            return java.util.List.of(springAi.baseUrl());
        }
        if (client instanceof GmsLlmClient rest) {
            return java.util.List.of(rest.baseUrl());
        }
        return java.util.List.of();
    }

    /** 사슬의 사용량 기록 공급자 이름을 순서대로. */
    static java.util.List<String> providers(LlmClient client) {
        if (client instanceof GuardedLlmClient guarded) {
            return providers(guarded.delegate());
        }
        if (client instanceof FallbackLlmClient fallback) {
            return fallback.chain().stream().flatMap(c -> providers(c).stream()).toList();
        }
        if (client instanceof UsageLoggingLlmClient logging) {
            return java.util.List.of(logging.provider());
        }
        return java.util.List.of();
    }

    /** 조립 구조를 {@code Fallback(Logging(Gemini), Logging(Ollama))} 형태 문자열로 만든다. */
    static String shape(LlmClient client) {
        if (client instanceof GuardedLlmClient guarded) {
            return "Guarded(" + shape(guarded.delegate()) + ")";
        }
        if (client instanceof UsageLoggingLlmClient logging) {
            return "Logging(" + shape(logging.delegate()) + ")";
        }
        if (client instanceof FallbackLlmClient fallback) {
            return fallback.chain().stream()
                    .map(LlmConfigTest::shape)
                    .collect(Collectors.joining(", ", "Fallback(", ")"));
        }
        return client.getClass().getSimpleName().replace("LlmClient", "");
    }
}
