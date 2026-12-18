package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.common.Level;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** AX-1 AC16: 전체 실행 단계는 429면 다음 공급자로 넘기지 않고 속도 제한 예외로 알린다. 다른 단계는 지금처럼 폴백한다. */
class FallbackRateLimitTest {

    private final AtomicInteger fallbackCalls = new AtomicInteger();
    private final LlmClient limited =
            req -> {
                throw LlmUnavailableException.rateLimited("openai", Duration.ofSeconds(3));
            };
    private final LlmClient fallback =
            req -> {
                fallbackCalls.incrementAndGet();
                return new LlmResponse("{}", "ollama-model", 0, 0);
            };

    @Test
    void AC16_DIGEST는_429면_폴백하지_않고_Retry_After를_담아_던진다() {
        LlmRequest request = new LlmRequest(LlmStage.DIGEST, null, "p");

        assertThatThrownBy(
                        () -> new FallbackLlmClient(List.of(limited, fallback)).complete(request))
                .isInstanceOfSatisfying(
                        LlmRateLimitedException.class,
                        e -> assertThat(e.retryAfter()).isEqualTo(Duration.ofSeconds(3)));
        assertThat(fallbackCalls).hasValue(0);
    }

    @Test
    void AC16_다른_단계는_429여도_지금처럼_폴백한다() {
        LlmRequest request = new LlmRequest(LlmStage.OVERVIEW, Level.JUNIOR, "p");

        assertThat(new FallbackLlmClient(List.of(limited, fallback)).complete(request).model())
                .isEqualTo("ollama-model");
        assertThat(fallbackCalls).hasValue(1);
    }

    @Test
    void AC16_Retry_After_헤더는_초_단위_정수만_읽는다() {
        assertThat(LlmUnavailableException.parseRetryAfter(" 12 "))
                .isEqualTo(Duration.ofSeconds(12));
        assertThat(LlmUnavailableException.parseRetryAfter("Wed, 21 Oct 2026 07:28:00 GMT"))
                .isNull();
        assertThat(LlmUnavailableException.parseRetryAfter(null)).isNull();
    }
}
