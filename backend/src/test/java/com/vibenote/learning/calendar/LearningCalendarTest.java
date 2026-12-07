package com.vibenote.learning.calendar;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.learning.calendar.LearningCalendar.DayActivity;
import com.vibenote.learning.calendar.LearningCalendar.Result;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** WP-7 AC23·AC24 학습 달력 계산 (spec 표의 예 그대로). */
class LearningCalendarTest {

    private static final LocalDate DEC1 = LocalDate.of(2026, 12, 1);

    /** 12/01부터 {@code counts[i]}. {@code readDays}는 읽기가 있는 날 (1부터). */
    private static Map<LocalDate, DayActivity> days(int[] counts, int... readDays) {
        Map<LocalDate, DayActivity> map = new HashMap<>();
        for (int i = 0; i < counts.length; i++) {
            int day = i + 1;
            boolean read = java.util.Arrays.stream(readDays).anyMatch(r -> r == day);
            map.put(DEC1.plusDays(i), new DayActivity(counts[i], read ? 1 : 0));
        }
        return map;
    }

    @Test
    void WP7_AC23_쉬는_날은_첫_MET_뒤_지난_미달_날을_날짜순으로_그달_2개까지_메운다() {
        Result r =
                LearningCalendar.compute(
                        DEC1,
                        LocalDate.of(2026, 12, 9),
                        3,
                        days(new int[] {3, 0, 4, 1, 3, 3, 0, 2, 0}, 4, 8));

        assertThat(List.copyOf(r.statuses().values()))
                .containsExactly(
                        DayStatus.MET,
                        DayStatus.FREEZE,
                        DayStatus.MET,
                        DayStatus.FREEZE,
                        DayStatus.MET,
                        DayStatus.MET,
                        DayStatus.NONE,
                        DayStatus.READ,
                        DayStatus.NONE);
        assertThat(r.streak()).isZero();
        assertThat(r.todayCount()).isZero();
        assertThat(r.freezesLeft()).isZero();
        assertThat(r.milestone()).isNull();
    }

    @Test
    void WP7_AC23_쉬는_날은_잇기만_하고_세지_않는다() {
        Result r =
                LearningCalendar.compute(
                        DEC1,
                        LocalDate.of(2026, 12, 9),
                        3,
                        days(new int[] {3, 0, 4, 1, 3, 3, 3, 3, 0}, 4));

        assertThat(r.streak()).isEqualTo(6);
        assertThat(r.statuses().get(LocalDate.of(2026, 12, 9))).isEqualTo(DayStatus.NONE);
    }

    @Test
    void WP7_AC23_첫_MET_전의_미달_날과_오늘은_메우지_않고_달이_바뀌면_다시_2개() {
        LocalDate join = LocalDate.of(2026, 11, 28);
        Map<LocalDate, DayActivity> map = new HashMap<>();
        map.put(LocalDate.of(2026, 11, 29), new DayActivity(3, 0));
        // 11/30·12/01·12/02·12/03 미달, 12/04 MET, 오늘 12/05 미달
        map.put(LocalDate.of(2026, 12, 4), new DayActivity(5, 0));

        Result r = LearningCalendar.compute(join, LocalDate.of(2026, 12, 5), 3, map);

        assertThat(r.statuses().get(join)).isEqualTo(DayStatus.NONE); // 첫 MET 전
        assertThat(r.statuses().get(LocalDate.of(2026, 11, 30))).isEqualTo(DayStatus.FREEZE);
        assertThat(r.statuses().get(LocalDate.of(2026, 12, 1))).isEqualTo(DayStatus.FREEZE);
        assertThat(r.statuses().get(LocalDate.of(2026, 12, 2))).isEqualTo(DayStatus.FREEZE);
        assertThat(r.statuses().get(LocalDate.of(2026, 12, 3))).isEqualTo(DayStatus.NONE);
        assertThat(r.statuses().get(LocalDate.of(2026, 12, 5))).isEqualTo(DayStatus.NONE);
        assertThat(r.freezesLeft()).isZero();
        assertThat(r.streak()).isEqualTo(1); // 어제 12/04부터, 12/03 NONE에서 멈춤
    }

    @Test
    void WP7_AC24_오늘_목표를_채워_연속이_7일이_되면_milestone_7() {
        Result r =
                LearningCalendar.compute(
                        DEC1, LocalDate.of(2026, 12, 7), 2, days(new int[] {2, 2, 2, 2, 2, 2, 2}));

        assertThat(r.streak()).isEqualTo(7);
        assertThat(r.todayCount()).isEqualTo(2);
        assertThat(r.milestone()).isEqualTo(7);
        assertThat(r.freezesLeft()).isEqualTo(2);
    }

    @Test
    void WP7_AC24_오늘_미달이면_어제까지_연속이_7이어도_milestone은_없다() {
        Result r =
                LearningCalendar.compute(
                        DEC1,
                        LocalDate.of(2026, 12, 8),
                        2,
                        days(new int[] {2, 2, 2, 2, 2, 2, 2, 1}));

        assertThat(r.streak()).isEqualTo(7);
        assertThat(r.milestone()).isNull();
    }
}
