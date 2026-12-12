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
        runner.withPropertyValues("llm.provider=openai")
                .run(
                        context -> {
                            assertThat(context).hasFailed();
                            assertThat(context.getStartupFailure())
                                    .rootCause()
                                    .hasMessageContaining("openai")
                                    .hasMessageContaining("mock, gms, ollama, gemini")
                                    .hasMessageContaining("LLM_PROVIDER");
                        });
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
