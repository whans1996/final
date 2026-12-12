package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** WP-10 P13 피어 질문 (docs/specs/WP-10-team-status.md AC21~AC25). LLM 없이 팀원끼리 질문을 주고받는다. */
class TeamPeerQuestionControllerTest extends TeamProjectTestSupport {

    private static final String QUESTIONS = "/api/teams/{id}/peer-questions";
    private static final String QUESTION = "/api/teams/{id}/peer-questions/{qid}";
    private static final String ANSWER = "/api/teams/{id}/peer-questions/{qid}/answer";

    @Autowired private TeamService teamService;

    private record Setup(long team, long u, long v, long w) {}

    /** 팀장 W, 멤버 U·V. */
    private Setup setup(String code) {
        long w = insertUser("pqw" + code);
        long u = insertUser("pqu" + code);
        long v = insertUser("pqv" + code);
        long team = insertTeam(w, "팀", "TEAMPQ" + code, BASE);
        addMember(team, u, BASE.plusMinutes(1));
        addMember(team, v, BASE.plusMinutes(2));
        return new Setup(team, u, v, w);
    }

    private String body(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return objectMapper.writeValueAsString(m);
    }

    private long ask(long team, long from, long to, String question) throws Exception {
        String json =
                perform(post(QUESTIONS, team), from, body("toUserId", to, "question", question))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private int notifications(long recipient, String type) {
        return count(
                "SELECT COUNT(*) FROM notifications WHERE recipient_id = ? AND type = ?",
                recipient,
                type);
    }

    private int questionCount(long team) {
        return count("SELECT COUNT(*) FROM team_peer_questions WHERE team_id = ?", team);
    }

    @Test
    void WP10_AC21_팀원에게_질문을_보내면_201이고_받은_사람에게_PEER_QUESTION_알림이_간다() throws Exception {
        Setup s = setup("01");
        long p = insertTeamProject(s.team(), s.w(), "https://github.com/o/pq01", BASE);

        perform(
                        post(QUESTIONS, s.team()),
                        s.u(),
                        body(
                                "toUserId",
                                s.v(),
                                "question",
                                "TeamService.leave에서 왜 FOR UPDATE를 썼나요?",
                                "projectId",
                                p,
                                "path",
                                "backend/team"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.createdAt").value(notNullValue()));

        Map<String, Object> row =
                jdbc.queryForMap(
                        "SELECT from_user_id, to_user_id, project_id, path, answer FROM"
                                + " team_peer_questions WHERE team_id = ?",
                        s.team());
        assertThat(row.get("from_user_id")).isEqualTo(s.u());
        assertThat(row.get("to_user_id")).isEqualTo(s.v());
        assertThat(row.get("project_id")).isEqualTo(p);
        assertThat(row.get("path")).isEqualTo("backend/team");
        assertThat(row.get("answer")).isNull();
        Map<String, Object> n =
                jdbc.queryForMap(
                        "SELECT actor_id, message, link FROM notifications WHERE recipient_id = ?"
                                + " AND type = 'PEER_QUESTION'",
                        s.v());
        assertThat(n.get("actor_id")).isEqualTo(s.u());
        assertThat(n.get("message")).isEqualTo("질문을 보냈어요");
        assertThat(n.get("link")).isEqualTo("/teams/" + s.team() + "/status?tab=questions");

        // projectId·path는 선택
        ask(s.team(), s.u(), s.w(), "질문만");
    }

    @Test
    void WP10_AC22_형식_자기자신_팀원아님_남의_프로젝트_대기_10개를_거절한다() throws Exception {
        Setup s = setup("02");
        long outsider = insertUser("pqx02");
        long otherTeam = insertTeam(outsider, "남팀", "TEAMPQ2X", BASE);
        long otherProject = insertTeamProject(otherTeam, outsider, "https://github.com/o/x", BASE);

        perform(post(QUESTIONS, s.team()), s.u(), body("toUserId", s.v(), "question", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.question").exists());
        // 전각 공백만: @NotBlank(trim)는 통과하지만 strip하면 비므로 같은 400
        perform(post(QUESTIONS, s.team()), s.u(), body("toUserId", s.v(), "question", "　　"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.question").value("질문을 입력해 주세요."));
        perform(
                        post(QUESTIONS, s.team()),
                        s.u(),
                        body("toUserId", s.v(), "question", "가".repeat(501)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.question").exists());
        perform(
                        post(QUESTIONS, s.team()),
                        s.u(),
                        body("toUserId", s.v(), "question", "q", "path", "a".repeat(301)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.path").exists());
        perform(post(QUESTIONS, s.team()), s.u(), body("toUserId", s.u(), "question", "q"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.toUserId").exists());
        perform(post(QUESTIONS, s.team()), s.u(), body("question", "q"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.toUserId").exists());
        perform(post(QUESTIONS, s.team()), s.u(), body("toUserId", outsider, "question", "q"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_005"));
        perform(
                        post(QUESTIONS, s.team()),
                        s.u(),
                        body("toUserId", s.v(), "question", "q", "projectId", otherProject))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_016"));
        // 팀 밖 사람은 형식이 틀려도 TEAM_404가 먼저
        perform(post(QUESTIONS, s.team()), outsider, body("question", ""))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        assertThat(questionCount(s.team())).isZero();

        for (int i = 0; i < 10; i++) ask(s.team(), s.u(), i % 2 == 0 ? s.v() : s.w(), "q" + i);
        perform(post(QUESTIONS, s.team()), s.u(), body("toUserId", s.v(), "question", "11번째"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_019"))
                .andExpect(jsonPath("$.message").value("답을 기다리는 질문은 최대 10개입니다."));

        // 답을 받으면 대기에서 빠진다
        long first =
                jdbc.queryForObject(
                        "SELECT MIN(id) FROM team_peer_questions WHERE team_id = ? AND"
                                + " to_user_id = ?",
                        Long.class,
                        s.team(),
                        s.v());
        perform(put(ANSWER, s.team(), first), s.v(), body("answer", "답"))
                .andExpect(status().isOk());
        ask(s.team(), s.u(), s.v(), "11번째");
    }

    @Test
    void WP10_AC23_받은_사람만_답하고_다시_보내면_고쳐_쓰며_처음_답할_때만_알린다() throws Exception {
        Setup s = setup("03");
        long q = ask(s.team(), s.u(), s.v(), "왜?");

        perform(put(ANSWER, s.team(), q), s.v(), body("answer", "동시 가입 때문에"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(q))
                .andExpect(jsonPath("$.from.userId").value(s.u()))
                .andExpect(jsonPath("$.to.userId").value(s.v()))
                .andExpect(jsonPath("$.answer").value("동시 가입 때문에"))
                .andExpect(jsonPath("$.answeredAt").value(notNullValue()));
        assertThat(notifications(s.u(), "PEER_ANSWER")).isEqualTo(1);
        // 이슈422: 답을 받은 사람(질문한 사람)은 보낸 함을 본다
        assertThat(
                        jdbc.queryForObject(
                                "SELECT link FROM notifications WHERE recipient_id = ? AND type ="
                                        + " 'PEER_ANSWER'",
                                String.class,
                                s.u()))
                .isEqualTo("/teams/" + s.team() + "/status?tab=questions&box=sent");

        perform(put(ANSWER, s.team(), q), s.v(), body("answer", "고친 답"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("고친 답"));
        assertThat(notifications(s.u(), "PEER_ANSWER")).isEqualTo(1);

        for (long other : new long[] {s.u(), s.w()}) {
            perform(put(ANSWER, s.team(), q), other, body("answer", "x"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("TEAM_020"))
                    .andExpect(jsonPath("$.message").value("받은 사람만 답할 수 있습니다."));
        }
        perform(put(ANSWER, s.team(), q), s.v(), body("answer", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.answer").exists());
        perform(put(ANSWER, s.team(), q), s.v(), body("answer", "　"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.answer").value("답을 입력해 주세요."));
        perform(put(ANSWER, s.team(), q), s.v(), body("answer", "가".repeat(2001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.answer").exists());

        // 없는 질문·다른 팀 질문
        Setup t = setup("3B");
        long otherQ = ask(t.team(), t.u(), t.v(), "다른 팀");
        perform(put(ANSWER, s.team(), otherQ), s.v(), body("answer", "x"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_021"));
        perform(put(ANSWER, s.team(), 999_999_999L), s.v(), body("answer", "x"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_021"));
    }

    @Test
    void WP10_AC24_받은함_보낸함을_최신순으로_주고_보낸_사람만_지운다() throws Exception {
        Setup s = setup("04");
        long q1 = ask(s.team(), s.u(), s.v(), "U→V 1");
        long q2 = ask(s.team(), s.w(), s.u(), "W→U");
        long q3 = ask(s.team(), s.u(), s.w(), "U→W");
        jdbc.update(
                "UPDATE team_peer_questions SET created_at = ? WHERE id = ?",
                BASE.plusHours(1),
                q1);
        jdbc.update(
                "UPDATE team_peer_questions SET created_at = ? WHERE id = ?",
                BASE.plusHours(2),
                q2);
        jdbc.update(
                "UPDATE team_peer_questions SET created_at = ? WHERE id = ?",
                BASE.plusHours(3),
                q3);

        perform(get(QUESTIONS, s.team()).param("box", "sent"), s.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(q3))
                .andExpect(jsonPath("$[1].id").value(q1))
                .andExpect(jsonPath("$[1].from.nickname").value("pqu04"))
                .andExpect(jsonPath("$[1].to.nickname").value("pqv04"))
                .andExpect(jsonPath("$[1].question").value("U→V 1"))
                .andExpect(jsonPath("$[1].projectId").value(nullValue()))
                .andExpect(jsonPath("$[1].answer").value(nullValue()));
        perform(get(QUESTIONS, s.team()).param("box", "received"), s.u())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(q2));
        for (String bad : new String[] {"all", ""}) {
            perform(get(QUESTIONS, s.team()).param("box", bad), s.u())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.details.box").exists());
        }
        perform(get(QUESTIONS, s.team()), s.u())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.box").exists());

        for (long other : new long[] {s.v(), s.w()}) {
            perform(delete(QUESTION, s.team(), q1), other)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("TEAM_022"))
                    .andExpect(jsonPath("$.message").value("보낸 사람만 지울 수 있습니다."));
        }
        perform(delete(QUESTION, s.team(), q1), s.u()).andExpect(status().isNoContent());
        perform(delete(QUESTION, s.team(), q1), s.u())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_021"));
    }

    @Test
    void WP10_AC25_떠나거나_내보내지거나_탈퇴하면_그_팀에서_주고받은_질문이_지워진다() throws Exception {
        Setup s = setup("05");
        Setup t = setup("5B");
        addMember(t.team(), s.u(), BASE);
        ask(s.team(), s.u(), s.v(), "U→V");
        ask(s.team(), s.v(), s.u(), "V→U");
        long keep = ask(s.team(), s.v(), s.w(), "V→W");
        ask(t.team(), s.u(), t.v(), "다른 팀 U→");

        teamService.leave(s.team(), s.u());
        assertThat(questionCount(s.team())).isEqualTo(1);
        assertThat(questionCount(t.team())).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM team_peer_questions WHERE id = ?", keep))
                .isEqualTo(1);

        teamService.removeMember(s.team(), s.w(), s.v());
        assertThat(questionCount(s.team())).isZero();

        teamService.removeAllOf(s.u());
        assertThat(questionCount(t.team())).isZero();

        // 팀 삭제는 FK CASCADE
        Setup d = setup("5C");
        ask(d.team(), d.u(), d.v(), "삭제 전");
        teamService.delete(d.team(), d.w());
        assertThat(questionCount(d.team())).isZero();
    }
}
