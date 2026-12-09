package com.vibenote.learning;

import com.vibenote.learning.domain.WeeklySummaryRow;
import com.vibenote.notification.NotificationService;
import com.vibenote.notification.NotificationType;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 개인 주간 학습 요약 알림 (NT-2 AC9·AC10, 확장 계획 P8). 매주 한 번 지난주(월~일, Asia/Seoul)에 분석·퀴즈·복습 중 하나라도 있는 활성 회원에게
 * 한 주 1개를 넣는다. 회원마다 따로 트랜잭션이다.
 */
@Component
public class WeeklySummaryNotificationJob {

    private static final Logger log = LoggerFactory.getLogger(WeeklySummaryNotificationJob.class);

    private final LearningDayService learningDayService;
    private final NotificationService notificationService;
    private final Clock clock;

    public WeeklySummaryNotificationJob(
            LearningDayService learningDayService,
            NotificationService notificationService,
            Clock clock) {
        this.learningDayService = learningDayService;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /**
     * 기본 월요일 08:00(Asia/Seoul). {@code notification.weekly-summary-cron}이 {@code -}이면 돌지 않는다 (통합
     * 테스트).
     */
    @Scheduled(cron = "${notification.weekly-summary-cron:0 0 8 * * MON}", zone = "Asia/Seoul")
    public void run() {
        LocalDate thisMonday =
                LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate lastMonday = thisMonday.minusWeeks(1);
        int sent = 0;
        for (WeeklySummaryRow row :
                learningDayService.findWeeklySummaries(lastMonday, thisMonday.minusDays(1))) {
            try {
                if (notificationService.notifyOnceSince(
                        row.userId(),
                        NotificationType.WEEKLY_SUMMARY,
                        "지난주 학습 요약 · 분석 "
                                + row.analyses()
                                + "개 · 퀴즈 "
                                + row.quizzes()
                                + "문항 · 복습 "
                                + row.reviews()
                                + "장",
                        "/dashboard",
                        thisMonday.atStartOfDay(),
                        false)) {
                    sent++;
                }
            } catch (RuntimeException e) {
                log.warn("회원 {}에게 주간 요약 알림을 넣지 못함", row.userId(), e);
            }
        }
        if (sent > 0) {
            log.info("주간 학습 요약 알림 {}개를 넣었다", sent);
        }
    }
}
