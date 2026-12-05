package com.vibenote.llm;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;

/**
 * {@link LlmConfig}가 조립한 클라이언트를 가장 바깥에서 감싼다 (docs/specs/WP-2-deploy-base.md AC19·AC20, A7). 비상 스위치가
 * 켜졌거나 오늘 유료 호출이 상한에 닿았으면 공급자를 부르지 않고 폴백까지 모두 실패했을 때와 같은 {@code BusinessException(LLM_503)}을 던진다.
 * 그래서 호출자는 지금처럼 그 단계를 FAILED·{@code LLM_503}으로 표시하고, 회원 하루 한도에서 빠진다. 막은 호출은 사용량 로그에 남기지 않는다 (공급자별
 * {@link UsageLoggingLlmClient}보다 바깥이라).
 */
public class GuardedLlmClient implements LlmClient {

    private final LlmClient delegate;
    private final LlmBudget budget;

    public GuardedLlmClient(LlmClient delegate, LlmBudget budget) {
        this.delegate = delegate;
        this.budget = budget;
    }

    /** 감싼 공급자 클라이언트 (조립 검사용). */
    public LlmClient delegate() {
        return delegate;
    }

    @Override
    public LlmResponse complete(LlmRequest request) {
        if (!budget.available()) {
            throw new BusinessException(ErrorCode.LLM_503);
        }
        return delegate.complete(request);
    }
}
