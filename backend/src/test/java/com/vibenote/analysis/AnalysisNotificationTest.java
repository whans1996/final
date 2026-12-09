package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.exception.ErrorCode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** NT-2 AC1~AC4: 분석이 끝나거나 실패하면 주인에게 헤더 알림을 넣는다 (docs/specs/NT-2-a-notifications.md). */
class AnalysisNotificationTest extends AnalysisTestSupport {

    @Autowired AnalysisService analysisService;

    private List<Map<String, Object>> notifications(long userId) {
        return jdbc.queryForList(
                "SELECT type, actor_id, message, link FROM notifications WHERE recipient_id = ?"
                        + " ORDER BY id",
                userId);
    }

    private long running(long userId, String title, LocalDateTime updatedAt) {
        long id = insertAnalysis(userId, "EXPLAINING", null, false, title);
        jdbc.update("UPDATE analyses SET updated_at = ? WHERE id = ?", updatedAt, id);
        return id;
    }

    private long running(long userId, String title) {
        return running(userId, title, LocalDateTime.now(KST).withNano(0));
    }

    @Test
    void AC1_분석이_DONE이_되면_주인에게_완료_알림을_넣는다() {
        long userId = createUser("nt2done1", "JUNIOR");
        long id = running(userId, "todo-app");

        analysisService.complete(id);

        assertThat(notifications(userId))
                .singleElement()
                .satisfies(
                        n -> {
                            assertThat(n.get("type")).isEqualTo("ANALYSIS_DONE");
                            assertThat(n.get("actor_id")).isNull();
                            assertThat(n.get("message")).isEqualTo("분석이 끝났어요 · todo-app");
                            assertThat(n.get("link")).isEqualTo("/analyses/" + id);
                        });
    }

    @Test
    void AC1_제목이_40자를_넘으면_39자와_말줄임표로_줄인다() {
        long userId = createUser("nt2done2", "JUNIOR");
        String title = "가".repeat(45);
        long id = running(userId, title);

        analysisService.complete(id);

        assertThat(notifications(userId).get(0).get("message"))
                .isEqualTo("분석이 끝났어요 · " + "가".repeat(39) + "…");
    }

    @Test
    void AC1_이미_끝났거나_주인이_탈퇴해_DONE으로_바꾸지_못하면_알림이_없다() {
        long userId = createUser("nt2done3", "JUNIOR");
        long failed = insertAnalysis(userId, "FAILED", null, false, "failed");
        long done = insertAnalysis(userId, "DONE", null, false, "done");

        analysisService.complete(failed);
        analysisService.complete(done);
        assertThat(notifications(userId)).isEmpty();

        long other = createUser("nt2done4", "JUNIOR");
        long id = running(other, "withdrawn");
        jdbc.update(
                "UPDATE users SET status = 'WITHDRAWN', withdrawn_at = NOW() WHERE id = ?", other);

        analysisService.complete(id);

        assertThat(notifications(other)).isEmpty();
    }

    @Test
    void AC2_진행_중인_분석이_markFailed로_FAILED가_되면_실패_알림을_넣는다() {
        long userId = createUser("nt2fail1", "JUNIOR");
        long id = running(userId, "broken-app");

        analysisService.markFailed(id, ErrorCode.ANALYSIS_500, ErrorCode.ANALYSIS_500.message());

        assertThat(notifications(userId))
                .singleElement()
                .satisfies(
                        n -> {
                            assertThat(n.get("type")).isEqualTo("ANALYSIS_FAILED");
                            assertThat(n.get("actor_id")).isNull();
                            assertThat(n.get("message")).isEqualTo("분석이 실패했어요 · broken-app");
                            assertThat(n.get("link")).isEqualTo("/analyses/" + id);
                        });
    }

    @Test
    void AC2_이미_끝난_분석에_markFailed가_불리면_바뀐_행이_없어_알림이_없다() {
        long userId = createUser("nt2fail2", "JUNIOR");
        long done = insertAnalysis(userId, "DONE", null, false, "done");
        long failed = insertAnalysis(userId, "FAILED", null, false, "failed");

        analysisService.markFailed(done, ErrorCode.ANALYSIS_500, "x");
        analysisService.markFailed(failed, ErrorCode.ANALYSIS_500, "x");

        assertThat(notifications(userId)).isEmpty();
    }

