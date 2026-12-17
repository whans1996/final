package com.vibenote.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * AX-1 AC17: 하루 호출 수 상한 {@code llm.budget.daily-calls}(LLM_DAILY_CALL_LIMIT)는 토큰 예산 {@code
 * llm.budget.daily-tokens}로 바뀌었다. 배포 .env에 옛 키가 남아 있으면 기동 때 경고만 남긴다 (쓰지 않는다).
 */
@Component
class LegacyBudgetKeyWarning implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(LegacyBudgetKeyWarning.class);

    private final Environment environment;

    LegacyBudgetKeyWarning(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (legacyKeyPresent()) {
            log.warn(
                    "llm.budget.daily-calls(LLM_DAILY_CALL_LIMIT)는 더 쓰지 않습니다. 하루 예산은"
                            + " llm.budget.daily-tokens(LLM_DAILY_TOKEN_LIMIT)로 정하세요 (AX-1)");
        }
    }

    boolean legacyKeyPresent() {
        return environment.containsProperty("llm.budget.daily-calls")
                || environment.containsProperty("LLM_DAILY_CALL_LIMIT");
    }
}
