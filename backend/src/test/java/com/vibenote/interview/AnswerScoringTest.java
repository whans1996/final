package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** FR-1e AC56·AC61 항목 점수 계산. */
class AnswerScoringTest {

    private static AnswerClaim claim(ClaimVerdict verdict) {
        return new AnswerClaim("주장", verdict, null, "이유");
    }

    @Test
    void AC56_근거_일치는_SUPPORTED_1_NOT_FOUND_0_5_CONTRADICTED_0_평균_곱하기_5다() {
        assertThat(AnswerScoring.evidence(List.of())).isNull();
        assertThat(AnswerScoring.evidence(null)).isNull();
        assertThat(AnswerScoring.evidence(List.of(claim(ClaimVerdict.SUPPORTED)))).isEqualTo(5.0);
        assertThat(
                        AnswerScoring.evidence(
                                List.of(
                                        claim(ClaimVerdict.SUPPORTED),
                                        claim(ClaimVerdict.NOT_FOUND),
                                        claim(ClaimVerdict.CONTRADICTED))))
                .isEqualTo(2.5);
    }

    @Test
    void AC56_합계는_들어간_항목만_100점으로_환산한다() {
        assertThat(AnswerScoring.total(5.0, 5, 5, 5)).isEqualTo(100);
        assertThat(AnswerScoring.total(null, 3, 3, null)).isEqualTo(60);
        assertThat(AnswerScoring.total(2.5, 1, 0, null)).isEqualTo(23);
        assertThat(AnswerScoring.total(0.0, 0, 0, 0)).isZero();
    }

    @Test
    void AC61_전달력은_음성_답에만_매기고_속도_침묵_군말로_깎는다() {
        AnswerDelivery good = new AnswerDelivery(320, 0, 2);
        assertThat(AnswerScoring.delivery(AnswerSource.TEXT, good)).isNull();
        assertThat(AnswerScoring.delivery(AnswerSource.VOICE, null)).isNull();
        assertThat(AnswerScoring.delivery(AnswerSource.VOICE, new AnswerDelivery(null, null, null)))
                .isNull();
        assertThat(AnswerScoring.delivery(AnswerSource.VOICE, good)).isEqualTo(5);
        // 250 밑 1점, 200 밑 2점
        assertThat(AnswerScoring.delivery(AnswerSource.VOICE, new AnswerDelivery(240, 0, 0)))
                .isEqualTo(4);
        assertThat(AnswerScoring.delivery(AnswerSource.VOICE, new AnswerDelivery(460, 0, 0)))
                .isEqualTo(3);
        // 침묵·군말은 각각 최대 2점
        assertThat(AnswerScoring.delivery(AnswerSource.VOICE, new AnswerDelivery(null, 10, 30)))
                .isEqualTo(1);
        assertThat(AnswerScoring.delivery(AnswerSource.VOICE, new AnswerDelivery(100, 10, 30)))
                .isZero();
        // 4.5는 반올림해 5
        assertThat(AnswerScoring.delivery(AnswerSource.VOICE, new AnswerDelivery(300, 1, 0)))
                .isEqualTo(5);
    }
}
