package com.vibenote.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** NT-2 AC5~AC8: 오늘 복습할 카드 알림 작업 (docs/specs/NT-2-a-notifications.md). */
class ReviewDueNotificationJobTest extends NotificationJobTestSupport {

    @Autowired ReviewDueNotificationJob job;

    @Test
    void AC5_복습할_공개_카드가_있는_활성_회원에게만_밀린_것과_오늘_것을_센_알림을_넣는다() {
        long u = user("nt2due");
        plan(u, "PUBLISHED", TODAY.minusDays(2), "TODO");
        plan(u, "PUBLISHED", TODAY.minusDays(1), "TODO");
        plan(u, "PUBLISHED", TODAY, "TODO");
        plan(u, "PUBLISHED", TODAY.plusDays(1), "TODO");
        plan(u, "HIDDEN", TODAY.minusDays(1), "TODO");
        plan(u, "PUBLISHED", TODAY.minusDays(1), "DONE");
        long v = user("nt2due");
        plan(v, "PUBLISHED", TODAY.plusDays(3), "TODO");
        long withdrawn = user("nt2due");
        plan(withdrawn, "PUBLISHED", TODAY, "TODO");
        withdraw(withdrawn);
        long muted = user("nt2due");
        plan(muted, "PUBLISHED", TODAY, "TODO");
        mute(muted, "REVIEW_DUE");

        job.run();

        assertThat(rows(u, "REVIEW_DUE"))
                .singleElement()
                .satisfies(
                        n -> {
                            assertThat(n.get("message")).isEqualTo("오늘 복습할 카드가 3장 있어요");
                            assertThat(n.get("link")).isEqualTo("/review");
                            assertThat(n.get("actor_id")).isNull();
                        });
        assertThat(messages(v, "REVIEW_DUE")).isEmpty();
        assertThat(messages(withdrawn, "REVIEW_DUE")).isEmpty();
        assertThat(messages(muted, "REVIEW_DUE")).isEmpty();
    }

    @Test
    void AC6_같은_날_다시_돌면_새로_넣지_않는다() {
        long u = user("nt2due");
        plan(u, "PUBLISHED", TODAY, "TODO");

        job.run();
        job.run();

        assertThat(messages(u, "REVIEW_DUE")).hasSize(1);
    }

    @Test
    void AC6_오늘_0시_이후_이미_있으면_넣지_않는다() {
        long u = user("nt2due");
        plan(u, "PUBLISHED", TODAY, "TODO");
        insertNotification(u, "REVIEW_DUE", TODAY.atStartOfDay(), null);

        job.run();

        assertThat(messages(u, "REVIEW_DUE")).hasSize(1);
    }

    @Test
    void AC7_새로_넣으면_어제_만든_안_읽은_복습_알림은_읽음이_되고_다른_종류는_그대로다() {
        long u = user("nt2due");
        plan(u, "PUBLISHED", TODAY, "TODO");
        long yesterday = insertNotification(u, "REVIEW_DUE", NOW.minusDays(1), null);
        long other = insertNotification(u, "COMMENT", NOW.minusDays(1), null);
        long idle = user("nt2due");
        long idleYesterday = insertNotification(idle, "REVIEW_DUE", NOW.minusDays(1), null);

        job.run();

        assertThat(readAt(yesterday)).isEqualTo(NOW);
        assertThat(readAt(other)).isNull();
        assertThat(readAt(idleYesterday)).isNull();
        Map<String, Object> today = rows(u, "REVIEW_DUE").get(1);
        assertThat(today.get("read_at")).isNull();
    }

    @Test
    void AC8_한_회원_처리가_실패해도_나머지는_알림을_받는다() {
        long a = user("nt2due");
        long b = user("nt2due");
        long c = user("nt2due");
        plan(a, "PUBLISHED", TODAY, "TODO");
        plan(b, "PUBLISHED", TODAY, "TODO");
        plan(c, "PUBLISHED", TODAY, "TODO");
        doThrow(new IllegalStateException("실패"))
                .when(notificationService)
                .notifyOnceSince(eq(b), any(), anyString(), anyString(), any(), anyBoolean());

        job.run();

        assertThat(messages(a, "REVIEW_DUE")).hasSize(1);
        assertThat(messages(b, "REVIEW_DUE")).isEmpty();
        assertThat(messages(c, "REVIEW_DUE")).hasSize(1);
    }
}
