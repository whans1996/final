package com.vibenote.learning;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.learning.calendar.LearningCalendar;
import com.vibenote.learning.calendar.LearningCalendar.DayActivity;
import com.vibenote.learning.domain.LearningDayRow;
import com.vibenote.learning.dto.LearningCalendarResponse;
import com.vibenote.learning.dto.LearningHeatmapResponse;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 학습 달력·연속 학습 (WP-7 AC23·AC24). 계산은 {@link LearningCalendar}. */
@Service
public class LearningCalendarService {

    static final String MONTH_MESSAGE = "달은 가입한 달부터 이번 달까지 yyyy-MM으로 입력하세요.";
    static final int HEATMAP_DEFAULT_WEEKS = 12;
    static final int HEATMAP_MAX_WEEKS = 26;
    static final String WEEKS_MESSAGE = "주 수는 1~26 사이의 정수로 입력하세요.";

    private final LearningDayMapper mapper;
    private final UserService userService;
    private final Clock clock;

    public LearningCalendarService(LearningDayMapper mapper, UserService userService, Clock clock) {
        this.mapper = mapper;
        this.userService = userService;
        this.clock = clock;
    }

    /** 가입일~오늘의 달력 계산. 대시보드 요약(연속·오늘 확인 수)도 이것을 쓴다. */
    @Transactional(readOnly = true)
    public LearningCalendar.Result compute(long userId) {
        User user = userService.getActiveMember(userId);
        LocalDate today = LocalDate.now(clock);
        LocalDate join = joinDate(user, today);
        Map<LocalDate, DayActivity> days = new HashMap<>();
        for (LearningDayRow row : mapper.findDays(userId, join, today)) {
            days.put(
                    row.day(),
                    new DayActivity(row.quizCount() + row.reviewCount(), row.readCount()));
        }
        return LearningCalendar.compute(join, today, user.getDailyGoal(), days);
    }

    /**
     * 그달 달력 (AC23). {@code month}가 null이면 이번 달, 형식이 틀리거나 가입한 달 전·이번 달 뒤면 COMMON_400({@code
     * details.month}).
     */
    @Transactional(readOnly = true)
    public LearningCalendarResponse month(long userId, String month) {
        User user = userService.getActiveMember(userId);
        LocalDate today = LocalDate.now(clock);
        YearMonth first = YearMonth.from(joinDate(user, today));
        YearMonth ym = parseMonth(month, first, YearMonth.from(today));
        LearningCalendar.Result r = compute(userId);
        List<LearningCalendarResponse.Day> days =
                r.statuses().entrySet().stream()
                        .filter(e -> YearMonth.from(e.getKey()).equals(ym))
                        .map(
                                e ->
                                        new LearningCalendarResponse.Day(
                                                e.getKey(),
                                                r.counts().get(e.getKey()),
                                                e.getValue()))
                        .toList();
        return new LearningCalendarResponse(
                ym.toString(),
                user.getDailyGoal(),
                r.todayCount(),
                r.streak(),
                r.freezesLeft(),
                r.milestone(),
                ym.isAfter(first),
                days);
    }

    /**
     * 최근 weeks주 히트맵 (AU-1 AC50): (weeks-1)주 전 월요일 ~ 오늘, 퀴즈 답·복습 평가가 있는 날만. {@code weeks}가 null이면
     * 12, 1~26 밖이거나 정수가 아니면 COMMON_400({@code details.weeks}).
     */
    @Transactional(readOnly = true)
    public LearningHeatmapResponse heatmap(long userId, String weeks) {
        userService.getActiveMember(userId);
        int n = parseWeeks(weeks);
        LocalDate today = LocalDate.now(clock);
        LocalDate from =
                today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(n - 1L);
        List<LearningHeatmapResponse.Day> days =
                mapper.findDays(userId, from, today).stream()
                        .filter(r -> r.quizCount() + r.reviewCount() > 0)
                        .map(
                                r ->
                                        new LearningHeatmapResponse.Day(
                                                r.day(), r.quizCount(), r.reviewCount()))
                        .toList();
        return new LearningHeatmapResponse(from, today, days);
    }

    private static int parseWeeks(String weeks) {
        if (weeks == null) {
            return HEATMAP_DEFAULT_WEEKS;
        }
        try {
            int n = Integer.parseInt(weeks.strip());
            if (n >= 1 && n <= HEATMAP_MAX_WEEKS) {
                return n;
            }
        } catch (NumberFormatException e) {
            // 아래에서 400
        }
        throw new BusinessException(ErrorCode.COMMON_400, Map.of("weeks", WEEKS_MESSAGE));
    }

    private static YearMonth parseMonth(String month, YearMonth first, YearMonth current) {
        if (month == null) {
            return current;
        }
        try {
            YearMonth ym = YearMonth.parse(month);
            if (!ym.isBefore(first) && !ym.isAfter(current)) {
                return ym;
            }
        } catch (DateTimeParseException e) {
            // 아래에서 400
        }
        throw new BusinessException(ErrorCode.COMMON_400, Map.of("month", MONTH_MESSAGE));
    }

    /** 가입일 (KST). 시계를 되돌린 테스트처럼 오늘보다 늦으면 오늘로 본다. */
    private static LocalDate joinDate(User user, LocalDate today) {
        LocalDate join = user.getCreatedAt().atZone(ClockConfig.ZONE).toLocalDate();
        return join.isAfter(today) ? today : join;
    }
}
