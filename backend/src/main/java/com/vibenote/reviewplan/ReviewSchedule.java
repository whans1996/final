package com.vibenote.reviewplan;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/**
 * 간격 복습 계산 (WP-7 AC1·AC3·AC6). 단계 0~4의 간격은 1·3·7·14·30일이다. 다음 날짜가 목표일(면접일) 이후면 목표일 전날로 당긴다 (그날이
 * 오늘보다 뒤일 때만).
 */
public final class ReviewSchedule {

    /** 단계별 간격(일). */
    static final int[] INTERVALS = {1, 3, 7, 14, 30};

    static final int MAX_STEP = INTERVALS.length - 1;

    private ReviewSchedule() {}

    /** 평가 뒤의 새 단계. 저장된 단계가 범위 밖이면 범위 안으로 본다. */
    public static int nextStep(int step, ReviewGrade grade) {
        int current = Math.max(0, Math.min(step, MAX_STEP));
        return switch (grade) {
            case AGAIN -> 0;
            case HARD -> current;
            case GOOD -> Math.min(current + 1, MAX_STEP);
            case EASY -> Math.min(current + 2, MAX_STEP);
        };
    }

    /** 새 단계의 다음 복습 날짜. {@code targetDate}가 있으면 그 전날을 넘지 않는다 (전날이 오늘 이후일 때만). */
    public static LocalDate nextDate(LocalDate today, int newStep, LocalDate targetDate) {
        LocalDate date = today.plusDays(INTERVALS[Math.max(0, Math.min(newStep, MAX_STEP))]);
        if (targetDate != null) {
            LocalDate cap = targetDate.minusDays(1);
            if (cap.isAfter(today) && date.isAfter(cap)) {
                return cap;
            }
        }
        return date;
    }

    /** 네 버튼의 다음 날짜 (AGAIN·HARD·GOOD·EASY 순). */
    public static Map<ReviewGrade, LocalDate> preview(
            LocalDate today, int step, LocalDate targetDate) {
        Map<ReviewGrade, LocalDate> dates = new EnumMap<>(ReviewGrade.class);
        for (ReviewGrade grade : ReviewGrade.values()) {
            dates.put(grade, nextDate(today, nextStep(step, grade), targetDate));
        }
        return dates;
    }
}
