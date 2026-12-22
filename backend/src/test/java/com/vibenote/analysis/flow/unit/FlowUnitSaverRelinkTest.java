package com.vibenote.analysis.flow.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.full.RouteStep;
import com.vibenote.analysis.full.StaticRoute;
import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 이슈 581: 흐름 단원을 다시 만들면({@link FlowUnitSaver#save}) 지워진 단원에 달린 흐름 설명의 {@code flow_unit_id}가 SET
 * NULL이 되어, 통과한 설명이 대시보드 주 지표 "설명할 수 있는 흐름"(FR-1g AC78)에서 빠졌다. 같은 method·path로 다시 만든 단원에 설명을 다시
 * 잇는다.
 */
class FlowUnitSaverRelinkTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;
    @Autowired FlowUnitSaver saver;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@fu581.test'");
    }

    // ── 데이터 ──

    private long user(String name) {
        return userService.signup(
                new SignupRequest(name + "@fu581.test", "vibe1234", name, "JUNIOR"));
    }

    private long analysis(long userId) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                    + " level, status, is_public, full_analysis, created_at) VALUES (?, ?, 'ZIP',"
                    + " 'todo-app', 'todo-app', 'JUNIOR', 'DONE', FALSE, TRUE, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    private static StaticRoute route(String method, String path) {
        return new StaticRoute(
                method,
                path,
                List.of(
                        new RouteStep(
                                1,
                                "controller",
                                1L,
                                "TodoController.java",
                                "list",
                                10,
                                20,
                                null,
                                true),
                        new RouteStep(
                                2, "service", 2L, "TodoService.java", "list", 5, 15, null, true)));
    }

    /** LLM 초안 없이(이름은 METHOD path) 흐름 단원을 저장한다. */
    private void save(long analysisId, StaticRoute... routes) {
        saver.save(
                analysisId,
                new FlowUnitGenerator.Result(
                        Arrays.stream(routes)
                                .map(r -> new FlowUnitGenerator.Generated(r, null, true))
                                .toList(),
                        false,
                        0,
                        null),
                Map.of());
    }

    private long unitId(long analysisId, String method, String path) {
        return jdbc.queryForObject(
                "SELECT id FROM analysis_flow_units WHERE analysis_id = ? AND method = ? AND path"
                        + " = ?",
                Long.class,
                analysisId,
                method,
                path);
    }

    /** 번호(no) 순 단원 id. */
    private List<Long> unitIds(long analysisId) {
        return jdbc.queryForList(
                "SELECT id FROM analysis_flow_units WHERE analysis_id = ? ORDER BY no",
                Long.class,
                analysisId);
    }

    /** 흐름 대상 내 말로 설명 (DONE). 넣은 행 id. */
    private long explain(long userId, long analysisId, long unitId, boolean passed) {
        LocalDateTime at = LocalDateTime.now(KST).withNano(0).minusHours(1);
        jdbc.update(
                "INSERT INTO self_explanations (user_id, concept_id, analysis_id, flow_unit_id,"
                        + " level, text, status, passed, requested_at, completed_at) VALUES (?,"
                        + " NULL, ?, ?, 'JUNIOR', '요청을 받아 서비스로 넘깁니다', 'DONE', ?, ?, ?)",
                userId,
                analysisId,
                unitId,
                passed,
                at,
                at);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private Long linkedUnit(long explanationId) {
        return jdbc.queryForObject(
                "SELECT flow_unit_id FROM self_explanations WHERE id = ?",
                Long.class,
                explanationId);
    }

    /** 단원 목록(배우기 방)의 "설명 통과한 흐름" 수. */
    private void expectUnitsExplained(long userId, long analysisId, int explained)
            throws Exception {
        mockMvc.perform(
                        get("/api/analyses/{id}/flow-units", analysisId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer "
                                                + tokenProvider.createAccessToken(userId, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.explained").value(explained));
    }

    private void expectExplained(long userId, int explained) throws Exception {
        mockMvc.perform(
                        get("/api/users/me/learning-summary")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer "
                                                + tokenProvider.createAccessToken(userId, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.explainableFlows.explained").value(explained));
    }

    // ── 테스트 ──

    @Test
    void AC78_흐름_단원을_다시_만들어도_통과한_설명은_주_지표에_남는다() throws Exception {
        long u = user("relinksame");
        long a = analysis(u);
        save(a, route("GET", "/api/todos"), route("POST", "/api/todos"));
        long get = explain(u, a, unitId(a, "GET", "/api/todos"), true);
        long post = explain(u, a, unitId(a, "POST", "/api/todos"), true);
        expectExplained(u, 2);

        // 같은 경로로 다시 만든다 (순서만 바뀜). 단원 행은 지우고 다시 넣어 id가 바뀐다
        save(a, route("POST", "/api/todos"), route("GET", "/api/todos"));

        assertThat(linkedUnit(get)).isEqualTo(unitId(a, "GET", "/api/todos"));
        assertThat(linkedUnit(post)).isEqualTo(unitId(a, "POST", "/api/todos"));
        expectExplained(u, 2);
        // 단원 진행(배우기 방)에도 통과가 남는다
        expectUnitsExplained(u, a, 2);
    }

    @Test
    void AC78_다시_만든_뒤_사라진_경로의_설명은_잇지_않고_남은_경로만_센다() throws Exception {
        long u = user("relinkgone");
        long other = user("relinkother");
        long a = analysis(u);
        save(a, route("GET", "/api/todos"), route("DELETE", "/api/todos/{id}"));
        long kept = explain(u, a, unitId(a, "GET", "/api/todos"), true);
        long failed = explain(u, a, unitId(a, "GET", "/api/todos"), false);
        long gone = explain(u, a, unitId(a, "DELETE", "/api/todos/{id}"), true);
        long others = explain(other, a, unitId(a, "GET", "/api/todos"), true);

        // DELETE 경로는 빠지고 같은 path의 다른 method(PUT)가 새로 생긴다
        save(a, route("GET", "/api/todos"), route("PUT", "/api/todos/{id}"));

        long newGet = unitId(a, "GET", "/api/todos");
        assertThat(linkedUnit(kept)).isEqualTo(newGet);
        assertThat(linkedUnit(failed)).isEqualTo(newGet); // 통과 못 한 기록도 같은 단원에 남는다
        assertThat(linkedUnit(others)).isEqualTo(newGet); // 다른 회원의 설명도
        assertThat(linkedUnit(gone)).isNull();
        expectExplained(u, 1);
        expectExplained(other, 1);
    }

    @Test
    void AC78_지운_통과_설명도_다시_잇고_선택_단원의_설명은_그대로_둔다() throws Exception {
        long u = user("relinkdel");
        long a = analysis(u);
        save(a, route("GET", "/api/todos"));
        long deleted = explain(u, a, unitId(a, "GET", "/api/todos"), true);
        jdbc.update(
                "UPDATE self_explanations SET deleted_at = NOW(), text = NULL WHERE id = ?",
                deleted);
        // 선택 단원(CUSTOM)은 다시 만들기 때 지우지 않는다 (FR-1d AC48)
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, steps,"
                        + " grounded, created_at, source, status, created_by) VALUES (?, 101,"
                        + " 'CUSTOM', 'custom', '내가 고른 코드', '[]', 1, NOW(), 'CUSTOM', 'DONE', ?)",
                a,
                u);
        long customUnit = unitId(a, "CUSTOM", "custom");
        long custom = explain(u, a, customUnit, true);
        expectExplained(u, 2);

        save(a, route("GET", "/api/todos"));

        // 지운 설명도 통과한 사실은 주 지표가 센다 (FR-1g AC78)
        assertThat(linkedUnit(deleted)).isEqualTo(unitId(a, "GET", "/api/todos"));
        assertThat(linkedUnit(custom)).isEqualTo(customUnit);
        expectExplained(u, 2);
    }

    @Test
    void AC78_같은_method_path_단원이_둘이면_앞_번호_단원에_잇는다() throws Exception {
        long u = user("relinkdup");
        long a = analysis(u);
        save(a, route("GET", "/api/todos"), route("GET", "/api/todos"));
        List<Long> before = unitIds(a);
        long first = explain(u, a, before.get(0), true);
        long second = explain(u, a, before.get(1), true);

        save(a, route("GET", "/api/todos"), route("GET", "/api/todos"));

        List<Long> after = unitIds(a);
        assertThat(after).hasSize(2).doesNotContainAnyElementsOf(before);
        assertThat(linkedUnit(first)).isEqualTo(after.get(0));
        assertThat(linkedUnit(second)).isEqualTo(after.get(0));
    }
}
