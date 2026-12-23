package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * WP-3 팀장 위임 동시성 (PR 리뷰 지적). 테스트 트랜잭션 없이 실제로 커밋하고 끝나면 지운다.
 *
 * <p>떠나기·넘기기는 회원 확인(일반 SELECT)으로 REPEATABLE READ 스냅샷을 잡은 뒤 팀 행 잠금을 기다린다. 잠금을 얻은 뒤의 역할·다음 팀장 조회가 일반
 * SELECT면 기다리기 전 스냅샷을 봐서, 이미 떠난 팀원에게 넘기거나(팀장 없는 팀) 이미 넘긴 팀장이 또 넘긴다(팀장 둘). 탈퇴는 팀장인 팀만 잠그면 다른 팀장이 나에게
 * 넘기는 중에 내 멤버 행을 지운다. 어느 경우든 팀의 OWNER 행은 정확히 하나이고 {@code teams.owner_id}와 같아야 한다.
 */
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class TeamOwnerConcurrencyTest extends TeamTestSupport {

    static final String LEAVE = "/api/teams/{id}/members/me";
    static final String ANSWER = "/api/teams/{id}/peer-questions/{qid}/answer";

    @Autowired PlatformTransactionManager txManager;
    @Autowired TeamService teamService;
    @Autowired PasswordEncoder passwordEncoder;

    /** 탈퇴하면 이메일이 가려져 이름으로 못 찾으므로 id로 지운다. */
    final List<Long> withdrawn = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM teams WHERE name LIKE 'wp3c-%'");
        jdbc.update("DELETE FROM users WHERE email LIKE 'wp3c%@f20.test'");
        for (long id : withdrawn) {
            jdbc.update("DELETE FROM users WHERE id = ?", id);
        }
    }

    List<Long> owners(long teamId) {
        return jdbc.queryForList(
                "SELECT user_id FROM team_members WHERE team_id = ? AND role = 'OWNER'",
                Long.class,
                teamId);
    }

    long ownerOf(long teamId) {
        return jdbc.queryForObject("SELECT owner_id FROM teams WHERE id = ?", Long.class, teamId);
    }

    @Test
    void AC13_다음_팀장_후보가_먼저_떠나_커밋하면_잠금을_기다린_팀장은_그다음_팀원에게_넘긴다() throws Exception {
        long a = insertUser("wp3ca");
        long b = insertUser("wp3cb");
        long c = insertUser("wp3cc");
        long team = insertTeam(a, "wp3c-팀", "WP3C0001", BASE);
        addMember(team, b, BASE.plusMinutes(1));
        addMember(team, c, BASE.plusMinutes(2));

        // T1: 후보 B가 떠나는 것처럼 팀 행을 잠그고 B의 멤버 행을 지운 채, 팀장 A의 요청이 잠금을 기다릴 때까지 커밋을 미룬다
        runWhileWaiting(
                s -> {
                    jdbc.queryForList("SELECT id FROM teams WHERE id = ? FOR UPDATE", team);
                    jdbc.update(
                            "DELETE FROM team_members WHERE team_id = ? AND user_id = ?", team, b);
                },
                () -> perform(delete(LEAVE, team), a).andExpect(status().isNoContent()));

        assertThat(owners(team)).containsExactly(c);
        assertThat(ownerOf(team)).isEqualTo(c);
    }

    @Test
    void AC12_다른_탭에서_넘긴_직후_옛_팀장이_떠나면_팀원으로_떠나고_팀장은_하나다() throws Exception {
        long a = insertUser("wp3ca");
        long b = insertUser("wp3cb");
        long c = insertUser("wp3cc");
        long team = insertTeam(a, "wp3c-팀", "WP3C0002", BASE);
        addMember(team, b, BASE.plusMinutes(1));
        addMember(team, c, BASE.plusMinutes(2));

        // T1: 탭 1에서 A가 C에게 넘기는 것처럼 바꾼 채, 탭 2의 떠나기가 잠금을 기다릴 때까지 커밋을 미룬다
        runWhileWaiting(
                s -> {
                    jdbc.queryForList("SELECT id FROM teams WHERE id = ? FOR UPDATE", team);
                    jdbc.update(
                            "UPDATE team_members SET role = 'OWNER' WHERE team_id = ? AND user_id"
                                    + " = ?",
                            team,
                            c);
                    jdbc.update(
                            "UPDATE team_members SET role = 'MEMBER' WHERE team_id = ? AND user_id"
                                    + " = ?",
                            team,
                            a);
                    jdbc.update("UPDATE teams SET owner_id = ? WHERE id = ?", c, team);
                },
                () -> perform(delete(LEAVE, team), a).andExpect(status().isNoContent()));

        assertThat(owners(team)).containsExactly(c);
        assertThat(ownerOf(team)).isEqualTo(c);
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM team_members WHERE team_id = ? AND user_id ="
                                        + " ?",
                                team,
                                a))
                .isZero();
    }

    @Test
    void AC14_팀장이_나에게_넘기는_중에_탈퇴해도_팀장은_정확히_하나다() throws Exception {
        long a = insertUser("wp3ca");
        long b = insertUser("wp3cb");
        long c = insertUser("wp3cc");
        long team = insertTeam(a, "wp3c-팀", "WP3C0003", BASE);
        addMember(team, b, BASE.plusMinutes(1));
        addMember(team, c, BASE.plusMinutes(2));
        TransactionTemplate tx = new TransactionTemplate(txManager);

        // T1: 팀장 A가 떠나며 B에게 넘기는 것처럼 팀 행을 먼저 잠그고, B의 탈퇴가 시작된 뒤에 넘긴다.
        // T2: B의 탈퇴 (UserWithdrawalService처럼 users 행을 잠근 뒤 팀 정리).
        // owner_id를 B로 바꾸는 FK 확인이 T2가 잠근 B의 users 행을 기다려 교착이 날 수 있다. 그러면 MySQL이 한쪽을 롤백하고
        // 그 요청만 실패한다 (사용자가 다시 시도). 어느 쪽이든 팀장 없는 팀·팀장 둘인 팀은 생기지 않아야 한다.
        try {
            runWhileWaitingThen(
                    s -> jdbc.queryForList("SELECT id FROM teams WHERE id = ? FOR UPDATE", team),
                    s -> {
                        jdbc.update(
                                "UPDATE team_members SET role = 'OWNER' WHERE team_id = ? AND"
                                        + " user_id = ?",
                                team,
                                b);
                        jdbc.update(
                                "DELETE FROM team_members WHERE team_id = ? AND user_id = ?",
                                team,
                                a);
                        jdbc.update("UPDATE teams SET owner_id = ? WHERE id = ?", b, team);
                    },
                    () ->
                            tx.executeWithoutResult(
                                    s -> {
                                        jdbc.queryForList(
                                                "SELECT id FROM users WHERE id = ? FOR UPDATE", b);
                                        teamService.removeAllOf(b);
                                    }));
        } catch (java.util.concurrent.ExecutionException e) {
            assertThat(e).hasStackTraceContaining("Deadlock");
        }

        long owner = ownerOf(team);
        assertThat(owners(team)).containsExactly(owner);
        assertThat(owner).isIn(b, c);
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM team_members WHERE team_id = ? AND user_id ="
                                        + " ?",
                                team,
                                owner))
                .isEqualTo(1);
    }

    @Test
    void AC15_팀장의_팀_상세는_읽기_전용_트랜잭션에서도_다음_팀장을_보인다() throws Exception {
        // 테스트 트랜잭션이 없어야 getDetail의 readOnly가 MySQL까지 간다 (Codex 리뷰: 잠금 읽기를 쓰면 거부되어 500)
        long a = insertUser("wp3ca");
        long b = insertUser("wp3cb");
        long team = insertTeam(a, "wp3c-팀", "WP3C0004", BASE);
        addMember(team, b, BASE.plusMinutes(1));

        perform(get("/api/teams/{id}", team), a)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextOwnerId").value(b));
    }

    @Test
    void AC14_팀을_만드는_중에_탈퇴해도_그_팀이_팀장_없이_남지_않는다() throws Exception {
        long a = insertUser("wp3ca");
        jdbc.update(
                "UPDATE users SET password_hash = ? WHERE id = ?",
                passwordEncoder.encode("vibe1234"),
                a);
        withdrawn.add(a);
        long[] team = new long[1];

        // T1: 팀 만들기처럼 회원 행을 잠근 채, 탈퇴 요청이 시작한 뒤 팀과 OWNER 멤버 행을 넣고 커밋한다.
        // 탈퇴가 잠금 전에 스냅샷을 잡으면 이 팀을 못 보고 멤버 행만 지워 owner_id가 탈퇴 회원인 팀이 남는다 (Codex 리뷰)
        runWhileWaitingThen(
                s -> jdbc.queryForList("SELECT id FROM users WHERE id = ? FOR UPDATE", a),
                s -> team[0] = insertTeam(a, "wp3c-새팀", "WP3C0005", BASE),
                () ->
                        perform(delete("/api/users/me"), a, "{\"password\":\"vibe1234\"}")
                                .andExpect(status().isNoContent()));

        assertThat(count("SELECT COUNT(*) FROM teams WHERE id = ?", team[0])).isZero();
    }

    // ── 두 트랜잭션을 겹치게 실행한다 ──

    interface TxBody {
        void run(org.springframework.transaction.TransactionStatus status);
    }

    interface Action {
        void run() throws Exception;
    }

    @Test
    void 이슈422_받는_사람이_떠나는_중에_질문을_보내도_교착_없이_TEAM_005다() throws Exception {
        long u = insertUser("wp3cqu");
        long v = insertUser("wp3cqv");
        long team = insertTeam(u, "wp3c-질문", "WP3C0Q01", BASE);
        addMember(team, v, BASE.plusMinutes(1));

        // T1: V의 떠나기처럼 V 회원 행 → (U의 요청이 기다리기 시작한 뒤) 팀 행을 잠그고 V를 지운다.
        // 옛 순서(보낸 사람 → 팀 → INSERT가 받는 사람 행 공유 락)면 서로 기다려 한쪽이 교착으로 롤백된다
        runWhileWaitingThen(
                s -> jdbc.queryForList("SELECT id FROM users WHERE id = ? FOR UPDATE", v),
                s -> {
                    jdbc.queryForList("SELECT id FROM teams WHERE id = ? FOR UPDATE", team);
                    jdbc.update(
                            "DELETE FROM team_members WHERE team_id = ? AND user_id = ?", team, v);
                },
                () ->
                        perform(
                                        post("/api/teams/{id}/peer-questions", team),
                                        u,
                                        "{\"toUserId\":" + v + ",\"question\":\"떠나는 중?\"}")
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.code").value("TEAM_005")));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM team_peer_questions WHERE team_id = ?",
                                Long.class,
                                team))
                .isZero();
    }

    @Test
    void 이슈422_리뷰_보낸_사람_잠금을_기다린_사이_10번째_질문이_커밋되면_TEAM_019다() throws Exception {
        long u = insertUser("wp3cpu");
        long v = insertUser("wp3cpv");
        long team = insertTeam(u, "wp3c-상한", "WP3C0Q02", BASE);
        addMember(team, v, BASE.plusMinutes(1));
        for (int i = 0; i < 9; i++) {
            insertPending(team, u, v);
        }

        // T1: 같은 사람의 다른 요청처럼 U 회원 행을 잠그고, U의 요청이 기다리기 시작한 뒤 10번째 질문을 넣고 커밋한다.
        // 잠그기 전 일반 SELECT로 잡은 스냅샷에서 세면 9개로 보여 11개가 된다
        runWhileWaitingThen(
                s -> jdbc.queryForList("SELECT id FROM users WHERE id = ? FOR UPDATE", u),
                s -> insertPending(team, u, v),
                () ->
                        perform(
                                        post("/api/teams/{id}/peer-questions", team),
                                        u,
                                        "{\"toUserId\":" + v + ",\"question\":\"열한 번째?\"}")
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.code").value("TEAM_019")));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM team_peer_questions WHERE team_id = ?",
                                Long.class,
                                team))
                .isEqualTo(10);
    }

    @Test
    void 이슈422_Codex_팀_잠금을_기다린_사이_프로젝트가_지워지면_TEAM_016이다() throws Exception {
        long u = insertUser("wp3cru");
        long v = insertUser("wp3crv");
        long team = insertTeam(u, "wp3c-프로젝트", "WP3C0Q03", BASE);
        addMember(team, v, BASE.plusMinutes(1));
        jdbc.update(
                "INSERT INTO team_projects (team_id, source_url, name, created_by, created_at)"
                        + " VALUES (?, 'https://github.com/o/r', 'r', ?, ?)",
                team,
                u,
                BASE);
        long project = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        // T1: 프로젝트 삭제처럼 팀 행을 잠그고, U의 요청이 기다리기 시작한 뒤 프로젝트를 지우고 커밋한다
        runWhileWaitingThen(
                s -> jdbc.queryForList("SELECT id FROM teams WHERE id = ? FOR UPDATE", team),
                s -> jdbc.update("DELETE FROM team_projects WHERE id = ?", project),
                () ->
                        perform(
                                        post("/api/teams/{id}/peer-questions", team),
                                        u,
                                        "{\"toUserId\":"
                                                + v
                                                + ",\"projectId\":"
                                                + project
                                                + ",\"question\":\"지워지는 중?\"}")
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.code").value("TEAM_016")));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM team_peer_questions WHERE team_id = ?",
                                Long.class,
                                team))
                .isZero();
    }

    @Test
    void 리뷰17_질문한_사람이_떠나는_중에_답해도_교착_없이_둘_다_성공한다() throws Exception {
        long u = insertUser("wp3cau");
        long v = insertUser("wp3cav");
        long team = insertTeam(v, "wp3c-답변", "WP3C0Q04", BASE);
        addMember(team, u, BASE.plusMinutes(1));
        insertPending(team, u, v);
        long q = questionOf(team);

        // T1: U의 떠나기가 자기 회원 행을 먼저 잠근 채, V의 답변이 질문 행을 잠글 때까지 기다린다.
        // 답변이 질문 행을 쥔 채 알림을 넣으면 U 회원 행을 기다려, 질문을 지우려는 떠나기와 교착이 된다
        runWhileWaitingThen(
                s -> jdbc.queryForList("SELECT id FROM users WHERE id = ? FOR UPDATE", u),
                s -> teamService.leave(team, u),
                () ->
                        perform(put(ANSWER, team, q), v, "{\"answer\":\"답\"}")
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.answer").value("답")));

        assertThat(isMember(team, u)).isFalse();
        assertThat(count("SELECT COUNT(*) FROM team_peer_questions WHERE team_id = ?", team))
                .isZero();
    }

    @Test
    void 리뷰17_떠나기가_질문을_먼저_지웠으면_기다린_답변은_TEAM_021이다() throws Exception {
        long u = insertUser("wp3cbu");
        long v = insertUser("wp3cbv");
        long team = insertTeam(v, "wp3c-답변", "WP3C0Q05", BASE);
        addMember(team, u, BASE.plusMinutes(1));
        insertPending(team, u, v);
        long q = questionOf(team);

        // T1: U의 떠나기가 질문까지 지운 채, V의 답변이 질문 행 잠금을 기다릴 때까지 커밋을 미룬다
        runWhileWaiting(
                s -> teamService.leave(team, u),
                () ->
                        perform(put(ANSWER, team, q), v, "{\"answer\":\"답\"}")
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.code").value("TEAM_021")));

        assertThat(isMember(team, u)).isFalse();
        assertThat(count("SELECT COUNT(*) FROM notifications WHERE recipient_id = ?", u)).isZero();
    }

    private long questionOf(long team) {
        return jdbc.queryForObject(
                "SELECT id FROM team_peer_questions WHERE team_id = ?", Long.class, team);
    }

    private void insertPending(long team, long from, long to) {
        jdbc.update(
                "INSERT INTO team_peer_questions (team_id, from_user_id, to_user_id, question,"
                        + " created_at) VALUES (?, ?, ?, '질문', NOW())",
                team,
                from,
                to);
    }

    /** T1이 body를 실행하고 잠금을 쥔 채, T2(action)가 시작해 잠금을 기다릴 때까지 커밋을 미룬다. */
    private void runWhileWaiting(TxBody body, Action action) throws Exception {
        runWhileWaitingThen(body, s -> {}, action);
    }

    /** T1이 first를 실행해 잠금을 쥐고, T2(action)가 시작한 뒤 잠시 기다렸다가 then을 실행하고 커밋한다. */
    private void runWhileWaitingThen(TxBody first, TxBody then, Action action) throws Exception {
        TransactionTemplate tx = new TransactionTemplate(txManager);
        CountDownLatch t1Locked = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);
        CompletableFuture<Void> t1 =
                CompletableFuture.runAsync(
                        () ->
                                tx.executeWithoutResult(
                                        s -> {
                                            first.run(s);
                                            t1Locked.countDown();
                                            await(t2Started);
                                            sleep(500); // T2가 잠금을 기다리기 시작할 시간
                                            then.run(s);
                                        }));
        CompletableFuture<Void> t2 =
                CompletableFuture.runAsync(
                        () -> {
                            await(t1Locked);
                            t2Started.countDown();
                            try {
                                action.run();
                            } catch (Exception e) {
                                throw new IllegalStateException(e);
                            }
                        });
        t1.get(30, TimeUnit.SECONDS);
        t2.get(30, TimeUnit.SECONDS);
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("래치 대기 시간 초과");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
