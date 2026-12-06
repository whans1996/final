package com.vibenote.reviewplan;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** WP-7 AC1·AC3·AC6 간격 계산 (docs/specs/WP-7-learning-loop.md 1.2절). */
class ReviewScheduleTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    @Test
    void WP7_AC1_평가마다_다음_단계를_정한다() {
        assertThat(ReviewSchedule.nextStep(2, ReviewGrade.AGAIN)).isZero();
        assertThat(ReviewSchedule.nextStep(2, ReviewGrade.HARD)).isEqualTo(2);
        assertThat(ReviewSchedule.nextStep(2, ReviewGrade.GOOD)).isEqualTo(3);
        assertThat(ReviewSchedule.nextStep(2, ReviewGrade.EASY)).isEqualTo(4);
        assertThat(ReviewSchedule.nextStep(4, ReviewGrade.GOOD)).isEqualTo(4);
        assertThat(ReviewSchedule.nextStep(3, ReviewGrade.EASY)).isEqualTo(4);
        assertThat(ReviewSchedule.nextStep(0, ReviewGrade.HARD)).isZero();
    }

    @Test
    void WP7_AC1_다음_날짜는_오늘_더하기_새_단계의_간격이다() {
        assertThat(ReviewSchedule.nextDate(TODAY, 0, null)).isEqualTo("2026-12-08");
        assertThat(ReviewSchedule.nextDate(TODAY, 1, null)).isEqualTo("2026-12-10");
        assertThat(ReviewSchedule.nextDate(TODAY, 2, null)).isEqualTo("2026-12-14");
        assertThat(ReviewSchedule.nextDate(TODAY, 3, null)).isEqualTo("2026-12-21");
        assertThat(ReviewSchedule.nextDate(TODAY, 4, null)).isEqualTo("2027-01-06");
    }

    @Test
    void WP7_AC3_네_버튼의_다음_날짜를_한_번에_계산한다() {
        Map<ReviewGrade, LocalDate> dates = ReviewSchedule.preview(TODAY, 2, null);
        assertThat(dates)
                .containsExactly(
                        Map.entry(ReviewGrade.AGAIN, LocalDate.of(2026, 12, 8)),
                        Map.entry(ReviewGrade.HARD, LocalDate.of(2026, 12, 14)),
                        Map.entry(ReviewGrade.GOOD, LocalDate.of(2026, 12, 21)),
                        Map.entry(ReviewGrade.EASY, LocalDate.of(2027, 1, 6)));
    }

    @Test
    void WP7_AC6_목표일_이후면_목표일_전날로_당긴다() {
        LocalDate target = LocalDate.of(2026, 12, 15);
        assertThat(ReviewSchedule.nextDate(TODAY, 3, target)).isEqualTo("2026-12-14");
        assertThat(ReviewSchedule.nextDate(TODAY, 4, target)).isEqualTo("2026-12-14");
        // 목표일 전이면 그대로
        assertThat(ReviewSchedule.nextDate(TODAY, 1, target)).isEqualTo("2026-12-10");
    }

    @Test
    void WP7_AC6_목표일이_내일이하이거나_지났으면_당기지_않는다() {
        // 전날이 오늘이라 당길 곳이 없다
        assertThat(ReviewSchedule.nextDate(TODAY, 2, TODAY.plusDays(1))).isEqualTo("2026-12-14");
        assertThat(ReviewSchedule.nextDate(TODAY, 2, TODAY)).isEqualTo("2026-12-14");
        assertThat(ReviewSchedule.nextDate(TODAY, 2, TODAY.minusDays(3))).isEqualTo("2026-12-14");
        // 전날이 내일이면 내일로
        assertThat(ReviewSchedule.nextDate(TODAY, 2, TODAY.plusDays(2))).isEqualTo("2026-12-08");
    }
}
