package com.vibenote.team;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** WP-8 AC14·AC15 팀 프로젝트 직무 분포와 멤버 희망 직무 (docs/specs/WP-8-job.md). */
class TeamProjectJobsApiTest extends TeamProjectTestSupport {

    private static final String DATA_STD = "2001020409_16v3"; // 데이터 표준화 (DB 본선)
    private static final String DB_IMPL = "2001020405_19v4"; // 데이터베이스 구현 (DB 본선)
    private static final String SCREEN = "2001020225_23v6"; // 화면 구현 (응용SW, UI_UX 환승역)

    long team;
    long project;
    long u;
    long v;
    long w;
    long x;

    private void desired(long userId, String job) {
        jdbc.update("UPDATE users SET desired_job = ? WHERE id = ?", job, userId);
    }

    private long concept(String name, String ncsCode) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'database', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                "wp8-team-" + name);
        long id = lastId();
        jdbc.update(
                "INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, ?)", id, ncsCode);
        return id;
    }

    private void use(long analysisId, long conceptId) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)",
                analysisId,
                conceptId);
    }

    /** U(팀장, DETAIL, DB), V(SUMMARY, DB), W(HIDDEN, UI_UX), X(DETAIL, 없음). 모두 참여하고 기준 분석이 있다. */
    private void fixture() {
        u = insertUser("wp8tu", "JUNIOR");
        v = insertUser("wp8tv", "JUNIOR");
        w = insertUser("wp8tw", "JUNIOR");
        x = insertUser("wp8tx", "JUNIOR");
        team = insertTeam(u, "팀", "TEAMWP8J", BASE);
        addMember(team, v, BASE.plusMinutes(1));
        addMember(team, w, BASE.plusMinutes(2));
        addMember(team, x, BASE.plusMinutes(3));
        shareLevel(team, u, "DETAIL");
        shareLevel(team, v, "SUMMARY");
        shareLevel(team, w, "HIDDEN");
        shareLevel(team, x, "DETAIL");
        desired(u, "DB");
        desired(v, "DB");
        desired(w, "UI_UX");
        project = insertTeamProject(team, u, URL, BASE);
        long cu = concept("cu", DATA_STD);
        long cv = concept("cv", DB_IMPL);
        long cw = concept("cw", SCREEN);
        long cx = concept("cx", SCREEN);
        long au = urlAnalysis(u, URL, "JUNIOR", "DONE", BASE);
        long av = urlAnalysis(v, URL, "JUNIOR", "DONE", BASE);
        long aw = urlAnalysis(w, URL, "JUNIOR", "DONE", BASE);
        long ax = urlAnalysis(x, URL, "JUNIOR", "DONE", BASE);
        use(au, cu);
        use(av, cu); // 같은 개념은 한 번
        use(av, cv);
        use(aw, cw); // HIDDEN 멤버 분석은 세지 않는다
        use(ax, cx);
        for (long m : new long[] {u, v, w, x}) {
            participate(project, m);
        }
    }

    private ResultActions detail(long viewer) throws Exception {
        return mockMvc.perform(
                get(PROJECT, team, project).header(HttpHeaders.AUTHORIZATION, bearer(viewer)));
    }

    @Test
    void AC14_직무마다_희망_멤버_수와_코드_개념_수를_숨김_멤버_빼고_준다() throws Exception {
        fixture();
        detail(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobs", hasSize(6)))
                .andExpect(
                        jsonPath("$.jobs[*].code")
                                .value(
                                        contains(
                                                "DB",
                                                "APP_SW",
                                                "UI_UX",
                                                "SECURITY",
                                                "ARCHITECTURE",
                                                "TEST")))
                .andExpect(jsonPath("$.jobs[0].name").value("DB 엔지니어"))
                .andExpect(jsonPath("$.jobs[0].memberCount").value(2))
                .andExpect(jsonPath("$.jobs[0].conceptCount").value(2))
                .andExpect(jsonPath("$.jobs[1].memberCount").value(0))
                .andExpect(jsonPath("$.jobs[1].conceptCount").value(1))
                .andExpect(jsonPath("$.jobs[2].memberCount").value(0))
                .andExpect(jsonPath("$.jobs[2].conceptCount").value(1))
                .andExpect(jsonPath("$.jobs[3].conceptCount").value(0));
    }

    @Test
    void AC15_멤버_행의_희망_직무는_본인과_DETAIL_행만_보이고_기존_필드는_그대로다() throws Exception {
        fixture();
        // 행 순서: 팀장 U, V, W(HIDDEN은 남에게 행이 있어도 값이 비어 있다), X
        ResultActions r = detail(x).andExpect(status().isOk());
        r.andExpect(
                        jsonPath("$.members[?(@.userId == " + u + ")].desiredJob")
                                .value(contains("DB")))
                .andExpect(
                        jsonPath("$.members[?(@.userId == " + v + ")].desiredJob")
                                .value(contains(nullValue())))
                .andExpect(
                        jsonPath("$.members[?(@.userId == " + x + ")].desiredJob")
                                .value(contains(nullValue())))
                .andExpect(jsonPath("$.ncsUnits").isArray())
                .andExpect(jsonPath("$.modules").isArray())
                .andExpect(jsonPath("$.me.userId").value(x));
        // HIDDEN 멤버 행이 있다면 값은 비어 있다
        r.andExpect(
                jsonPath("$.members[?(@.userId == " + w + ")].desiredJob")
                        .value(org.hamcrest.Matchers.everyItem(nullValue())));
        // 본인은 SUMMARY여도 자기 값을 본다
        detail(v)
                .andExpect(
                        jsonPath("$.members[?(@.userId == " + v + ")].desiredJob")
                                .value(contains("DB")));
        detail(w)
                .andExpect(
                        jsonPath("$.members[?(@.userId == " + w + ")].desiredJob")
                                .value(contains("UI_UX")));
    }
}
