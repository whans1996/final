package com.vibenote.llm;

import java.time.Clock;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 서비스 전체 LLM 비용 가드 (docs/specs/WP-2-deploy-base.md AC19~AC22, A7).
 *
 * <ul>
 *   <li>비상 스위치 {@code llm.disabled}(환경변수 {@code LLM_DISABLED}, 바꾸면 재시작)
 *   <li>오늘(Asia/Seoul) 유료 공급자({@code gms}·{@code gemini}·{@code openai}) 토큰 합(입력 + 출력) 상한 {@code
 *       llm.budget.daily-tokens}(AX-1 AC17, 예전 호출 수 상한 {@code daily-calls}를 대신한다). 성공·실패 행을 모두 센다.
 *       동시에 진행 중인 호출은 끝난 뒤에 기록되므로 상한을 조금 넘을 수 있다
 * </ul>
 *
 * mock·ollama 행은 세지 않으므로 테스트·로컬은 상한에 걸리지 않는다.
 */
@Component
public class LlmBudget {

    private final boolean disabled;
    private final long dailyTokens;
    private final LlmBudgetMapper mapper;
    private final Clock clock;

    public LlmBudget(
            @Value("${llm.disabled:false}") boolean disabled,
            @Value("${llm.budget.daily-tokens:20000000}") long dailyTokens,
            LlmBudgetMapper mapper,
            Clock clock) {
        this.disabled = disabled;
        this.dailyTokens = dailyTokens;
        this.mapper = mapper;
        this.clock = clock;
    }

    /** 지금 LLM을 불러도 되는지. 아니면 AI 요청 접수는 503 {@code LLM_001}, 진행 중 단계는 {@code LLM_503}이다. */
    public boolean available() {
        return !disabled
                && mapper.sumPaidTokensSince(LocalDate.now(clock).atStartOfDay()) < dailyTokens;
    }
}
