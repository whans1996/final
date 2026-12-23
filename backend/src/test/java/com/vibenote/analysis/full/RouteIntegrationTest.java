package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.llm.LlmBudget;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * AX-1 C3 요청 경로 (AC23~AC25) 통합 테스트. 가짜 할 일 프로젝트는 {@link StaticRouteBuilderTest}의 원문에 nonce 주석을 끝에
 * 붙여 쓴다 (캐시가 테스트 사이에 섞이지 않게, 줄 번호는 그대로). eval 데이터는 쓰지 않는다.
 */
class RouteIntegrationTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;
    @Autowired FullRunMapper mapper;
    @Autowired FullAnalysisJob job;
    @Autowired Clock clock;

    @MockitoSpyBean LlmClient llmClient;
    @MockitoBean LlmBudget llmBudget;

    private String nonce;

    @BeforeEach
    void setUp() {
        given(llmBudget.available()).willReturn(true);
        nonce = UUID.randomUUID().toString();
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@ax1route.test'");
    }

    private long user(String name) {
        return userService.signup(
                new SignupRequest(name + "@ax1route.test", "vibe1234", name, "JUNIOR"));
    }

    private long analysis(long userId, boolean isPublic) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                    + " level, status, is_public, full_analysis, created_at) VALUES (?, ?, 'ZIP',"
                    + " 'todo-app', 'todo-app', 'JUNIOR', 'DONE', ?, 1, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                isPublic,
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    private long file(
            long analysisId, String path, String layer, boolean selected, String content) {
        String body =
                content
                        + (path.endsWith(".xml") ? "<!-- " : "// ")
                        + nonce
                        + (path.endsWith(".xml") ? " -->\n" : "\n");
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, ?, ?, ?, SHA2(?, 256))",
                analysisId,
                path,
                layer,
                selected,
                TestBlobs.put(jdbc, body));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    /** js → controller → service → mapper → xml. 선별은 controller·js만 (service·mapper는 선별 밖). */
    private long todoApp(long userId, boolean isPublic) {
        long id = analysis(userId, isPublic);
        file(id, "frontend/src/api/todo.js", "js", true, StaticRouteBuilderTest.API_JS);
        file(
                id,
                "backend/src/main/java/com/example/todo/web/TodoController.java",
                "controller",
                true,
                StaticRouteBuilderTest.CONTROLLER);
        file(
                id,
                "backend/src/main/java/com/example/todo/service/TodoService.java",
                "service",
                false,
                StaticRouteBuilderTest.SERVICE);
        file(
                id,
                "backend/src/main/java/com/example/todo/mapper/TodoMapper.java",
                "mapper",
                false,
                StaticRouteBuilderTest.MAPPER);
        file(
                id,
                "backend/src/main/resources/mapper/TodoMapper.xml",
                "mapper",
                false,
                StaticRouteBuilderTest.XML);
        return id;
    }

    private void runNow(long analysisId) {
        mapper.insertRun(analysisId, FullRunService.initialPhases(), LocalDateTime.now(clock));
        job.run(analysisId, 1);
    }

    private List<LlmRequest> requests(LlmStage stage) {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeastOnce()).complete(captor.capture());
        return captor.getAllValues().stream().filter(r -> r.stage() == stage).toList();
    }

    private PhaseProgress phase(long analysisId, FullRunPhase phase) {
        return FullRunJson.phases(mapper.findRun(analysisId).orElseThrow().phases()).stream()
                .filter(p -> p.phase().equals(phase.name()))
                .findFirst()
                .orElseThrow();
    }

    private RouteRow route(long analysisId, String method, String path) {
        return mapper.findRoutes(analysisId).stream()
                .filter(r -> r.method().equals(method) && r.path().equals(path))
                .findFirst()
                .orElseThrow();
    }

    private org.springframework.test.web.servlet.ResultActions perform(
            MockHttpServletRequestBuilder req, Long userId) throws Exception {
        if (userId != null) {
            req.header(
                    "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
        }
        return mockMvc.perform(req);
    }

    @Test
    void AC23_두_단계_이상_경로만_상위_모델_단계로_문장을_받아_저장한다() {
        long me = user("ac23");
        long id = todoApp(me, false);

        runNow(id);

        assertThat(requests(LlmStage.ROUTE)).hasSize(1);
        assertThat(requests(LlmStage.ROUTE).get(0).prompt())
                .contains("<<<ROUTE no=1 endpoint=POST /api/todos>>>")
                .contains("symbol=create lines=16-19")
                .doesNotContain("endpoint=GET");
        List<RouteStep> post = FullRunJson.routeSteps(route(id, "POST", "/api/todos").steps());
        assertThat(post).hasSize(5);
        assertThat(post).allMatch(s -> s.sentence() != null && s.grounded());
        assertThat(post.get(1).sentence()).contains("`create`");
        assertThat(route(id, "POST", "/api/todos").grounded()).isTrue();
        assertThat(route(id, "POST", "/api/todos").cacheKey()).hasSize(64);
        List<RouteStep> one = FullRunJson.routeSteps(route(id, "GET", "/api/todos/{id}").steps());
        assertThat(one).singleElement().satisfies(s -> assertThat(s.sentence()).isNull());
        PhaseProgress p = phase(id, FullRunPhase.ROUTE);
        assertThat(p.status()).isEqualTo("DONE");
        assertThat(p.total()).isEqualTo(2);
        assertThat(p.done()).isEqualTo(2);
    }

    @Test
    void AC23_같은_코드의_경로는_캐시를_써서_다시_부르지_않는다() {
        long me = user("ac23c");
        long first = todoApp(me, false);
        runNow(first);
        Mockito.clearInvocations(llmClient);

        long second = todoApp(me, false);
        runNow(second);

        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, Mockito.atLeast(0)).complete(captor.capture());
        assertThat(captor.getAllValues()).noneMatch(r -> r.stage() == LlmStage.ROUTE);
        assertThat(FullRunJson.routeSteps(route(second, "POST", "/api/todos").steps()))
                .allMatch(s -> s.sentence() != null);
    }

    @Test
    void AC23_없는_이름을_쓰면_그_경로만_한_번_다시_받고_그래도_틀리면_그_단계만_추정이다() {
        long me = user("ac23g");
        long id = todoApp(me, false);
        String ghost =
                """
                {"routes": [{"no": 1, "steps": [
                  {"order": 1, "sentence": "`addTodo`가 보냅니다.", "symbols": ["addTodo"]},
                  {"order": 2, "sentence": "`GhostValidator`가 검사합니다.", "symbols": []},
                  {"order": 3, "sentence": "서비스가 저장을 부탁합니다.", "symbols": []},
                  {"order": 4, "sentence": "매퍼 메서드입니다.", "symbols": ["insert"]},
                  {"order": 5, "sentence": "INSERT 문을 실행합니다.", "symbols": []}
                ]}]}
                """;
        doAnswer(inv -> new LlmResponse(ghost, "mock-model", 10, 5))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.ROUTE));

        runNow(id);

        assertThat(requests(LlmStage.ROUTE)).hasSize(2);
        List<RouteStep> post = FullRunJson.routeSteps(route(id, "POST", "/api/todos").steps());
        assertThat(post)
                .extracting(RouteStep::grounded)
                .containsExactly(true, false, true, true, true);
        assertThat(route(id, "POST", "/api/todos").grounded()).isFalse();
    }

    @Test
    void AC23_다시_받아도_문장이_빠진_단계가_있으면_실패로_세고_캐시하지_않는다_Codex_리뷰() {
        long me = user("ac23p");
        long first = todoApp(me, false);
        String partial =
                """
                {"routes": [{"no": 1, "steps": [
                  {"order": 1, "sentence": "`addTodo`가 보냅니다.", "symbols": ["addTodo"]},
                  {"order": 2, "sentence": "`create`가 받습니다.", "symbols": ["create"]}
                ]}]}
                """;
        doAnswer(inv -> new LlmResponse(partial, "mock-model", 10, 5))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.ROUTE));

        runNow(first);

        assertThat(requests(LlmStage.ROUTE)).hasSize(2);
        assertThat(route(first, "POST", "/api/todos").cacheKey()).isNull();
        assertThat(FullRunJson.routeSteps(route(first, "POST", "/api/todos").steps()))
                .extracting(RouteStep::sentence)
                .containsExactly("`addTodo`가 보냅니다.", "`create`가 받습니다.", null, null, null);
        PhaseProgress p = phase(first, FullRunPhase.ROUTE);
        assertThat(p.status()).isEqualTo("PARTIAL");
        assertThat(p.failed()).isEqualTo(1);

        // 같은 코드를 다시 분석하면 불완전한 결과를 재사용하지 않고 다시 부른다
        Mockito.reset(llmClient);
        Mockito.clearInvocations(llmClient);
        long second = todoApp(me, false);
        runNow(second);

        assertThat(requests(LlmStage.ROUTE)).isNotEmpty();
        assertThat(FullRunJson.routeSteps(route(second, "POST", "/api/todos").steps()))
                .allMatch(s -> s.sentence() != null);
    }

    @Test
    void AC25_엔드포인트가_없으면_ROUTE를_건너뛰고_경로는_빈_목록이다() throws Exception {
        long me = user("ac25");
        long id = analysis(me, false);
        file(
                id,
                "frontend/src/views/HomeView.vue",
                "vue",
                true,
                "<template><p>hi</p></template>\n");

        runNow(id);

        PhaseProgress p = phase(id, FullRunPhase.ROUTE);
        assertThat(p.status()).isEqualTo("SKIPPED");
        assertThat(p.total()).isZero();
        assertThat(mapper.findRun(id).orElseThrow().status()).isEqualTo("DONE");
        assertThat(requests(LlmStage.ROUTE)).isEmpty();
        perform(get("/api/analyses/{id}/routes", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SKIPPED"))
                .andExpect(jsonPath("$.routes", hasSize(0)));
    }

    @Test
    void AC24_주인은_모든_경로를_받고_비주인은_단계_파일이_모두_선별인_경로만_받는다() throws Exception {
        long me = user("ac24");
        long other = user("ac24o");
        long id = todoApp(me, true);
        runNow(id);

        perform(get("/api/analyses/{id}/routes", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.routes", hasSize(2)))
                .andExpect(
                        jsonPath("$.routes[?(@.method=='POST')].steps[4].path")
                                .value("backend/src/main/resources/mapper/TodoMapper.xml"))
                .andExpect(jsonPath("$.routes[?(@.method=='POST')].steps[1].startLine").value(16))
                .andExpect(
                        jsonPath("$.routes[?(@.method=='POST')].steps[1].sentence")
                                .value(org.hamcrest.Matchers.contains(startsWith("(mock)"))));
        // 서비스·매퍼가 선별 밖이라 POST 경로는 남에게 보이지 않고, 컨트롤러만 있는 GET 경로는 보인다
        perform(get("/api/analyses/{id}/routes", id), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routes", hasSize(1)))
                .andExpect(jsonPath("$.routes[0].method").value("GET"));
        perform(get("/api/analyses/{id}/routes", id), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routes", hasSize(1)));
    }

    @Test
    void AC24_끈_분석은_OFF이고_남의_비공개_분석은_404다() throws Exception {
        long me = user("ac24off");
        long other = user("ac24off2");
        long id = analysis(me, false);
        jdbc.update("UPDATE analyses SET full_analysis = 0 WHERE id = ?", id);

        perform(get("/api/analyses/{id}/routes", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OFF"))
                .andExpect(jsonPath("$.routes", hasSize(0)));
        perform(get("/api/analyses/{id}/routes", id), other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    /** 강사 리뷰 9번: 분석을 지우면 남은 단계의 LLM을 부르지 않는다. */
    @Test
    void 리뷰9_DIGEST_중에_분석을_지우면_MODULE과_ROUTE_호출이_없다(
            @Autowired com.vibenote.analysis.AnalysisService analysisService) {
        long me = user("rv9");
        long id = todoApp(me, false);
        java.util.concurrent.atomic.AtomicBoolean deleted =
                new java.util.concurrent.atomic.AtomicBoolean();
        doAnswer(
                        inv -> {
                            if (deleted.compareAndSet(false, true)) {
                                analysisService.delete(me, id);
                            }
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.DIGEST));

        runNow(id);

        assertThat(deleted).isTrue();
        assertThat(requests(LlmStage.MODULE)).isEmpty();
        assertThat(requests(LlmStage.ROUTE)).isEmpty();
        assertThat(mapper.findRoutes(id)).isEmpty();
    }
}
