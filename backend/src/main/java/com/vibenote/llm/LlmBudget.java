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
 *   <li>오늘(Asia/Seoul) 유료 공급자({@code gms}·{@code gemini}) 호출 행 수 상한 {@code llm.budget.daily-calls}.
 *       성공·실패 행을 모두 센다. 실행기 스레드 수만큼 동시에 들어온 호출은 상한을 몇 건 넘을 수 있다
 * </ul>
 *
 * mock·ollama 행은 세지 않으므로 테스트·로컬은 상한에 걸리지 않는다.
 */
@Component
public class LlmBudget {

    private final boolean disabled;
    private final int dailyCalls;
    private final LlmBudgetMapper mapper;
    private final Clock clock;

    public LlmBudget(
            @Value("${llm.disabled:false}") boolean disabled,
            @Value("${llm.budget.daily-calls:1500}") int dailyCalls,
            LlmBudgetMapper mapper,
            Clock clock) {
        this.disabled = disabled;
        this.dailyCalls = dailyCalls;
        this.mapper = mapper;
        this.clock = clock;
    }

    /** 지금 LLM을 불러도 되는지. 아니면 AI 요청 접수는 503 {@code LLM_001}, 진행 중 단계는 {@code LLM_503}이다. */
    public boolean available() {
        return !disabled && mapper.countPaidSince(LocalDate.now(clock).atStartOfDay()) < dailyCalls;
    }
}
