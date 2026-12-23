package com.vibenote.analysis.level;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** WP-6 F4 AC25 수준 안 맞음 비율. */
class ExplanationStatsServiceTest {

    @Test
    void AC25_비율은_소수_셋째_자리이고_묶음이_없으면_0_1을_넘지_않는다() {
        assertThat(ExplanationStatsService.rate(0, 0)).isZero();
        assertThat(ExplanationStatsService.rate(3, 0)).isZero();
        assertThat(ExplanationStatsService.rate(1, 7)).isEqualTo(0.143);
        assertThat(ExplanationStatsService.rate(1, 5)).isEqualTo(0.2);
        assertThat(ExplanationStatsService.rate(5, 2)).isEqualTo(1.0);
    }
}
