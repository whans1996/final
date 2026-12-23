package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * WP-1 팀 프로젝트 참여 opt-in (V1, docs/specs/WP-1-visibility-security.md AC9~AC11). 같은 저장소 주소라는 이유만으로
 * 팀원의 비공개 분석 정보가 보이지 않고, 본인이 켠 프로젝트에만 기준 분석이 붙는다.
 */
class TeamProjectParticipationApiTest extends TeamProjectTestSupport {

    private static final String PARTICIPATION =
            "/api/teams/{id}/projects/{projectId}/participation";
    private static final String PASSWORD = "vibe1234";

    @Autowired private PasswordEncoder passwordEncoder;

    /** [team, project, owner X, member M, M의 비공개 분석 a]. M은 SENIOR 분석에 퀴즈를 풀었고 참여를 켜지 않았다. */
    private long[] setup() {
        long x = insertUser("wp1px", "BEGINNER");
        long m = insertUser("wp1pm", "BEGINNER");
        long team = insertTeam(x, "팀", "TEAM0W01", BASE);
        addMember(team, m, BASE.plusMinutes(1));
        shareLevel(team, m, "DETAIL"); // 공개 수준과 관계없이 참여를 켜지 않으면 안 보인다
        long p = insertTeamProject(team, x, URL, BASE);
        long a = urlAnalysis(m, URL, "SENIOR", "DONE", BASE.plusHours(1));
        attachVersion(a, 7);
        long file =
                insertFile(a, "backend/src/main/java/com/demo/AuthController.java", "controller");
        long quiz = insertQuiz(a);
        long q = question(quiz, a, file, "wp1p");
        insertAttempt(quiz, m, BASE.plusHours(2), answers(q, true));
        return new long[] {team, p, x, m, a};
    }

    @Test
    void AC9_참여를_켜지_않은_멤버의_비공개_분석은_상세와_목록_어디에도_없다() throws Exception {
        long[] s = setup();
        long team = s[0], p = s[1], x = s[2], m = s[3], a = s[4];

        String detail =
                perform(get(PROJECT, team, p), x)
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.analyzedMemberCount").value(0))
                        .andExpect(jsonPath("$.solvedMemberCount").value(0))
                        .andExpect(jsonPath("$.modules", hasSize(0)))
                        .andExpect(jsonPath("$.ncsUnits", hasSize(0)))
                        .andExpect(jsonPath("$.members[1].userId").value(m))
                        .andExpect(jsonPath("$.members[1].analysis", nullValue()))
                        .andExpect(jsonPath("$.members[1].lastAttempt", nullValue()))
                        .andExpect(jsonPath("$.members[1].modules", hasSize(0)))
                        .andExpect(jsonPath("$.members[1].hasQuiz").value(false))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(detail)
                .doesNotContain("\"analysisId\":" + a)
                .doesNotContain("SENIOR")
                .doesNotContain("\"versionNumber\":7");

        String list =
                perform(get(PROJECTS, team), x)
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$[0].analyzedMemberCount").value(0))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(list).doesNotContain("\"analysisId\":" + a);

