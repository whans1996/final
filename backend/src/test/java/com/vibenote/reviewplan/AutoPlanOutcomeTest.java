package com.vibenote.reviewplan;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.reviewplan.ReviewPlanService.WrongResult;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * #321: 틀린(면접에서는 빠졌거나 잘못 이해한) 개념 하나의 복습 처리 판정. 퀴즈(L-1c AC4~AC6)와 면접 피드백(I-1b AC5)이 같은 판정을
 * reviewplan에서 가져다 쓴다.
 */
class AutoPlanOutcomeTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 4);

    @Test
    void issue321_넣지_않았으면_NO_CARD이고_날짜가_없다() {
        assertThat(AutoPlanOutcome.forWrong(null, true))
                .isEqualTo(new AutoPlanOutcome(ReviewAction.NO_CARD, null));
    }

    @Test
    void issue321_검수_중_카드면_넣었든_있었든_CARD_PENDING이다() {
        assertThat(AutoPlanOutcome.forWrong(new WrongResult(1L, true, DAY), false))
                .isEqualTo(new AutoPlanOutcome(ReviewAction.CARD_PENDING, DAY));
        assertThat(AutoPlanOutcome.forWrong(new WrongResult(1L, false, DAY), false))
                .isEqualTo(new AutoPlanOutcome(ReviewAction.CARD_PENDING, DAY));
    }

    @Test
    void issue321_공개_카드면_새로_넣었으면_ADDED_있었으면_ALREADY_PLANNED다() {
        assertThat(AutoPlanOutcome.forWrong(new WrongResult(1L, true, DAY), true))
                .isEqualTo(new AutoPlanOutcome(ReviewAction.ADDED, DAY));
        assertThat(AutoPlanOutcome.forWrong(new WrongResult(1L, false, DAY), true))
                .isEqualTo(new AutoPlanOutcome(ReviewAction.ALREADY_PLANNED, DAY));
    }
}
