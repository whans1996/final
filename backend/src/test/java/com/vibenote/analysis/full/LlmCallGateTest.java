package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRateLimitedException;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

/** AX-1 AC16: 429면 Retry-After나 지수 백오프로 다시 보내고, 분당 토큰을 넘지 않게 기다린다. */
class LlmCallGateTest {

    private static final LlmRequest REQUEST =
            new LlmRequest(LlmStage.DIGEST, null, "x".repeat(100));
    private static final LlmResponse OK = new LlmResponse("{}", "m", 10, 5);

    private final List<Duration> sleeps = new ArrayList<>();
    private final AtomicLong clock = new AtomicLong();

    private static FullRunProperties props(int retries, long tpm) {
        return new FullRunProperties(
                true,
                true,
                true,
                true,
                true,
                true,
                10,
                6000,
                20,
                5,
                8,
                2,
                tpm,
                retries,
                true,
                FullRunProperties.Explain.DEFAULT);
    }

    private LlmCallGate gate(LlmClient client, FullRunProperties props) {
        return new LlmCallGate(
                client,
                props,
                d -> {
                    sleeps.add(d);
                    clock.addAndGet(d.toNanos());
                },
                clock::get);
    }

    @Test
    void AC16_Retry_After가_없으면_2_4_8초로_기다렸다_다시_보낸다() {
        AtomicInteger calls = new AtomicInteger();
        LlmClient client =
                req -> {
                    if (calls.incrementAndGet() <= 3) {
                        throw new LlmRateLimitedException(null);
                    }
                    return OK;
                };

        assertThat(gate(client, props(5, 1_000_000)).call(REQUEST)).isEqualTo(OK);

        assertThat(calls).hasValue(4);
        assertThat(sleeps)
                .containsExactly(
                        Duration.ofSeconds(2), Duration.ofSeconds(4), Duration.ofSeconds(8));
    }

    @Test
    void AC16_Retry_After가_있으면_그만큼_기다린다() {
        AtomicInteger calls = new AtomicInteger();
        LlmClient client =
                req -> {
                    if (calls.incrementAndGet() == 1) {
                        throw new LlmRateLimitedException(Duration.ofSeconds(7));
                    }
                    return OK;
                };

        gate(client, props(5, 1_000_000)).call(REQUEST);

        assertThat(sleeps).containsExactly(Duration.ofSeconds(7));
    }

    @Test
    void AC16_Retry_After가_60초보다_길면_60초만_기다린다_PR_리뷰() {
        AtomicInteger calls = new AtomicInteger();
        LlmClient client =
                req -> {
                    if (calls.incrementAndGet() == 1) {
                        throw new LlmRateLimitedException(Duration.ofSeconds(86_400));
                    }
                    return OK;
                };

        gate(client, props(5, 1_000_000)).call(REQUEST);

        assertThat(sleeps).containsExactly(Duration.ofSeconds(60));
    }

    @Test
    void AC16_max_retries를_다_쓰면_속도_제한_예외를_던진다() {
        AtomicInteger calls = new AtomicInteger();
        LlmClient client =
                req -> {
                    calls.incrementAndGet();
                    throw new LlmRateLimitedException(null);
                };

        assertThatThrownBy(() -> gate(client, props(5, 1_000_000)).call(REQUEST))
                .isInstanceOf(LlmRateLimitedException.class);
        assertThat(calls).hasValue(6);
        assertThat(sleeps)
                .containsExactly(
                        Duration.ofSeconds(2),
                        Duration.ofSeconds(4),
                        Duration.ofSeconds(8),
                        Duration.ofSeconds(16),
                        Duration.ofSeconds(32));
    }

    @Test
    void AC16_분당_토큰을_넘으면_창이_빌_때까지_기다린다() {
        // 추정 40토큰(100자 × 0.4), 응답 뒤 실제 15토큰. 상한 20이면 두 번째 호출은 1분 창이 지나야 간다
        LlmCallGate gate = gate(req -> OK, props(5, 20));

        gate.call(REQUEST);
        gate.call(REQUEST);

        assertThat(sleeps).hasSize(1);
        assertThat(sleeps.get(0)).isGreaterThan(Duration.ofSeconds(59));
    }

    @Test
    void AC16_429가_아닌_실패는_다시_보내지_않는다() {
        AtomicInteger calls = new AtomicInteger();
        LlmClient client =
                req -> {
                    calls.incrementAndGet();
                    throw new IllegalStateException("boom");
                };

        assertThatThrownBy(() -> gate(client, props(5, 1_000_000)).call(REQUEST))
                .isInstanceOf(IllegalStateException.class);
        assertThat(calls).hasValue(1);
        assertThat(sleeps).isEmpty();
    }
}