    @Test
    void AC3_내가_취소하면_알림이_없고_뒤이은_markFailed도_알림을_넣지_않는다() throws Exception {
        long userId = createUser("nt2cancel1", "JUNIOR");
        long id = running(userId, "cancel-me");

        mockMvc.perform(
                        post("/api/analyses/" + id + "/cancel")
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk());
        analysisService.markFailed(id, ErrorCode.ANALYSIS_500, "파이프라인 멈춤");

        assertThat(analysisRow(id).get("status")).isEqualTo("FAILED");
        assertThat(notifications(userId)).isEmpty();
    }

    @Test
    void AC4_멈춘_작업_감시가_실제로_바꾼_분석마다_주인에게_실패_알림을_넣는다() {
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        long u1 = createUser("nt2stuck1", "JUNIOR");
        long u2 = createUser("nt2stuck2", "JUNIOR");
        long a1 = running(u1, "stuck-one", now.minusMinutes(60));
        long a2 = running(u2, "stuck-two", now.minusMinutes(90));
        long a3 = insertAnalysis(u1, "DONE", null, false, "already-done");
        jdbc.update("UPDATE analyses SET updated_at = ? WHERE id = ?", now.minusMinutes(90), a3);
        long recent = running(u2, "still-moving", now.minusMinutes(5));

        int changed = analysisService.failInterrupted("멈춤", now.minusMinutes(30));

        assertThat(changed).isGreaterThanOrEqualTo(2);
        assertThat(analysisRow(a1).get("status")).isEqualTo("FAILED");
        assertThat(analysisRow(a2).get("status")).isEqualTo("FAILED");
        assertThat(analysisRow(recent).get("status")).isEqualTo("EXPLAINING");
        assertThat(notifications(u1))
                .singleElement()
                .satisfies(
                        n -> {
                            assertThat(n.get("type")).isEqualTo("ANALYSIS_FAILED");
                            assertThat(n.get("message")).isEqualTo("분석이 실패했어요 · stuck-one");
                            assertThat(n.get("link")).isEqualTo("/analyses/" + a1);
                        });
        assertThat(notifications(u2))
                .singleElement()
                .satisfies(n -> assertThat(n.get("link")).isEqualTo("/analyses/" + a2));
    }

    @Test
    void AC4_서버_재시작_복구는_before_없이_멈춘_분석마다_실패_알림을_넣는다() {
        long u1 = createUser("nt2restart1", "JUNIOR");
        long a1 = running(u1, "restart-one");
        long done = insertAnalysis(u1, "DONE", null, false, "restart-done");

        // 재시작 복구(AnalysisRecovery)와 같은 호출. 다른 테스트가 남긴 진행 중 분석도 바뀌므로 수는 하한만 본다
        int changed = analysisService.failInterrupted("재시작");

        assertThat(changed).isGreaterThanOrEqualTo(1);
        assertThat(analysisRow(a1).get("status")).isEqualTo("FAILED");
        assertThat(analysisRow(done).get("status")).isEqualTo("DONE");
        assertThat(notifications(u1))
                .singleElement()
                .satisfies(
                        n -> {
                            assertThat(n.get("type")).isEqualTo("ANALYSIS_FAILED");
                            assertThat(n.get("message")).isEqualTo("분석이 실패했어요 · restart-one");
                            assertThat(n.get("link")).isEqualTo("/analyses/" + a1);
                        });
    }

    @Test
    void AC4_바꾼_수는_실제로_FAILED가_된_분석_수와_같다() {
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        long u1 = createUser("nt2stuck3", "JUNIOR");
        running(u1, "old", now.minusYears(30));
        running(u1, "older", now.minusYears(30).minusDays(1));

        // 아주 오래된 기준이라 다른 테스트의 분석은 걸리지 않는다
        int changed = analysisService.failInterrupted("멈춤", now.minusYears(29));

        assertThat(changed).isEqualTo(2);
        assertThat(notifications(u1)).hasSize(2);
    }
}
