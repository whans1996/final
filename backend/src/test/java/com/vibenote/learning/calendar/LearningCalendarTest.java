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

    /** {@code start}부터 {@code counts[i]}, 읽기 없음. */
    private static Map<LocalDate, DayActivity> daysFrom(LocalDate start, int[] counts) {
        Map<LocalDate, DayActivity> map = new HashMap<>();
        for (int i = 0; i < counts.length; i++) {
            map.put(start.plusDays(i), new DayActivity(counts[i], 0));
        }
        return map;
    }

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
    void 이슈464_AC6_공백이_세_번이면_연속을_끊는_최근_공백부터_메우고_못_메우는_옛_공백은_그대로다() {
        Result r =
                LearningCalendar.compute(
                        DEC1,
                        LocalDate.of(2026, 12, 9),
                        3,
                        days(new int[] {3, 0, 4, 1, 3, 3, 0, 2, 0}, 4, 8));

        // 공백 {2}·{4}·{7,8}: 어제 쪽 {7,8}에 2개를 쓰고 남은 게 없어 {4}·{2}는 그대로
        assertThat(List.copyOf(r.statuses().values()))
                .containsExactly(
                        DayStatus.MET,
                        DayStatus.NONE,
                        DayStatus.MET,
                        DayStatus.READ,
                        DayStatus.MET,
                        DayStatus.MET,
                        DayStatus.FREEZE,
                        DayStatus.FREEZE,
                        DayStatus.NONE);
        assertThat(r.streak()).isEqualTo(2); // 12/8·12/7 쉬는 날을 건너 12/6·12/5, 12/4 READ에서 멈춤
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
    void WP7_AC23_첫_MET_전의_미달_날과_오늘은_메우지_않고_달을_걸친_공백은_달마다_2개_안이면_메운다() {
        LocalDate join = LocalDate.of(2026, 11, 28);
        Map<LocalDate, DayActivity> map = new HashMap<>();
        map.put(LocalDate.of(2026, 11, 29), new DayActivity(3, 0));
        // 11/30·12/01·12/02 미달(11월 1개·12월 2개), 12/03·12/04 MET, 오늘 12/05 미달
        map.put(LocalDate.of(2026, 12, 3), new DayActivity(3, 0));
        map.put(LocalDate.of(2026, 12, 4), new DayActivity(5, 0));

        Result r = LearningCalendar.compute(join, LocalDate.of(2026, 12, 5), 3, map);

        assertThat(r.statuses().get(join)).isEqualTo(DayStatus.NONE); // 첫 MET 전
        assertThat(r.statuses().get(LocalDate.of(2026, 11, 30))).isEqualTo(DayStatus.FREEZE);
        assertThat(r.statuses().get(LocalDate.of(2026, 12, 1))).isEqualTo(DayStatus.FREEZE);
        assertThat(r.statuses().get(LocalDate.of(2026, 12, 2))).isEqualTo(DayStatus.FREEZE);
        assertThat(r.statuses().get(LocalDate.of(2026, 12, 5))).isEqualTo(DayStatus.NONE);
        assertThat(r.freezesLeft()).isZero();
        assertThat(r.streak()).isEqualTo(3); // 12/04·12/03, 쉬는 날 셋을 건너 11/29
    }

    @Test
    void 이슈464_AC6_그달_남은_수보다_긴_공백은_하나도_메우지_않는다() {
        LocalDate join = LocalDate.of(2026, 11, 28);
        Map<LocalDate, DayActivity> map = new HashMap<>();
        map.put(LocalDate.of(2026, 11, 29), new DayActivity(3, 0));
        // 11/30~12/03 미달(12월 3개 > 2), 12/04 MET, 오늘 12/05 미달
        map.put(LocalDate.of(2026, 12, 4), new DayActivity(5, 0));

        Result r = LearningCalendar.compute(join, LocalDate.of(2026, 12, 5), 3, map);

        assertThat(r.statuses().values()).doesNotContain(DayStatus.FREEZE);
        assertThat(r.freezesLeft()).isEqualTo(2);
        assertThat(r.streak()).isEqualTo(1);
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

    @Test
    void FR1g_AC83_연속_3일_14일_30일은_축하하지_않고_7일만_축하한다() {
        for (int n : new int[] {3, 14, 30, 50, 100}) {
            int[] counts = new int[n];
            java.util.Arrays.fill(counts, 2);
            Result r =
                    LearningCalendar.compute(
                            LocalDate.of(2026, 8, 1),
                            LocalDate.of(2026, 8, 1).plusDays(n - 1),
                            2,
                            daysFrom(LocalDate.of(2026, 8, 1), counts));
            assertThat(r.streak()).isEqualTo(n);
            assertThat(r.milestone()).as("연속 %d일", n).isNull();
        }
    }
}
