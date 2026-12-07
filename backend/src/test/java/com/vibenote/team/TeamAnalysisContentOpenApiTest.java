package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * WP-10 K5 팀 공유 분석 "내용도 공개" (docs/specs/WP-10-team-status.md AC17~AC19). 켜면 비공개 분석이어도 그 팀의 지금 멤버가
 * 공개 분석을 남이 볼 때와 같은 범위(선별 파일만)로 읽는다. 쓰기는 여전히 주인만.
 */
class TeamAnalysisContentOpenApiTest extends TeamTestSupport {

    @Autowired private TeamService teamService;
    @Autowired private SqlSessionTemplate sqlSession;

    private static final String ANALYSES = "/api/teams/{id}/analyses";
    private static final String ANALYSIS = "/api/teams/{id}/analyses/{analysisId}";

    private long selectedFile;
    private long hiddenFile;

    /** 비공개 DONE 분석(퀴즈 1문항, 선별 파일 1개·선별 밖 파일 1개). */
    private long privateAnalysis(long userId, String status) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at) VALUES (?, ?, 'ZIP', 'k5', 'k5',"
                        + " 'JUNIOR', ?, 100, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                status,
                BASE);
        long id = lastId();
        jdbc.update("INSERT INTO quizzes (analysis_id, created_at) VALUES (?, ?)", id, BASE);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index,"
                        + " explanation) VALUES (?, '질문', '[\"a\", \"b\", \"c\", \"d\"]', 0, '해설')",
                lastId());
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash) VALUES (?,"
                        + " 'src/A.java', 'service', SHA2(?, 256))",
                id,
                TestBlobs.put(jdbc, "class A {}"));
        selectedFile = lastId();
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, 'application.yml', 'config', FALSE, SHA2(?, 256))",
                id,
                TestBlobs.put(jdbc, "password: [REDACTED]"));
        hiddenFile = lastId();
        return id;
    }

    private void shareOpen(long teamId, long analysisId, boolean open) {
        jdbc.update(
                "INSERT INTO team_analyses (team_id, analysis_id, shared_at, content_open) VALUES"
                        + " (?, ?, ?, ?)",
                teamId,
                analysisId,
                BASE,
                open);
    }

    private Boolean contentOpen(long teamId, long analysisId) {
        return jdbc.queryForObject(
                "SELECT content_open FROM team_analyses WHERE team_id = ? AND analysis_id = ?",
                Boolean.class,
                teamId,
                analysisId);
    }

    private record Setup(long team, long u, long v, long w) {}

    /** 팀장 W, 멤버 U(분석 주인)·V. */
    private Setup setup(String code) {
        long w = insertUser("k5w" + code);
        long u = insertUser("k5u" + code);
        long v = insertUser("k5v" + code);
        long team = insertTeam(w, "팀", "TEAMK5" + code, BASE);
        addMember(team, u, BASE);
        addMember(team, v, BASE);
        return new Setup(team, u, v, w);
    }

    @Test
    void WP10_AC17_openContent를_켜고_공유하면_content_open이_참이고_목록에_contentOpen이_있다() throws Exception {
        Setup s = setup("01");
        long open = privateAnalysis(s.u(), "DONE");
        long closed = privateAnalysis(s.u(), "DONE");

        perform(
                        post(ANALYSES, s.team()),
                        s.u(),
                        "{\"analysisId\":" + open + ",\"openContent\":true}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.openContent").value(true));
        perform(post(ANALYSES, s.team()), s.u(), "{\"analysisId\":" + closed + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.openContent").value(false));

        assertThat(contentOpen(s.team(), open)).isTrue();
        assertThat(contentOpen(s.team(), closed)).isFalse();
        perform(get(ANALYSES, s.team()), s.v())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.analysisId == " + open + ")].contentOpen").value(true))
                .andExpect(
                        jsonPath("$[?(@.analysisId == " + closed + ")].contentOpen").value(false));
    }

    @Test
    void WP10_AC18_공유한_사람만_내용_공개를_바꾸고_팀장은_403_값이_없으면_400() throws Exception {
        Setup s = setup("02");
        long a = privateAnalysis(s.u(), "DONE");
        shareOpen(s.team(), a, true);

        perform(put(ANALYSIS, s.team(), a), s.u(), "{\"openContent\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analysisId").value(a))
                .andExpect(jsonPath("$.openContent").value(false));
        assertThat(contentOpen(s.team(), a)).isFalse();

        perform(put(ANALYSIS, s.team(), a), s.w(), "{\"openContent\":true}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TEAM_018"))
                .andExpect(jsonPath("$.message").value("공유한 사람만 내용 공개를 바꿀 수 있습니다."));
        perform(put(ANALYSIS, s.team(), a), s.u(), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.openContent").exists());
        assertThat(contentOpen(s.team(), a)).isFalse();

        // 팀 밖 사람은 형식이 틀려도 404가 먼저, 공유 안 된 분석은 TEAM_006
        long x = insertUser("k5x02");
        perform(put(ANALYSIS, s.team(), a), x, "{}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        long notShared = privateAnalysis(s.u(), "DONE");
        perform(put(ANALYSIS, s.team(), notShared), s.u(), "{\"openContent\":true}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_006"));
    }

    @Test
    void WP10_AC19_내용_공개된_분석은_팀원이_공개_분석과_같은_범위로_읽고_쓰기는_404() throws Exception {
        Setup s = setup("03");
        long a = privateAnalysis(s.u(), "DONE");
        shareOpen(s.team(), a, true);

        String[] reads = {
            "/api/analyses/" + a,
            "/api/analyses/" + a + "/files",
            "/api/analyses/" + a + "/files/" + selectedFile,
            "/api/analyses/" + a + "/concepts",
            "/api/analyses/" + a + "/flows"
        };
        for (String url : reads) {
            perform(get(url), s.v()).andExpect(status().isOk());
        }
        // 선별 밖 파일은 공개 분석을 남이 볼 때처럼 받지 못한다 (WP-1 V2)
        perform(get("/api/analyses/{id}/files/{f}", a, hiddenFile), s.v())
                .andExpect(status().isNotFound());
        perform(get("/api/analyses/{id}/files", a).param("selected", "false"), s.v())
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        MockHttpServletRequestBuilder[] writes = {
            patch("/api/analyses/{id}", a)
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"x\"}"),
            patch("/api/analyses/{id}/visibility", a)
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content("{\"isPublic\":true}"),
            delete("/api/analyses/{id}", a)
        };
        for (MockHttpServletRequestBuilder req : writes) {
            perform(req, s.v())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        }
    }

    @Test
    void WP10_AC19_내용_공개가_꺼졌거나_팀을_떠났거나_분석이_DONE이_아니거나_주인이_탈퇴하면_404() throws Exception {
        Setup s = setup("04");
        long closed = privateAnalysis(s.u(), "DONE");
        shareOpen(s.team(), closed, false);
        long running = privateAnalysis(s.u(), "EXPLAINING");
        shareOpen(s.team(), running, true);
        long open = privateAnalysis(s.u(), "DONE");
        shareOpen(s.team(), open, true);
        long outsider = insertUser("k5x04");

        expectHidden(closed, s.v());
        expectHidden(running, s.v());
        expectHidden(open, outsider);
        perform(get("/api/analyses/{id}", open), s.v()).andExpect(status().isOk());

        teamService.leave(s.team(), s.v());
        expectHidden(open, s.v());

        perform(get("/api/analyses/{id}", open), s.w()).andExpect(status().isOk());
        withdraw(s.u());
        // 테스트 트랜잭션 안이라 jdbc로 바꾼 행은 MyBatis 세션 캐시(같은 조회의 앞 결과)를 비우지 않는다
        sqlSession.clearCache();
        expectHidden(open, s.w());
    }

    @Test
    void WP10_AC19_삭제된_분석은_내용_공개여도_404() throws Exception {
        Setup s = setup("05");
        long a = privateAnalysis(s.u(), "DONE");
        shareOpen(s.team(), a, true);
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", a);

        expectHidden(a, s.v());
    }

    private void expectHidden(long analysisId, long viewer) throws Exception {
        perform(get("/api/analyses/{id}", analysisId), viewer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }
}
