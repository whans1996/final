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
 *   <li>쉬는 날 (#464 AC6): 어제부터 거꾸로 미달 날이 이어진 공백을 찾고, 왼쪽이 {@code MET}인 공백(첫 MET 전 공백은 빼고)을 통째로 메울 수
 *       있으면(그 공백 날들의 달마다 남은 수 {@value #FREEZES_PER_MONTH}개 안) 모두 {@code FREEZE}로 메운다. 통째로 못 메우는 공백은
 *       하나도 쓰지 않는다. 그래서 연속을 이을 수 있는 최근 공백이 먼저 쓴다
 *   <li>연속: 오늘이 MET면 오늘부터, 아니면 어제부터 거꾸로 센다. MET는 1일로 세고 FREEZE는 잇기만 하고 세지 않으며 그 밖에서 멈춘다
 *   <li>기념: 오늘 MET이고 연속이 {@link #MILESTONES} 중 하나면 그 수
 * </ul>
 *
 * 목표량은 지금 값을 지난 날에도 똑같이 쓴다.
 */
public final class LearningCalendar {

    public static final int FREEZES_PER_MONTH = 2;

    /** 축하는 7일 연속만 (FR-1g AC83, 기획서 7.12 결정 21). 3·14·30일 등 다른 마일스톤 연출은 끈다. */
    public static final Set<Integer> MILESTONES = Set.of(7);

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
        for (LocalDate d = joinDate; !d.isAfter(today); d = d.plusDays(1)) {
            DayActivity a = days.getOrDefault(d, new DayActivity(0, 0));
            DayStatus status;
            if (a.count() >= dailyGoal) {
                status = DayStatus.MET;
            } else {
                status = a.reads() > 0 ? DayStatus.READ : DayStatus.NONE;
            }
            statuses.put(d, status);
            counts.put(d, a.count());
        }
        // 어제부터 거꾸로 공백(미달 날이 이어진 구간)을 찾아 통째로 메울 수 있을 때만 메운다
        LocalDate d = today.minusDays(1);
        while (!d.isBefore(joinDate)) {
            if (statuses.get(d) == DayStatus.MET) {
                d = d.minusDays(1);
                continue;
            }
            LocalDate end = d;
            while (!d.isBefore(joinDate) && statuses.get(d) != DayStatus.MET) {
                d = d.minusDays(1);
            }
            if (d.isBefore(joinDate)) {
                break; // 첫 MET 전 공백
            }
            Map<YearMonth, Integer> need = new HashMap<>();
            for (LocalDate g = d.plusDays(1); !g.isAfter(end); g = g.plusDays(1)) {
                need.merge(YearMonth.from(g), 1, Integer::sum);
            }
            boolean fits =
                    need.entrySet().stream()
                            .allMatch(
                                    e ->
                                            freezesUsed.getOrDefault(e.getKey(), 0) + e.getValue()
                                                    <= FREEZES_PER_MONTH);
            if (fits) {
                need.forEach((month, n) -> freezesUsed.merge(month, n, Integer::sum));
                for (LocalDate g = d.plusDays(1); !g.isAfter(end); g = g.plusDays(1)) {
                    statuses.put(g, DayStatus.FREEZE);
                }
            }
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
