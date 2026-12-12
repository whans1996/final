package com.vibenote.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * NT-2 AC9·AC10: 개인 주간 학습 요약 알림 작업 (docs/specs/NT-2-a-notifications.md). 지난주 = 12/07(월)~12/13(일).
 */
class WeeklySummaryNotificationJobTest extends NotificationJobTestSupport {

    private static final LocalDate LAST_MONDAY = LocalDate.of(2026, 12, 7);
    private static final LocalDate LAST_SUNDAY = LocalDate.of(2026, 12, 13);

    @Autowired WeeklySummaryNotificationJob job;

    @Test
    void AC9_지난주_분석_퀴즈_복습을_센_요약을_넣고_경계_밖과_실패_삭제_분석은_세지_않는다() {
        long u = user("nt2week");
        analysis(u, "DONE", LAST_MONDAY.atStartOfDay(), false);
        analysis(u, "DONE", LAST_SUNDAY.atTime(23, 59, 59), false);
        analysis(u, "DONE", TODAY.atStartOfDay(), false);
        analysis(u, "DONE", LAST_MONDAY.minusDays(1).atTime(23, 59, 59), false);
        analysis(u, "FAILED", LAST_MONDAY.atTime(12, 0), false);
        analysis(u, "DONE", LAST_MONDAY.atTime(12, 0), true);
        learningDay(u, LAST_MONDAY, 10, 3);
        learningDay(u, LAST_SUNDAY, 5, 5);
        learningDay(u, TODAY, 99, 99);
        learningDay(u, LAST_MONDAY.minusDays(1), 99, 99);

        job.run();

        assertThat(rows(u, "WEEKLY_SUMMARY"))
                .singleElement()
                .satisfies(
                        n -> {
                            assertThat(n.get("message"))
                                    .isEqualTo("지난주 학습 요약 · 분석 2개 · 퀴즈 15문항 · 복습 8장");
                            assertThat(n.get("link")).isEqualTo("/dashboard");
                            assertThat(n.get("actor_id")).isNull();
                        });
    }

    @Test
    void AC9_세_값이_모두_0이면_없고_0인_항목은_0으로_남는다() {
        long idle = user("nt2week");
        learningDay(idle, LAST_SUNDAY, 0, 0);
        analysis(idle, "DONE", TODAY.atTime(1, 0), false);
        long reviewer = user("nt2week");
        learningDay(reviewer, LAST_SUNDAY, 0, 1);
        long withdrawn = user("nt2week");
        learningDay(withdrawn, LAST_SUNDAY, 3, 0);
        withdraw(withdrawn);

        job.run();

        assertThat(messages(idle, "WEEKLY_SUMMARY")).isEmpty();
        assertThat(messages(reviewer, "WEEKLY_SUMMARY"))
                .containsExactly("지난주 학습 요약 · 분석 0개 · 퀴즈 0문항 · 복습 1장");
        assertThat(messages(withdrawn, "WEEKLY_SUMMARY")).isEmpty();
    }

    @Test
    void AC10_같은_주에_다시_돌면_새로_넣지_않고_지난주_요약은_막지_않는다() {
        long u = user("nt2week");
        learningDay(u, LAST_SUNDAY, 1, 0);
        long lastWeek = insertNotification(u, "WEEKLY_SUMMARY", LAST_MONDAY.atTime(8, 0), null);

        job.run();
        job.run();

        assertThat(messages(u, "WEEKLY_SUMMARY")).hasSize(2);
        assertThat(readAt(lastWeek)).isNull();
    }

    @Test
    void AC10_한_회원_처리가_실패해도_나머지는_요약을_받는다() {
        long a = user("nt2week");
        long b = user("nt2week");
        learningDay(a, LAST_SUNDAY, 1, 0);
        learningDay(b, LAST_SUNDAY, 1, 0);
        doThrow(new IllegalStateException("실패"))
                .when(notificationService)
                .notifyOnceSince(eq(a), any(), anyString(), anyString(), any(), anyBoolean());

        job.run();

        assertThat(messages(a, "WEEKLY_SUMMARY")).isEmpty();
        assertThat(messages(b, "WEEKLY_SUMMARY")).hasSize(1);
    }
}
