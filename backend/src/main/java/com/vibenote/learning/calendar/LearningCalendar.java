package com.vibenote.learning.calendar;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 학습 달력·연속 학습 계산 (WP-7 AC23·AC24, G8·P9). DB를 보지 않는 순수 계산이다.
 *
 * <ul>
 *   <li>확인 수 = 퀴즈 답 + 복습 평가. 목표량 이상이면 {@code MET}, 미달이면 읽기가 있을 때 {@code READ}, 아니면 {@code NONE}
 *   <li>쉬는 날: 처음 {@code MET}가 나온 날 뒤의 <b>지난</b> 미달 날(오늘 제외)을 날짜순으로 달마다 {@value
 *       #FREEZES_PER_MONTH}개까지 {@code FREEZE}로 메운다
 *   <li>연속: 오늘이 MET면 오늘부터, 아니면 어제부터 거꾸로 센다. MET는 1일로 세고 FREEZE는 잇기만 하고 세지 않으며 그 밖에서 멈춘다
 *   <li>기념: 오늘 MET이고 연속이 {@link #MILESTONES} 중 하나면 그 수
 * </ul>
 *
 * 목표량은 지금 값을 지난 날에도 똑같이 쓴다.
 */
public final class LearningCalendar {

    public static final int FREEZES_PER_MONTH = 2;
    public static final Set<Integer> MILESTONES = Set.of(3, 7, 14, 30, 50, 100);

    /** 하루 기록. {@code count} = 퀴즈 답 + 복습 평가, {@code reads} = 읽은 카드 수. */
    public record DayActivity(int count, int reads) {}

    /** 계산 결과. {@code statuses}는 가입일~오늘을 날짜순으로 담는다. */
    public record Result(
            Map<LocalDate, DayStatus> statuses,
            Map<LocalDate, Integer> counts,
            int streak,
            int todayCount,
            int freezesLeft,
            Integer milestone) {}

    private LearningCalendar() {}

    public static Result compute(
            LocalDate joinDate, LocalDate today, int dailyGoal, Map<LocalDate, DayActivity> days) {
        Map<LocalDate, DayStatus> statuses = new LinkedHashMap<>();
        Map<LocalDate, Integer> counts = new LinkedHashMap<>();
        Map<YearMonth, Integer> freezesUsed = new HashMap<>();
        boolean metOnce = false;
        for (LocalDate d = joinDate; !d.isAfter(today); d = d.plusDays(1)) {
            DayActivity a = days.getOrDefault(d, new DayActivity(0, 0));
            DayStatus status;
            if (a.count() >= dailyGoal) {
                status = DayStatus.MET;
            } else if (metOnce
                    && d.isBefore(today)
                    && freezesUsed.getOrDefault(YearMonth.from(d), 0) < FREEZES_PER_MONTH) {
                status = DayStatus.FREEZE;
                freezesUsed.merge(YearMonth.from(d), 1, Integer::sum);
            } else {
                status = a.reads() > 0 ? DayStatus.READ : DayStatus.NONE;
            }
            metOnce |= status == DayStatus.MET;
            statuses.put(d, status);
            counts.put(d, a.count());
        }
        int streak = streak(statuses, today, joinDate);
        boolean metToday = statuses.get(today) == DayStatus.MET;
        Integer milestone = metToday && MILESTONES.contains(streak) ? streak : null;
        int freezesLeft = FREEZES_PER_MONTH - freezesUsed.getOrDefault(YearMonth.from(today), 0);
        return new Result(
                statuses, counts, streak, counts.getOrDefault(today, 0), freezesLeft, milestone);
    }

    private static int streak(Map<LocalDate, DayStatus> statuses, LocalDate today, LocalDate join) {
        LocalDate d = statuses.get(today) == DayStatus.MET ? today : today.minusDays(1);
        int streak = 0;
        for (; !d.isBefore(join); d = d.minusDays(1)) {
            DayStatus s = statuses.get(d);
            if (s == DayStatus.MET) {
                streak++;
            } else if (s != DayStatus.FREEZE) {
                break;
            }
        }
        return streak;
    }
}
