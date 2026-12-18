package com.vibenote.llm;

import java.time.Duration;

/**
 * 전체 실행 단계({@link LlmStage#fullRun()}) 호출을 공급자가 429로 거절함 (AX-1 AC16). 폴백하지 않고 호출자({@code
 * LlmCallGate})가 {@code retryAfter}(없으면 지수 백오프)만큼 기다렸다 다시 보낸다.
 */
public class LlmRateLimitedException extends RuntimeException {

    private final transient Duration retryAfter;

    public LlmRateLimitedException(Duration retryAfter) {
        super("LLM 속도 제한 (429)");
        this.retryAfter = retryAfter;
    }

    /** 공급자가 알려 준 대기 시간. 모르면 null. */
    public Duration retryAfter() {
        return retryAfter;
    }
}
