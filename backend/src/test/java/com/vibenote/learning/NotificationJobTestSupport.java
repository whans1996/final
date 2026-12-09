package com.vibenote.learning;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestProjects;
import com.vibenote.notification.NotificationService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * NT-2 일괄 알림 작업 테스트 공통 (AC5~AC10). 지금은 월요일 2026-12-14 08:00(KST)이다. 두 테스트 클래스가 같은 컨텍스트를 쓰도록 시계 고정과
 * 알림 서비스 spy(AC8 한 회원 실패)를 여기에 둔다. 작업은 DB의 모든 회원을 돌므로 내 회원의 알림만 확인한다.
 */
abstract class NotificationJobTestSupport extends IntegrationTestBase {

    static final ZoneId KST = ZoneId.of("Asia/Seoul");
    static final LocalDate TODAY = LocalDate.of(2026, 12, 14);
    static final LocalDateTime NOW = TODAY.atTime(8, 0);

    private static final AtomicInteger SEQ = new AtomicInteger();

    @TestBean Clock clock;

    static Clock clock() {
        return Clock.fixed(NOW.atZone(KST).toInstant(), KST);
    }

    @MockitoSpyBean NotificationService notificationService;
    @Autowired JdbcTemplate jdbc;

    long user(String name) {
        String unique = name + SEQ.incrementAndGet() + "j" + (System.nanoTime() % 100_000);
        jdbc.update(
                "INSERT INTO users (email, password_hash, nickname) VALUES (?, 'hash', ?)",
                unique + "@nt2job.test",
                unique);
        return lastId();
    }

    void withdraw(long userId) {
        jdbc.update(
                "UPDATE users SET status = 'WITHDRAWN', withdrawn_at = NOW() WHERE id = ?", userId);
    }

    void mute(long userId, String type) {
        jdbc.update(
                "INSERT INTO notification_mutes (user_id, type, created_at) VALUES (?, ?, NOW())",
                userId,
                type);
    }

    long insertNotification(
            long recipientId, String type, LocalDateTime createdAt, LocalDateTime readAt) {
        jdbc.update(
                "INSERT INTO notifications (recipient_id, type, actor_id, message, link,"
                        + " created_at, read_at) VALUES (?, ?, NULL, '메시지', '/review', ?, ?)",
                recipientId,
                type,
                createdAt,
                readAt);
        return lastId();
    }

    LocalDateTime readAt(long notificationId) {
        return jdbc.queryForObject(
                "SELECT read_at FROM notifications WHERE id = ?",
                LocalDateTime.class,
                notificationId);
    }

    /** 그 종류 알림의 문장 목록 (오래된 순). */
    List<String> messages(long userId, String type) {
        return jdbc.queryForList(
                "SELECT message FROM notifications WHERE recipient_id = ? AND type = ? ORDER BY id",
                String.class,
                userId,
                type);
    }

    List<Map<String, Object>> rows(long userId, String type) {
        return jdbc.queryForList(
                "SELECT type, actor_id, message, link, created_at, read_at FROM notifications"
                        + " WHERE recipient_id = ? AND type = ? ORDER BY id",
                userId,
                type);
    }

    long concept(String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source,"
                        + " wish_count, avg_rating) VALUES (?, 'security', 'JUNIOR', '요약', ?,"
                        + " 'SEED', 0, 0)",
                "nt2-job-" + SEQ.incrementAndGet() + "-" + System.nanoTime(),
                status);
        return lastId();
    }

    void plan(long userId, String conceptStatus, LocalDate date, String status) {
        long conceptId = concept(conceptStatus);
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at)"
                        + " VALUES (?, ?, ?, ?, 'MANUAL', ?)",
                userId,
                conceptId,
                date,
                status,
                "DONE".equals(status) ? NOW : null);
    }

    void analysis(long userId, String status, LocalDateTime createdAt, boolean deleted) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at, deleted_at) VALUES (?, ?, 'ZIP',"
                        + " 'p', 'p', 'JUNIOR', ?, 100, ?, IF(?, NOW(), NULL))",
                userId,
                TestProjects.zip(jdbc, userId),
                status,
                createdAt,
                deleted);
    }

    void learningDay(long userId, LocalDate day, int quizzes, int reviews) {
        jdbc.update(
                "INSERT INTO learning_days (user_id, day, quiz_count, review_count, read_count)"
                        + " VALUES (?, ?, ?, ?, 0)",
                userId,
                day,
                quizzes,
                reviews);
    }

    long lastId() {
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
}