        // 본인 화면에서도 켜기 전에는 기준 분석이 붙지 않는다
        perform(get(PROJECT, team, p), m)
                .andExpect(jsonPath("$.me.participating").value(false))
                .andExpect(jsonPath("$.me.analysisId", nullValue()))
                .andExpect(jsonPath("$.members[1].analysis", nullValue()));
    }

    @Test
    void AC10_켜면_최신_DONE_분석이_기준이_되고_끄면_돌아간다() throws Exception {
        long[] s = setup();
        long team = s[0], p = s[1], x = s[2], m = s[3], a = s[4];

        perform(put(PARTICIPATION, team, p), m)
                .andExpect(status().isOk())
                .andExpect(content().json("{\"participating\":true}"));
        perform(put(PARTICIPATION, team, p), m) // 멱등
                .andExpect(status().isOk())
                .andExpect(content().json("{\"participating\":true}"));
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM team_project_participants WHERE"
                                        + " team_project_id = ? AND user_id = ?",
                                p,
                                m))
                .isEqualTo(1);

        perform(get(PROJECT, team, p), m)
                .andExpect(jsonPath("$.me.participating").value(true))
                .andExpect(jsonPath("$.me.analysisId").value(a));
        perform(get(PROJECT, team, p), x)
                .andExpect(jsonPath("$.me.participating").value(false))
                .andExpect(jsonPath("$.analyzedMemberCount").value(1))
                .andExpect(jsonPath("$.solvedMemberCount").value(1))
                .andExpect(jsonPath("$.members[1].analysis.analysisId").value(a))
                .andExpect(jsonPath("$.members[1].analysis.level").value("SENIOR"))
                .andExpect(jsonPath("$.members[1].lastAttempt.score").value(1));
        perform(get(PROJECTS, team), x).andExpect(jsonPath("$[0].analyzedMemberCount").value(1));

        perform(delete(PARTICIPATION, team, p), m).andExpect(status().isNoContent());
        perform(delete(PARTICIPATION, team, p), m).andExpect(status().isNoContent()); // 멱등
        perform(get(PROJECT, team, p), x)
                .andExpect(jsonPath("$.analyzedMemberCount").value(0))
                .andExpect(jsonPath("$.members[1].analysis", nullValue()));
        perform(get(PROJECT, team, p), m).andExpect(jsonPath("$.me.participating").value(false));
    }

    @Test
    void AC10_멤버가_아니면_404_TEAM_404_없는_팀_프로젝트면_404_TEAM_016() throws Exception {
        long[] s = setup();
        long team = s[0], p = s[1];
        long outsider = insertUser("wp1po");
        long other = insertTeam(outsider, "남의팀", "TEAM0W02", BASE);
        long foreign = insertTeamProject(other, outsider, URL, BASE);

        perform(put(PARTICIPATION, team, p), outsider)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(delete(PARTICIPATION, team, p), outsider)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(put(PARTICIPATION, other, p), outsider)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_016"));
        perform(put(PARTICIPATION, team, foreign), s[3])
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_016"));
        perform(put(PARTICIPATION, team, p), (Long) null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    private int participations(long userId) {
        return count("SELECT COUNT(*) FROM team_project_participants WHERE user_id = ?", userId);
    }

    @Test
    void AC11_떠나거나_내보내지면_그_팀의_참여만_지워지고_다시_가입해도_꺼져_있다() throws Exception {
        long u = insertUser("wp1pu");
        long x = insertUser("wp1px2");
        long v = insertUser("wp1pv");
        long team = insertTeam(u, "팀", "TEAM0W03", BASE);
        long team2 = insertTeam(x, "팀2", "TEAM0W04", BASE);
        addMember(team, v, BASE);
        addMember(team2, v, BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        long p2 = insertTeamProject(team2, x, URL, BASE);
        participate(p, v);
        participate(p2, v);
        participate(p, u);

        perform(delete("/api/teams/{id}/members/me", team), v).andExpect(status().isNoContent());
        assertThat(participations(v)).isEqualTo(1);
        assertThat(participations(u)).isEqualTo(1);

        perform(delete("/api/teams/{id}/members/{userId}", team2, v), x)
                .andExpect(status().isNoContent());
        assertThat(participations(v)).isZero();

        perform(
                        post("/api/teams/join")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"inviteCode\":\"TEAM0W03\"}"),
                        v)
                .andExpect(status().isOk());
        perform(get(PROJECT, team, p), v).andExpect(jsonPath("$.me.participating").value(false));
    }

    @Test
    void AC11_회원_탈퇴하면_모든_참여가_지워지고_팀_프로젝트를_지우면_참여도_지워진다() throws Exception {
        long u = insertUser("wp1pu");
        long v = insertUser("wp1pv");
        jdbc.update(
                "UPDATE users SET password_hash = ? WHERE id = ?",
                passwordEncoder.encode(PASSWORD),
                v);
        long team = insertTeam(u, "팀", "TEAM0W05", BASE);
        addMember(team, v, BASE);
        long p = insertTeamProject(team, u, URL, BASE);
        long p2 = insertTeamProject(team, u, "https://github.com/demo/other", BASE);
        participate(p, v);
        participate(p, u);
        participate(p2, u);

        perform(
                        delete("/api/users/me")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"password\":\"" + PASSWORD + "\"}"),
                        v)
                .andExpect(status().isNoContent());
        assertThat(participations(v)).isZero();
        assertThat(participations(u)).isEqualTo(2);

        perform(delete(PROJECT, team, p2), u).andExpect(status().isNoContent());
        assertThat(participations(u)).isEqualTo(1);
    }
}
