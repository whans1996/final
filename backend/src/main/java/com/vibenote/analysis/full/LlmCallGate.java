package com.vibenote.analysis.full;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRateLimitedException;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.Semaphore;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 전체 실행의 LLM 호출 문 (AX-1 AC16). 동시 호출 수({@code concurrency})와 분당 토큰({@code tokensPerMinute}, 추정 입력 +
 * 실제 출력)을 넘지 않게 기다렸다 보내고, 공급자가 429로 거절하면({@link LlmRateLimitedException}) Retry-After만큼, 없으면
 * 2·4·8·16·32초 기다렸다 다시 보낸다. {@code maxRetries}번 다 거절당하면 마지막 예외를 그대로 던진다 (호출자가 그 묶음만 실패로 센다).
 *
 * <p>트랜잭션 밖에서 부른다 (LlmClient 규칙).
 */
@Component
public class LlmCallGate {

    static final Duration MAX_RETRY_AFTER = Duration.ofSeconds(60);

    private static Duration min(Duration a, Duration b) {
        return a.compareTo(b) <= 0 ? a : b;
    }

    /** 한 글자 ≈ 0.4토큰(한국어·코드 섞임)으로 입력 토큰을 어림한다. 응답 뒤 실제 값으로 고친다. */
    static final double TOKENS_PER_CHAR = 0.4;

    private static final long MINUTE_NANOS = Duration.ofMinutes(1).toNanos();

    /** 테스트가 기다림을 가짜로 바꾼다. */
    interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    private final LlmClient client;
    private final FullRunProperties properties;
    private final Semaphore permits;
    private final Sleeper sleeper;
    private final LongSupplier nanoTime;
    private final Deque<long[]> window = new ArrayDeque<>();

    @Autowired
    LlmCallGate(LlmClient client, FullRunProperties properties) {
        this(client, properties, d -> Thread.sleep(d.toMillis()), System::nanoTime);
    }

    LlmCallGate(
            LlmClient client,
            FullRunProperties properties,
            Sleeper sleeper,
            LongSupplier nanoTime) {
        this.client = client;
        this.properties = properties;
        this.permits = new Semaphore(Math.max(1, properties.concurrency()), true);
        this.sleeper = sleeper;
        this.nanoTime = nanoTime;
    }

    public LlmResponse call(LlmRequest request) {
        long estimate = estimate(request.prompt());
        LlmRateLimitedException last = null;
        for (int attempt = 0; attempt <= properties.maxRetries(); attempt++) {
            if (attempt > 0) {
                // 공급자가 보낸 Retry-After가 아주 길어도 실행기 스레드를 오래 잡지 않게 60초로 자른다 (PR 리뷰)
                Duration wait =
                        last.retryAfter() != null
                                ? min(last.retryAfter(), MAX_RETRY_AFTER)
                                : Duration.ofSeconds(1L << Math.min(attempt, 5));
                sleep(wait);
            }
            acquire();
            try {
                long[] slot = reserve(estimate);
                try {
                    LlmResponse response = client.complete(request);
                    settle(slot, response);
                    return response;
                } catch (RuntimeException e) {
                    release(slot);
                    throw e;
                }
            } catch (LlmRateLimitedException e) {
                last = e;
            } finally {
                permits.release();
            }
        }
        throw last;
    }

    static long estimate(String prompt) {
        return Math.max(1, Math.round((prompt == null ? 0 : prompt.length()) * TOKENS_PER_CHAR));
    }

    private void acquire() {
        try {
            permits.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("LLM 호출 대기 중 중단됨", e);
        }
    }

    private void sleep(Duration duration) {
        try {
            sleeper.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("LLM 호출 대기 중 중단됨", e);
        }
    }

    /** 지난 1분 토큰 합에 이번 추정을 더해도 상한 안일 때까지 기다린 뒤 자리를 잡는다. 추정 하나가 상한보다 크면 창이 빌 때 보낸다 (영원히 막히지 않게). */
    private long[] reserve(long tokens) {
        long limit = Math.max(1, properties.tokensPerMinute());
        while (true) {
            Duration wait;
            synchronized (window) {
                long now = nanoTime.getAsLong();
                while (!window.isEmpty() && now - window.peekFirst()[0] >= MINUTE_NANOS) {
                    window.pollFirst();
                }
                long used = window.stream().mapToLong(s -> s[1]).sum();
                if (window.isEmpty() || used + tokens <= limit) {
                    long[] slot = {now, tokens};
                    window.addLast(slot);
                    return slot;
                }
                wait = Duration.ofNanos(MINUTE_NANOS - (now - window.peekFirst()[0]) + 1);
            }
            sleep(wait);
        }
    }

    private void settle(long[] slot, LlmResponse response) {
        int actual = response.inputTokens() + response.outputTokens();
        if (actual > 0) {
            synchronized (window) {
                slot[1] = actual;
            }
        }
    }

    private void release(long[] slot) {
        synchronized (window) {
            window.remove(slot);
        }
    }
}
