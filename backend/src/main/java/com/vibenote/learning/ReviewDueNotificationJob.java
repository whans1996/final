package com.vibenote.learning;

import com.vibenote.notification.NotificationService;
import com.vibenote.notification.NotificationType;
import com.vibenote.reviewplan.ReviewPlanService;
import com.vibenote.reviewplan.domain.DueCount;
import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 오늘 복습할 카드 알림 (NT-2 AC5~AC8, 확장 계획 U4). 매일 한 번 복습할 공개 카드가 있는 활성 회원에게 하루 1개를 넣고, 어제 것은 읽음으로 바꾼다.
 * 회원마다 따로 트랜잭션이라 한 명이 실패해도 나머지는 받는다.
 */
@Component
public class ReviewDueNotificationJob {

    private static final Logger log = LoggerFactory.getLogger(ReviewDueNotificationJob.class);

    private final ReviewPlanService reviewPlanService;
    private final NotificationService notificationService;
    private final Clock clock;

    public ReviewDueNotificationJob(
            ReviewPlanService reviewPlanService,
            NotificationService notificationService,
            Clock clock) {
        this.reviewPlanService = reviewPlanService;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /**
     * 기본 매일 08:00(Asia/Seoul). {@code notification.review-due-cron}이 {@code -}이면 돌지 않는다 (통합 테스트).
     */
    @Scheduled(cron = "${notification.review-due-cron:0 0 8 * * *}", zone = "Asia/Seoul")
    public void run() {
        LocalDate today = LocalDate.now(clock);
        int sent = 0;
        for (DueCount due : reviewPlanService.findDueCounts(today)) {
            try {
                if (notificationService.notifyOnceSince(
                        due.userId(),
                        NotificationType.REVIEW_DUE,
                        "오늘 복습할 카드가 " + due.count() + "장 있어요",
                        "/review",
                        today.atStartOfDay(),
                        true)) {
                    sent++;
                }
            } catch (RuntimeException e) {
                log.warn("회원 {}에게 복습 알림을 넣지 못함", due.userId(), e);
            }
        }
        if (sent > 0) {
            log.info("오늘 복습 알림 {}개를 넣었다", sent);
        }
    }
}
