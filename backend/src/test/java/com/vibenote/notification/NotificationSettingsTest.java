package com.vibenote.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** WP-3 알림 종류별 끄기 (docs/specs/WP-3-account-notice.md AC27·AC28, I11). */
@Transactional
class NotificationSettingsTest extends NotificationTestSupport {

    static final String URL = "/api/users/me/notification-settings";

    @Autowired PlatformTransactionManager txManager;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void AC28_알림_끄기와_탈퇴가_겹치면_탈퇴한_회원의_설정이_남지_않는다() throws Exception {
        long me = insertUser("wp3race");
        CountDownLatch locked = new CountDownLatch(1);
        try {
            // T1: 탈퇴처럼 회원 행을 잠그고, 끄기 요청이 활성 확인을 마칠 시간을 준 뒤 탈퇴 처리·설정 삭제를 커밋한다 (Codex 리뷰)
            CompletableFuture<Void> withdraw =
                    CompletableFuture.runAsync(
                            () ->
                                    new TransactionTemplate(txManager)
                                            .executeWithoutResult(
                                                    s -> {
                                                        jdbc.queryForList(
                                                                "SELECT id FROM users WHERE id = ?"
                                                                        + " FOR UPDATE",
                                                                me);
                                                        locked.countDown();
                                                        pause(800);
                                                        jdbc.update(
                                                                "UPDATE users SET status ="
                                                                    + " 'WITHDRAWN' WHERE id = ?",
                                                                me);
                                                        jdbc.update(
                                                                "DELETE FROM notification_mutes"
                                                                        + " WHERE user_id = ?",
                                                                me);
                                                    }));
            assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();

            int status =
                    update(me, "{\"type\":\"FOLLOW\",\"enabled\":false}")
                            .andReturn()
                            .getResponse()
                            .getStatus();
            withdraw.get(30, TimeUnit.SECONDS);

            assertThat(status).isEqualTo(401);
            assertThat(
                            jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM notification_mutes WHERE user_id = ?",
                                    Integer.class,
                                    me))
                    .isZero();
        } finally {
            jdbc.update("DELETE FROM notification_mutes WHERE user_id = ?", me);
            jdbc.update("DELETE FROM users WHERE id = ?", me);
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    ResultActions update(long userId, String json) throws Exception {
        return mockMvc.perform(
                put(URL).header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json));
    }

    int notifications(long recipientId, NotificationType type) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE recipient_id = ? AND type = ?",
                Integer.class,
                recipientId,
                type.name());
    }

    @Test
    void AC27_모든_종류가_기본_켜짐으로_온다() throws Exception {
        long me = insertUser("wp3set");

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settings.length()").value(NotificationType.values().length))
                .andExpect(
                        jsonPath("$.settings[0].type").value(NotificationType.values()[0].name()))
                .andExpect(jsonPath("$.settings[?(@.enabled == false)]").isEmpty());
    }

    @Test
    void AC28_끈_종류는_만들어지지_않고_다른_종류는_그대로이며_다시_켜면_온다() throws Exception {
        long me = insertUser("wp3set");
        long actor = insertUser("wp3actor");

        update(me, "{\"type\":\"FOLLOW\",\"enabled\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settings[?(@.type == 'FOLLOW')].enabled").value(false))
                .andExpect(jsonPath("$.settings[?(@.type == 'COMMENT')].enabled").value(true));
        // 같은 값을 다시 보내도 된다 (멱등)
        update(me, "{\"type\":\"FOLLOW\",\"enabled\":false}").andExpect(status().isOk());

        notificationService.notify(me, NotificationType.FOLLOW, actor, "팔로우했습니다.", "/users/1");
        notificationService.notify(me, NotificationType.COMMENT, actor, "댓글을 남겼습니다.", "/posts/1");
        assertThat(notifications(me, NotificationType.FOLLOW)).isZero();
        assertThat(notifications(me, NotificationType.COMMENT)).isEqualTo(1);

        update(me, "{\"type\":\"FOLLOW\",\"enabled\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settings[?(@.type == 'FOLLOW')].enabled").value(true));
        notificationService.notify(me, NotificationType.FOLLOW, actor, "팔로우했습니다.", "/users/1");
        assertThat(notifications(me, NotificationType.FOLLOW)).isEqualTo(1);
    }

    @Test
    void AC28_모르는_종류는_400_COMMON_400이고_비로그인은_401() throws Exception {
        long me = insertUser("wp3set");

        update(me, "{\"type\":\"UNKNOWN\",\"enabled\":false}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.type").exists());
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    @Test
    void AC28_탈퇴하면_설정_행도_지운다() throws Exception {
        long me = insertUser("wp3set");
        update(me, "{\"type\":\"FOLLOW\",\"enabled\":false}").andExpect(status().isOk());

        notificationService.removeAllOf(me);

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM notification_mutes WHERE user_id = ?",
                                Integer.class,
                                me))
                .isZero();
    }
}
