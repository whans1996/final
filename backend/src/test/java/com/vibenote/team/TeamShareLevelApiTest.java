package com.vibenote.team;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-1 팀 공개 수준 (T1, 결정 14, docs/specs/WP-1-visibility-security.md AC12·AC13). DETAIL은 전부, SUMMARY는
 * 팀 합계에만, HIDDEN은 합계에서도 빠진다. 본인 행과 담당 폴더는 늘 보인다.
 */
class TeamShareLevelApiTest extends TeamProjectTestSupport {

    private static final String SHARE_LEVEL = "/api/teams/{id}/members/me/share-level";
    private static final String UNDERSTANDING =
            "/api/teams/{id}/analyses/{analysisId}/understanding";

    // ── AC12 ──

    @Test
    void AC12_멤버는_내_공개_수준을_바꾸고_기본은_SUMMARY다() throws Exception {
        long o = insertUser("wp1so");
        long m = insertUser("wp1sm");
        long team = insertTeam(o, "팀", "TEAM0S01", BASE);
        addMember(team, m, BASE);

        perform(get("/api/teams/{id}", team), m)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myShareLevel").value("SUMMARY"));
        perform(put(SHARE_LEVEL, team), m, "{\"shareLevel\":\"DETAIL\"}")
                .andExpect(status().isOk())
                .andExpect(content().json("{\"shareLevel\":\"DETAIL\"}"));
        perform(get("/api/teams/{id}", team), m)
                .andExpect(jsonPath("$.myShareLevel").value("DETAIL"));
        perform(get("/api/teams/{id}", team), o)
                .andExpect(jsonPath("$.myShareLevel").value("SUMMARY"));
        perform(put(SHARE_LEVEL, team), m, "{\"shareLevel\":\"HIDDEN\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shareLevel").value("HIDDEN"));
    }

    @Test
    void AC12_목록_밖의_값이나_빈_값은_400_멤버가_아니면_404() throws Exception {
        long o = insertUser("wp1so");
        long x = insertUser("wp1sx");
        long team = insertTeam(o, "팀", "TEAM0S02", BASE);

        for (String body :
                new String[] {
                    "{\"shareLevel\":\"PUBLIC\"}",
                    "{\"shareLevel\":\"\"}",
                    "{}",
                    "{\"shareLevel\":null}"
                }) {
            perform(put(SHARE_LEVEL, team), o, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"));
        }
        perform(put(SHARE_LEVEL, team), x, "{\"shareLevel\":\"DETAIL\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(put(SHARE_LEVEL, team), (Long) null).andExpect(status().isUnauthorized());
    }

    // ── AC13 ──

    /**
     * [team, project, X, D, S, H, D의 분석]. X(팀장, SUMMARY)·D·S·H는 참여를 켜고 각자 기준 분석 퀴즈(controller 문항
     * 1개)를 맞혔다. 합계에 든 SUMMARY가 X·S 둘이라 D가 보면 합계가 보인다 (#454 리뷰: 합계에 든 멤버만 센다).
     */
    private long[] ac13() {
        long x = insertUser("wp1sx", "JUNIOR");
        long d = insertUser("wp1sd", "JUNIOR");
        long sm = insertUser("wp1ss", "JUNIOR");
        long h = insertUser("wp1sh", "JUNIOR");
        long team = insertTeam(x, "팀", "TEAM0S03", BASE);
        addMember(team, d, BASE.plusMinutes(1));
        addMember(team, sm, BASE.plusMinutes(2));
        addMember(team, h, BASE.plusMinutes(3));
        shareLevel(team, d, "DETAIL");
        shareLevel(team, h, "HIDDEN");
        long p = insertTeamProject(team, x, URL, BASE);
        long da = 0;
        for (long u : new long[] {x, d, sm, h}) {
            long a = urlAnalysis(u, URL, "JUNIOR", "DONE", BASE);
            long file =
                    insertFile(
                            a, "backend/src/main/java/com/demo/AuthController.java", "controller");
            long quiz = insertQuiz(a);
            long q = question(quiz, a, file, "wp1s" + u);
            insertAttempt(quiz, u, BASE.plusHours(1), answers(q, true));
            own(p, u, "backend/src/main/java/com/demo");
            participate(p, u);
            if (u == d) da = a;
        }
        return new long[] {team, p, x, d, sm, h, da};
    }

    private static void assertMasked(ResultActions r, int i, String level) throws Exception {
        String row = "$.members[" + i + "]";
        r.andExpect(jsonPath(row + ".shareLevel").value(level))
                .andExpect(jsonPath(row + ".nickname").isString())
                .andExpect(jsonPath(row + ".role").value("MEMBER"))
                .andExpect(jsonPath(row + ".ownedPaths[0]").value("backend/src/main/java/com/demo"))
                .andExpect(jsonPath(row + ".analysis", nullValue()))
                .andExpect(jsonPath(row + ".lastAttempt", nullValue()))
                .andExpect(jsonPath(row + ".mine", nullValue()))
                .andExpect(jsonPath(row + ".notMine", nullValue()))
                .andExpect(jsonPath(row + ".modules", hasSize(0)))
                .andExpect(jsonPath(row + ".hasQuiz").value(false));
    }

    @Test
    void AC13_팀_프로젝트에서_DETAIL만_개인_값이_보이고_SUMMARY는_합계에만_HIDDEN은_합계에서도_빠진다() throws Exception {
        long[] s = ac13();
        long team = s[0], p = s[1], x = s[2], d = s[3], sm = s[4], h = s[5];

        // #454: X가 보면 X·D를 뺀 SUMMARY가 S 하나라 합계를 숨긴다. D가 보면 SUMMARY가 X·S 둘이라 보인다
        perform(get(PROJECT, team, p), x)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalsHidden").value(true))
                .andExpect(jsonPath("$.modules", hasSize(0)))
                .andExpect(jsonPath("$.ncsUnits", hasSize(0)))
                .andExpect(jsonPath("$.analyzedMemberCount").value(3));
        ResultActions r =
                perform(get(PROJECT, team, p), d)
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.totalsHidden").value(false))
                        .andExpect(jsonPath("$.analyzedMemberCount").value(3))
                        .andExpect(jsonPath("$.solvedMemberCount").value(3))
                        .andExpect(jsonPath("$.modules[0].layer").value("controller"))
                        .andExpect(jsonPath("$.modules[0].correct").value(3))
                        .andExpect(jsonPath("$.modules[0].total").value(3))
                        .andExpect(jsonPath("$.members[1].userId").value(d))
                        .andExpect(jsonPath("$.members[1].shareLevel").value("DETAIL"))
                        .andExpect(jsonPath("$.members[1].analysis.level").value("JUNIOR"))
                        .andExpect(jsonPath("$.members[1].hasQuiz").value(true))
                        .andExpect(jsonPath("$.members[1].lastAttempt.score").value(1))
                        .andExpect(jsonPath("$.members[1].mine.total").value(1))
                        .andExpect(jsonPath("$.members[2].userId").value(sm))
                        .andExpect(jsonPath("$.members[3].userId").value(h));
        assertMasked(r, 2, "SUMMARY");
        assertMasked(r, 3, "HIDDEN");

        // 본인 행은 자기 공개 수준과 관계없이 전부 보인다. 합계는 보는 사람과 관계없이 같다
        perform(get(PROJECT, team, p), h)
                .andExpect(jsonPath("$.analyzedMemberCount").value(3))
                .andExpect(jsonPath("$.members[3].analysis.level").value("JUNIOR"))
                .andExpect(jsonPath("$.members[3].lastAttempt.score").value(1))
                .andExpect(jsonPath("$.members[2].analysis", nullValue()));
        perform(get(PROJECT, team, p), sm)
                .andExpect(jsonPath("$.members[2].lastAttempt.score").value(1))
                .andExpect(jsonPath("$.members[2].mine.total").value(1));
        // 목록의 분석한 멤버 수도 HIDDEN을 뺀다
        perform(get(PROJECTS, team), x).andExpect(jsonPath("$[0].analyzedMemberCount").value(3));
    }

    @Test
    void AC13_팀_공유_분석_이해도도_같은_규칙이다() throws Exception {
        long[] s = ac13();
        long team = s[0], x = s[2], d = s[3], sm = s[4], h = s[5], da = s[6];
        jdbc.update(
                "INSERT INTO team_analyses (team_id, analysis_id, shared_at) VALUES (?, ?, ?)",
                team,
                da,
                BASE);
        long quiz =
                jdbc.queryForObject("SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, da);
        long q =
                jdbc.queryForObject(
                        "SELECT MIN(id) FROM quiz_questions WHERE quiz_id = ?", Long.class, quiz);
        insertAttempt(quiz, sm, BASE.plusHours(3), answers(q, false));
        insertAttempt(quiz, h, BASE.plusHours(3), answers(q, false));
        insertAttempt(quiz, x, BASE.plusHours(3), answers(q, false));

        // #454: X가 보면 SUMMARY가 S 하나라 정답률을 숨기고, D가 보면 X·S 둘이라 보인다
        perform(get(UNDERSTANDING, team, da), x)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalsHidden").value(true))
                .andExpect(jsonPath("$.modules[0].correctRate", nullValue()));
        perform(get(UNDERSTANDING, team, da), d)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalsHidden").value(false))
                .andExpect(jsonPath("$.solvedMemberCount").value(3))
                .andExpect(jsonPath("$.modules[0].layer").value("controller"))
                .andExpect(jsonPath("$.modules[0].correctRate").value(33))
                .andExpect(jsonPath("$.members[1].userId").value(d))
                .andExpect(jsonPath("$.members[1].shareLevel").value("DETAIL"))
                .andExpect(jsonPath("$.members[1].lastAttempt.score").value(1))
                .andExpect(jsonPath("$.members[2].userId").value(sm))
                .andExpect(jsonPath("$.members[2].shareLevel").value("SUMMARY"))
                .andExpect(jsonPath("$.members[2].lastAttempt", nullValue()))
                .andExpect(jsonPath("$.members[2].modules", hasSize(0)))
                .andExpect(jsonPath("$.members[3].shareLevel").value("HIDDEN"))
                .andExpect(jsonPath("$.members[3].lastAttempt", nullValue()));
        perform(get(UNDERSTANDING, team, da), h)
                .andExpect(jsonPath("$.solvedMemberCount").value(3))
                .andExpect(jsonPath("$.members[3].lastAttempt.score").value(0));
        // 팀 공유 분석 목록 카드("n명 풀이")도 같은 합계 규칙: HIDDEN은 빠진다 (리뷰 지적)
        perform(get("/api/teams/{id}/analyses", team), x)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].analysisId").value(da))
                .andExpect(jsonPath("$[0].solvedMemberCount").value(3));
    }
}
