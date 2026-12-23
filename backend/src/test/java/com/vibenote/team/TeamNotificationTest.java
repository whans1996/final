package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.team.dto.AnswerPeerQuestionRequest;
import com.vibenote.user.UserWithdrawalService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * NT-2 AC11~AC15 팀 활동 알림 (docs/specs/NT-2-a-notifications.md)과 WP-10 AC21·AC23 피어 질문 알림. 알림은 커밋 뒤에
 * 넣으므로 {@link TeamTestSupport}(테스트 트랜잭션 롤백) 대신 커밋되는 요청으로 확인한다. 회원·팀은 이름이 겹치지 않게 만들고 지우지 않는다.
 */
class TeamNotificationTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final String PASSWORD = "vibe1234";
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired UserWithdrawalService withdrawalService;
    @Autowired TeamPeerQuestionService peerQuestionService;
    @Autowired PlatformTransactionManager txManager;

    // ── 데이터 준비 ──

    private long user(String name) {
        String unique = name + SEQ.incrementAndGet() + "n" + (System.nanoTime() % 100_000);
        jdbc.update(
                "INSERT INTO users (email, password_hash, nickname) VALUES (?, ?, ?)",
                unique + "@nt2team.test",
                passwordEncoder.encode(PASSWORD),
                unique);
        return lastId();
    }

    private static String code() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            sb.append(CODE_ALPHABET.charAt(ThreadLocalRandom.current().nextInt(32)));
        }
        return sb.toString();
    }

    private record Team(long id, String code) {}

    /** 팀장 owner와 팀원들(먼저 넣은 순으로 먼저 가입)로 팀을 만든다. */
    private Team team(String name, long owner, long... members) {
        String code = code();
        LocalDateTime at = LocalDateTime.now(KST).withNano(0).minusDays(1);
        jdbc.update(
                "INSERT INTO teams (name, description, owner_id, invite_code, created_at,"
                        + " updated_at) VALUES (?, NULL, ?, ?, ?, ?)",
                name,
                owner,
                code,
                at,
                at);
        long teamId = lastId();
        member(teamId, owner, "OWNER", at);
        for (int i = 0; i < members.length; i++) {
            member(teamId, members[i], "MEMBER", at.plusMinutes(i + 1L));
        }
        return new Team(teamId, code);
    }

    private void member(long teamId, long userId, String role, LocalDateTime at) {
        jdbc.update(
                "INSERT INTO team_members (team_id, user_id, role, joined_at) VALUES (?, ?, ?, ?)",
                teamId,
                userId,
                role,
                at);
    }

    /** 퀴즈가 있는 DONE 분석 (공유 가능). */
    private long analysisWithQuiz(long userId, String title) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at) VALUES (?, ?, 'ZIP', ?, ?,"
                        + " 'JUNIOR', 'DONE', 100, NOW())",
                userId,
                TestProjects.zip(jdbc, userId),
                title,
                title);
        long analysisId = lastId();
        jdbc.update("INSERT INTO quizzes (analysis_id, created_at) VALUES (?, NOW())", analysisId);
        return analysisId;
    }

    private void shared(long teamId, long analysisId) {
        jdbc.update(
                "INSERT INTO team_analyses (team_id, analysis_id, shared_at) VALUES (?, ?, NOW())",
                teamId,
                analysisId);
    }

    private List<Map<String, Object>> notifications(long userId) {
        return jdbc.queryForList(
                "SELECT type, actor_id, message, link FROM notifications WHERE recipient_id = ?"
                        + " ORDER BY id",
                userId);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, long userId, String json)
            throws Exception {
        request.header(
                HttpHeaders.AUTHORIZATION,
                "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    private long lastId() {
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private static void assertOne(
            List<Map<String, Object>> rows,
            String type,
            long actorId,
            String message,
            String link) {
        assertThat(rows)
                .singleElement()
                .satisfies(
                        n -> {
                            assertThat(n.get("type")).isEqualTo(type);
                            assertThat(((Number) n.get("actor_id")).longValue()).isEqualTo(actorId);
                            assertThat(n.get("message")).isEqualTo(message);
                            assertThat(n.get("link")).isEqualTo(link);
                        });
    }

    // ── AC11 분석 공유 ──

    @Test
    void AC11_팀원이_분석을_공유하면_공유한_사람을_뺀_팀원에게_알린다() throws Exception {
        long o = user("nt2o");
        long m1 = user("nt2m");
        long m2 = user("nt2m");
        Team t = team("SSAFY 7반", o, m1, m2);
        long a = analysisWithQuiz(m1, "todo-app");

        perform(post("/api/teams/{id}/analyses", t.id()), m1, "{\"analysisId\":" + a + "}")
                .andExpect(status().isCreated());

        String link = "/teams/" + t.id() + "/analyses/" + a;
        assertOne(notifications(o), "TEAM_ANALYSIS_SHARED", m1, "팀에 분석을 공유했어요 · todo-app", link);
        assertOne(notifications(m2), "TEAM_ANALYSIS_SHARED", m1, "팀에 분석을 공유했어요 · todo-app", link);
        assertThat(notifications(m1)).isEmpty();
    }

    @Test
    void AC11_공유가_거절되면_알림이_없다() throws Exception {
        long o = user("nt2o");
        long m1 = user("nt2m");
        Team t = team("팀", o, m1);
        long a = analysisWithQuiz(m1, "dup");
        shared(t.id(), a);

        perform(post("/api/teams/{id}/analyses", t.id()), m1, "{\"analysisId\":" + a + "}")
                .andExpect(status().isConflict());

        assertThat(notifications(o)).isEmpty();
    }

    // ── AC12 팀 목표 ──

    private String challengeJson(long analysisId) {
        LocalDate today = LocalDate.now(KST);
        return "{\"analysisId\":"
                + analysisId
                + ",\"startDate\":\""
                + today
                + "\",\"endDate\":\""
                + today.plusDays(7)
                + "\",\"targetRate\":80}";
    }

    @Test
    void AC12_팀장이_팀_목표를_만들면_팀장을_뺀_팀원에게_알린다() throws Exception {
        long o = user("nt2o");
        long m1 = user("nt2m");
        long m2 = user("nt2m");
        Team t = team("SSAFY 7반", o, m1, m2);
        long a = analysisWithQuiz(m1, "todo-app");
        shared(t.id(), a);

        perform(post("/api/teams/{id}/challenges", t.id()), o, challengeJson(a))
                .andExpect(status().isCreated());

        String link = "/teams/" + t.id();
        assertOne(notifications(m1), "TEAM_CHALLENGE_CREATED", o, "팀 목표를 만들었어요 · todo-app", link);
        assertOne(notifications(m2), "TEAM_CHALLENGE_CREATED", o, "팀 목표를 만들었어요 · todo-app", link);
        assertThat(notifications(o)).isEmpty();
    }

    @Test
    void AC12_공유하지_않은_분석이라_거절되면_알림이_없다() throws Exception {
        long o = user("nt2o");
        long m1 = user("nt2m");
        Team t = team("팀", o, m1);
        long a = analysisWithQuiz(m1, "not-shared");

        perform(post("/api/teams/{id}/challenges", t.id()), o, challengeJson(a))
                .andExpect(status().is4xxClientError());

        assertThat(notifications(m1)).isEmpty();
    }

    // ── AC13 가입 ──

    @Test
    void AC13_초대_코드로_가입하면_팀장에게만_알린다() throws Exception {
        long o = user("nt2o");
        long m1 = user("nt2m");
        long n = user("nt2n");
        Team t = team("SSAFY 7반", o, m1);

        perform(post("/api/teams/join"), n, "{\"inviteCode\":\"" + t.code() + "\"}")
                .andExpect(status().isOk());

        assertOne(
                notifications(o),
                "TEAM_MEMBER_JOINED",
                n,
                "팀에 들어왔어요 · SSAFY 7반",
                "/teams/" + t.id());
        assertThat(notifications(m1)).isEmpty();
    }

    @Test
    void AC13_이미_가입한_팀이라_거절되면_알림이_없다() throws Exception {
        long o = user("nt2o");
        long m1 = user("nt2m");
        Team t = team("팀", o, m1);

        perform(post("/api/teams/join"), m1, "{\"inviteCode\":\"" + t.code() + "\"}")
                .andExpect(status().isConflict());

        assertThat(notifications(o)).isEmpty();
    }

    @Test
    void AC13_팀_이름은_최대_30자라_줄이지_않고_그대로_넣는다() throws Exception {
        long o = user("nt2o");
        long n = user("nt2n");
        Team t = team("팀".repeat(30), o);

        perform(post("/api/teams/join"), n, "{\"inviteCode\":\"" + t.code() + "\"}")
                .andExpect(status().isOk());

        assertThat(notifications(o).get(0).get("message"))
                .isEqualTo("팀에 들어왔어요 · " + "팀".repeat(30));
    }

    // ── AC14 내보내기 ──

    @Test
    void AC14_팀장이_내보내면_내보내진_회원에게_알리고_스스로_떠나면_알리지_않는다() throws Exception {
        long o = user("nt2o");
        long m1 = user("nt2m");
        long m2 = user("nt2m");
        Team t = team("SSAFY 7반", o, m1, m2);

        perform(delete("/api/teams/{id}/members/{userId}", t.id(), m1), o, null)
                .andExpect(status().is2xxSuccessful());
        perform(delete("/api/teams/{id}/members/me", t.id()), m2, null)
                .andExpect(status().is2xxSuccessful());

        assertOne(
                notifications(m1), "TEAM_MEMBER_REMOVED", o, "회원님을 팀에서 내보냈어요 · SSAFY 7반", "/teams");
        assertThat(notifications(m2)).isEmpty();
        assertThat(notifications(o)).isEmpty();
    }

    // ── AC15 팀장 넘김 ──

    @Test
    void AC15_팀장이_고른_팀원에게_넘기면_새_팀장에게_알린다() throws Exception {
        long o = user("nt2o");
        long m1 = user("nt2m");
        long m2 = user("nt2m");
        Team t = team("SSAFY 7반", o, m1, m2);

        perform(put("/api/teams/{id}/owner", t.id()), o, "{\"userId\":" + m2 + "}")
                .andExpect(status().isNoContent());

        assertOne(
                notifications(m2),
                "TEAM_OWNER_CHANGED",
                o,
                "회원님에게 팀장을 넘겼어요 · SSAFY 7반",
                "/teams/" + t.id());
        assertThat(notifications(m1)).isEmpty();
    }

    @Test
    void AC15_팀장이_떠나면_가장_먼저_가입한_팀원이_새_팀장으로_알림을_받는다() throws Exception {
        long o = user("nt2o");
        long m1 = user("nt2m");
        long m2 = user("nt2m");
        Team t = team("SSAFY 7반", o, m1, m2);

        perform(delete("/api/teams/{id}/members/me", t.id()), o, null)
                .andExpect(status().is2xxSuccessful());

        assertOne(
                notifications(m1),
                "TEAM_OWNER_CHANGED",
                o,
                "회원님에게 팀장을 넘겼어요 · SSAFY 7반",
                "/teams/" + t.id());
        assertThat(notifications(m2)).isEmpty();
    }

    @Test
    void AC15_팀장이_탈퇴하면_가장_먼저_가입한_팀원이_알림을_받고_혼자인_팀은_알림이_없다() {
        long o = user("nt2o");
        long m1 = user("nt2m");
        long m2 = user("nt2m");
        Team t = team("SSAFY 7반", o, m1, m2);
        team("혼자 팀", o);

        withdrawalService.withdraw(o, PASSWORD);

        assertOne(
                notifications(m1),
                "TEAM_OWNER_CHANGED",
                o,
                "회원님에게 팀장을 넘겼어요 · SSAFY 7반",
                "/teams/" + t.id());
        assertThat(notifications(m2)).isEmpty();
    }

    // ── WP-10 AC21·AC23 피어 질문 ──

    private long ask(long teamId, long from, long to) throws Exception {
        String json =
                perform(
                                post("/api/teams/{id}/peer-questions", teamId),
                                from,
                                "{\"toUserId\":" + to + ",\"question\":\"왜?\"}")
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    @Test
    void WP10_AC21_질문을_보내면_받은_사람에게만_알리고_거절되면_알림이_없다() throws Exception {
        long o = user("nt2o");
        long u = user("nt2u");
        long v = user("nt2v");
        Team t = team("SSAFY 7반", o, u, v);

        perform(
                        post("/api/teams/{id}/peer-questions", t.id()),
                        u,
                        "{\"toUserId\":" + v + ",\"question\":\" \"}")
                .andExpect(status().isBadRequest());
        assertThat(notifications(v)).isEmpty();

        ask(t.id(), u, v);

        assertOne(
                notifications(v),
                "PEER_QUESTION",
                u,
                "질문을 보냈어요",
                "/teams/" + t.id() + "/status?tab=questions");
        assertThat(notifications(u)).isEmpty();
        assertThat(notifications(o)).isEmpty();
    }

    @Test
    void WP10_AC23_처음_답할_때만_질문한_사람에게_보낸_함_링크로_알린다() throws Exception {
        long o = user("nt2o");
        long u = user("nt2u");
        long v = user("nt2v");
        Team t = team("SSAFY 7반", o, u, v);
        long q = ask(t.id(), u, v);

        for (String answer : List.of("동시 가입 때문에", "고친 답")) {
            perform(
                            put("/api/teams/{id}/peer-questions/{qid}/answer", t.id(), q),
                            v,
                            "{\"answer\":\"" + answer + "\"}")
                    .andExpect(status().isOk());
        }

        // 이슈422: 답을 받은 사람(질문한 사람)은 보낸 함을 본다
        assertOne(
                notifications(u),
                "PEER_ANSWER",
                v,
                "질문에 답했어요",
                "/teams/" + t.id() + "/status?tab=questions&box=sent");
        assertThat(notifications(o)).isEmpty();
    }

    @Test
    void WP10_AC23_답_알림은_커밋된_뒤에_들어가고_롤백되면_없다() throws Exception {
        long u = user("nt2u");
        long v = user("nt2v");
        Team t = team("SSAFY 7반", u, v);
        long q = ask(t.id(), u, v);
        TransactionTemplate tx = new TransactionTemplate(txManager);

        tx.executeWithoutResult(
                s -> {
                    peerQuestionService.answer(
                            t.id(), v, q, new AnswerPeerQuestionRequest("롤백될 답"));
                    s.setRollbackOnly();
                });
        assertThat(notifications(u)).isEmpty();

        tx.executeWithoutResult(
                s -> {
                    peerQuestionService.answer(t.id(), v, q, new AnswerPeerQuestionRequest("답"));
                    assertThat(notifications(u)).isEmpty(); // 같은 트랜잭션에서 봐도 아직 없다
                });
        assertThat(notifications(u)).hasSize(1);
    }
}
