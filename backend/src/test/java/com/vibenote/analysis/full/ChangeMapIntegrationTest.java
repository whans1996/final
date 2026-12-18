package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.llm.LlmBudget;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * AX-1 C4 AC26·AC27(테스트 대상·마이그레이션 변경)과 AC32·AC33(변경 지도) 통합 테스트. mock LLM이 테스트 파일 이름으로 대상 파일을 고르고
 * CREATE TABLE에서 테이블 이름을 뽑는다. 원문마다 nonce를 넣어 전역 요약 캐시가 겹치지 않게 한다.
 */
class ChangeMapIntegrationTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final String SERVICE = "be/service/TodoService.java";
    private static final String CONTROLLER = "be/web/TodoController.java";
    private static final String TEST = "be/test/TodoServiceTest.java";
    private static final String LEGACY = "be/web/LegacyController.java";
    private static final String ADDED = "be/web/TagController.java";

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;
    @Autowired FullRunMapper mapper;
    @Autowired FullAnalysisJob job;
    @Autowired Clock clock;

    @MockitoBean LlmBudget llmBudget;

    private String nonce;
    private LocalDateTime at;

    @BeforeEach
    void setUp() {
        given(llmBudget.available()).willReturn(true);
        nonce = UUID.randomUUID().toString();
        at = LocalDateTime.now(KST).withNano(0).minusHours(1);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@ax1c4.test'");
    }

    // ── 데이터 ──

    private long user(String name) {
        return userService.signup(
                new SignupRequest(name + "@ax1c4.test", "vibe1234", name, "JUNIOR"));
    }

    private long analysis(long userId, long projectId, Long baseId, boolean isPublic) {
        at = at.plusMinutes(1);
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, is_public, full_analysis, base_analysis_id, created_at)"
                        + " VALUES (?, ?, 'ZIP', 'todo-app', 'todo-app', 'JUNIOR', 'DONE', ?, 1,"
                        + " ?, ?)",
                userId,
                projectId,
                isPublic,
                baseId,
                at);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    private long file(
            long analysisId, String path, String layer, boolean selected, String content) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, ?, ?, ?, SHA2(?, 256))",
                analysisId,
                path,
                layer,
                selected,
                TestBlobs.put(jdbc, content));
        return fileId(analysisId, path);
    }

    private long fileId(long analysisId, String path) {
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ? AND path = ?",
                Long.class,
                analysisId,
                path);
    }

    private String java(String name, String body) {
        return "// " + nonce + "\npublic class " + name + " {\n    " + body + "\n}\n";
    }

    private void runNow(long analysisId) {
        mapper.insertRun(analysisId, FullRunService.initialPhases(), LocalDateTime.now(clock));
        job.run(analysisId, 1);
    }

    private ResultActions perform(MockHttpServletRequestBuilder req, Long userId) throws Exception {
        if (userId != null) {
            req.header(
                    "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
        }
        return mockMvc.perform(req);
    }

    // ── AC26·AC27 ──

    @Test
    void AC26_테스트_파일은_검증_대상을_채우고_대상_파일에는_확인하는_테스트가_보인다() throws Exception {
        long me = user("ac26me");
        long other = user("ac26o");
        long id = analysis(me, TestProjects.zip(jdbc, me), null, true);
        long service = file(id, SERVICE, "service", true, java("TodoService", "void add() {}"));
        long test =
                file(
                        id,
                        TEST,
                        "test",
                        false,
                        java("TodoServiceTest", "@Test void adds() { new TodoService(); }"));

        runNow(id);

        perform(get("/api/analyses/{id}/files/{fileId}/digest", id, test), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("TEST"))
                .andExpect(jsonPath("$.verifies").isString())
                .andExpect(jsonPath("$.targets").value(contains(SERVICE)));
        perform(get("/api/analyses/{id}/files/{fileId}/digest", id, service), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.testedBy.length()").value(1))
                .andExpect(jsonPath("$.testedBy[0].fileId").value(test))
                .andExpect(jsonPath("$.testedBy[0].path").value(TEST))
                .andExpect(jsonPath("$.testedBy[0].verifies").isString());
        // 선별 밖 테스트는 주인이 아니면 보이지 않는다 (AC21)
        perform(get("/api/analyses/{id}/files/{fileId}/digest", id, service), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.testedBy.length()").value(0));
    }

    @Test
    void AC27_마이그레이션은_SQL에_있는_테이블만_schemaChange로_준다() throws Exception {
        long me = user("ac27");
        long id = analysis(me, TestProjects.zip(jdbc, me), null, false);
        long migration =
                file(
                        id,
                        "be/db/migration/V2__tags.sql",
                        "migration",
                        false,
                        "-- " + nonce + "\nCREATE TABLE tags (\n  id BIGINT PRIMARY KEY\n);\n");

        runNow(id);

        perform(get("/api/analyses/{id}/files/{fileId}/digest", id, migration), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("MIGRATION"))
                .andExpect(jsonPath("$.schemaChange").value(contains("tags")));
        perform(get("/api/analyses/{id}/map", id), me)
                .andExpect(jsonPath("$.layers[0].group").value("DATA"))
                .andExpect(jsonPath("$.layers[0].modules[0].files[0].kind").value("MIGRATION"));
    }

    // ── AC32·AC33 변경 지도 ──

    /** 기준 분석: 서비스(옛 내용)·컨트롤러·지울 컨트롤러. 새 분석: 서비스(새 내용)·컨트롤러(같음)·더한 컨트롤러. */
    private long[] versions(long me, boolean storedBase, boolean isPublic) {
        long project = TestProjects.zip(jdbc, me);
        long base = analysis(me, project, null, false);
        file(base, SERVICE, "service", true, java("TodoService", "void add() {}"));
        file(base, CONTROLLER, "controller", true, java("TodoController", "void list() {}"));
        file(base, LEGACY, "controller", false, java("LegacyController", "void old() {}"));
        runNow(base);
        long now = analysis(me, project, storedBase ? base : null, isPublic);
        file(
                now,
                SERVICE,
                "service",
                true,
                java("TodoService", "void add() {}\n    void done() {}"));
        file(now, CONTROLLER, "controller", true, java("TodoController", "void list() {}"));
        file(now, ADDED, "controller", false, java("TagController", "void tags() {}"));
        runNow(now);
        return new long[] {base, now};
    }

    @Test
    void AC32_기준_분석이_있으면_바뀐_파일과_모듈을_표시하고_changed_true면_그것만_준다() throws Exception {
        long me = user("ac32");
        long[] v = versions(me, true, false);

        perform(get("/api/analyses/{id}/map", v[1]), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base.analysisId").value(v[0]))
                .andExpect(
                        jsonPath("$.layers[?(@.group=='API')].modules[0].changed")
                                .value(contains("MODIFIED")))
                .andExpect(
                        jsonPath("$..files[?(@.path=='" + ADDED + "')].change")
                                .value(contains("ADDED")))
                .andExpect(
                        jsonPath("$..files[?(@.path=='" + SERVICE + "')].change")
                                .value(contains("MODIFIED")))
                .andExpect(
                        jsonPath("$..files[?(@.path=='" + CONTROLLER + "')].change")
                                .value(contains((Object) null)));

        perform(get("/api/analyses/{id}/map", v[1]).param("changed", "true"), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..files[*].path").value(contains(ADDED, SERVICE)));
    }

    @Test
    void AC32_바뀐_파일_해설에는_기준_분석의_이전_요약이_붙고_같은_파일은_없다() throws Exception {
        long me = user("ac32p");
        long[] v = versions(me, true, false);

        perform(get("/api/analyses/{id}/files/{fileId}/digest", v[1], fileId(v[1], SERVICE)), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previous.analysisId").value(v[0]))
                .andExpect(jsonPath("$.previous.summary").value(containsString("TodoService")));
        perform(get("/api/analyses/{id}/files/{fileId}/digest", v[1], fileId(v[1], CONTROLLER)), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previous").doesNotExist());
    }

    @Test
    void AC42_base로_고른_이전_분석과_비교하고_고를_수_없는_base면_기본_기준을_쓴다_Codex_리뷰() throws Exception {
        long me = user("ac42b");
        long[] v = versions(me, true, false);
        long project =
                jdbc.queryForObject(
                        "SELECT project_id FROM analyses WHERE id = ?", Long.class, v[1]);
        // 셋째 분석은 둘째와 같은 원문이고 저장한 기준이 둘째다
        long third = analysis(me, project, v[1], false);
        file(
                third,
                SERVICE,
                "service",
                true,
                java("TodoService", "void add() {}\n    void done() {}"));
        file(third, CONTROLLER, "controller", true, java("TodoController", "void list() {}"));
        file(third, ADDED, "controller", false, java("TagController", "void tags() {}"));
        runNow(third);

        perform(get("/api/analyses/{id}/map", third), me)
                .andExpect(jsonPath("$.base.analysisId").value(v[1]))
                .andExpect(
                        jsonPath("$..files[?(@.path=='" + SERVICE + "')].change")
                                .value(contains((Object) null)));
        perform(get("/api/analyses/{id}/map", third).param("base", String.valueOf(v[0])), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base.analysisId").value(v[0]))
                .andExpect(
                        jsonPath("$..files[?(@.path=='" + SERVICE + "')].change")
                                .value(contains("MODIFIED")));
        // 남의 분석·자기 자신은 고를 수 없어 기본 기준
        long other = user("ac42o");
        long others = analysis(other, TestProjects.zip(jdbc, other), null, false);
        perform(get("/api/analyses/{id}/map", third).param("base", String.valueOf(others)), me)
                .andExpect(jsonPath("$.base.analysisId").value(v[1]));
        perform(get("/api/analyses/{id}/map", third).param("base", String.valueOf(third)), me)
                .andExpect(jsonPath("$.base.analysisId").value(v[1]));
    }

    @Test
    void AC32_저장한_기준이_없어도_비교할_이전_분석이_있으면_그것과_비교한다() throws Exception {
        long me = user("ac32c");
        long[] v = versions(me, false, false);

        perform(get("/api/analyses/{id}/map", v[1]), me)
                .andExpect(jsonPath("$.base.analysisId").value(v[0]))
                .andExpect(
                        jsonPath("$..files[?(@.path=='" + SERVICE + "')].change")
                                .value(contains("MODIFIED")));
    }

    @Test
    void AC33_지워진_파일은_모듈_키와_함께_오고_주인이_아니면_변경_정보가_없다() throws Exception {
        long me = user("ac33me");
        long other = user("ac33o");
        long[] v = versions(me, true, true);

        perform(get("/api/analyses/{id}/map", v[1]), me)
                .andExpect(jsonPath("$.deletedFiles.length()").value(1))
                .andExpect(jsonPath("$.deletedFiles[0].path").value(LEGACY))
                .andExpect(jsonPath("$.deletedFiles[0].moduleKey").value("be/web"));

        perform(get("/api/analyses/{id}/map", v[1]), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base").doesNotExist())
                .andExpect(jsonPath("$.deletedFiles.length()").value(0))
                .andExpect(
                        jsonPath("$..files[?(@.path=='" + SERVICE + "')].change")
                                .value(contains((Object) null)));
        perform(get("/api/analyses/{id}/files/{fileId}/digest", v[1], fileId(v[1], SERVICE)), other)
                .andExpect(jsonPath("$.previous").doesNotExist());
    }

    @Test
    void AC32_기준이_없으면_base는_null이고_change도_null이다() throws Exception {
        long me = user("ac32n");
        long id = analysis(me, TestProjects.zip(jdbc, me), null, false);
        file(id, SERVICE, "service", true, java("TodoService", "void add() {}"));
        runNow(id);

        perform(get("/api/analyses/{id}/map", id), me)
                .andExpect(jsonPath("$.base").doesNotExist())
                .andExpect(jsonPath("$.deletedFiles.length()").value(0))
                .andExpect(jsonPath("$..files[0].change").value(contains((Object) null)));
        assertThat(nonce).isNotBlank();
    }
}
