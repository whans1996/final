package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/** AX-1 AC17: 옛 하루 호출 수 키가 남아 있으면 알아본다 (기동 때 경고만). */
class LegacyBudgetKeyWarningTest {

    @Test
    void AX1_AC17_옛_daily_calls_키가_남아_있으면_찾아낸다() {
        assertThat(new LegacyBudgetKeyWarning(new MockEnvironment()).legacyKeyPresent()).isFalse();
        assertThat(
                        new LegacyBudgetKeyWarning(
                                        new MockEnvironment()
                                                .withProperty("LLM_DAILY_CALL_LIMIT", "1500"))
                                .legacyKeyPresent())
                .isTrue();
    }
}
