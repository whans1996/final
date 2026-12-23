package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.AnalysisCompletedEvent;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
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
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * AX-1 C1 (AC2~AC8, AC10~AC15, AC17·AC18·AC21) 통합 테스트. mock LLM을 스파이로 감싸 호출 수·프롬프트를 본다. 테스트 데이터는
 * 코드로 만든다 (eval 데이터 금지). file_digests는 전역 캐시라 테스트마다 원문에 nonce를 넣어 겹치지 않게 한다.
 */
class FullRunIntegrationTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;
    @Autowired FullRunMapper mapper;
    @Autowired FullAnalysisJob job;
    @Autowired AnalysisService analysisService;
    @Autowired FullRunService fullRunService;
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
        jdbc.update("DELETE FROM users WHERE email LIKE '%@ax1.test'");
    }

    // ── 데이터 ──

    private long user(String name) {
        return userService.signup(
                new SignupRequest(name + "@ax1.test", "vibe1234", name, "JUNIOR"));
    }

    private String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    private long analysis(long userId, boolean full, boolean isPublic) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                    + " level, status, is_public, full_analysis, created_at) VALUES (?, ?, 'ZIP',"
                    + " 'todo-app', 'todo-app', 'JUNIOR', 'DONE', ?, ?, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                isPublic,
                full,
                LocalDateTime.now(KST).withNano(0));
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
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    private String java(String name) {
        return "// " + nonce + "\npublic class " + name + " {\n    void run() {}\n}\n";
    }

    /** controller 2·service 2·vue 1·doc 1 파일 분석. 선별은 TodoController만. */
    private long sample(long userId, boolean isPublic) {
        long id = analysis(userId, true, isPublic);
        file(id, "be/web/TodoController.java", "controller", true, java("TodoController"));
        file(id, "be/web/UserController.java", "controller", false, java("UserController"));
        file(id, "be/service/TodoService.java", "service", false, java("TodoService"));
        file(id, "be/service/UserService.java", "service", false, java("UserService"));
        file(
                id,
                "fe/views/TodoView.vue",
                "vue",
                false,
                "<template><!-- " + nonce + " --></template>");
        file(id, "README.md", "doc", false, "# readme " + nonce);
        return id;
    }

    private void runNow(long analysisId) {
        mapper.insertRun(analysisId, FullRunService.initialPhases(), LocalDateTime.now(clock));
        job.run(analysisId, 1);
    }

    private FullRunRow run(long analysisId) {
        return mapper.findRun(analysisId).orElseThrow();
    }

    private List<LlmRequest> requests(LlmStage stage) {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeastOnce()).complete(captor.capture());
        return captor.getAllValues().stream().filter(r -> r.stage() == stage).toList();
    }

    private ResultActions perform(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req,
            Long userId)
            throws Exception {
        if (userId != null) {
            req.header("Authorization", bearer(userId));
        }
        return mockMvc.perform(req);
    }

    // ── AC2·AC3 시작 ──

    private FullRunLauncher syncLauncher() {
        return new FullRunLauncher(
                mapper,
                job,
                analysisService,
                new FullRunProperties(
                        true,
                        true,
                        true,
                        true,
                        true,
                        true,
                        10,
                        6000,
                        20,
                        5,
                        8,
                        4,
                        1_000_000,
                        5,
                        true,
                        FullRunProperties.Explain.DEFAULT),
                new SyncTaskExecutor(),
                clock);
    }

    @Test
    void AC3_full_analysis가_켜진_분석이_DONE이면_전체_실행을_시작해_끝낸다() {
        long me = user("ac3");
        long id = sample(me, false);

        syncLauncher()
                .onCompleted(new AnalysisCompletedEvent(id, me, java.time.LocalDate.now(KST)));

        assertThat(run(id).status()).isEqualTo("DONE");
        assertThat(run(id).attempts()).isEqualTo(1);
    }

    @Test
    void AC2_끈_분석은_시작하지_않고_GET_full_run은_OFF다() throws Exception {
        long me = user("ac2");
        long id = analysis(me, false, false);

        syncLauncher()
                .onCompleted(new AnalysisCompletedEvent(id, me, java.time.LocalDate.now(KST)));

        assertThat(mapper.findRun(id)).isEmpty();
        perform(get("/api/analyses/{id}/full-run", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OFF"))
                .andExpect(jsonPath("$.phases").isEmpty());
    }

    // ── AC4 진행 조회 ──

    @Test
    void AC4_진행을_단계별로_주고_토큰_수는_주인에게만_준다() throws Exception {
        long me = user("ac4me");
        long other = user("ac4other");
        long id = sample(me, true);
        runNow(id);

        perform(get("/api/analyses/{id}/full-run", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                // UX-8a spec 3.8: FLOWS·EXPLAIN이 더해져 7단계
                // (DIGEST·MODULE·ROUTE·FLOWS·EXPAND·EMBED·EXPLAIN)
                .andExpect(jsonPath("$.phases.length()").value(7))
                .andExpect(jsonPath("$.phases[0].phase").value("DIGEST"))
                .andExpect(jsonPath("$.phases[3].phase").value("FLOWS"))
                .andExpect(jsonPath("$.phases[6].phase").value("EXPLAIN"))
                .andExpect(jsonPath("$.phases[0].done").value(5))
                .andExpect(jsonPath("$.phases[0].total").value(5))
                .andExpect(jsonPath("$.phases[2].status").value("SKIPPED"))
                .andExpect(jsonPath("$.tokensUsed").isNumber());
        perform(get("/api/analyses/{id}/full-run", id), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokensUsed").doesNotExist());
    }

    @Test
    void AC4_비공개_남의_분석은_404다() throws Exception {
        long me = user("ac4p");
        long other = user("ac4q");
        long id = sample(me, false);

        perform(get("/api/analyses/{id}/full-run", id), other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    // ── AC5 묶음 실패·다시 채우기 ──

    @Test
    void AC5_묶음_하나가_실패하면_그_파일만_빼고_PARTIAL이고_POST는_빠진_것만_채운다() throws Exception {
        long me = user("ac5");
        long id = analysis(me, true, false);
        for (int i = 0; i < 10; i++) {
            file(id, "a/F" + i + ".java", "service", false, java("F" + i));
        }
        file(id, "zz/Z0.java", "service", false, java("Z0"));
        file(id, "zz/Z1.java", "service", false, java("Z1"));
        doThrow(new IllegalStateException("형식 오류"))
                .when(llmClient)
                .complete(
                        argThat(
                                r ->
                                        r != null
                                                && r.stage() == LlmStage.DIGEST
                                                && r.prompt().contains("path=zz/")));

        runNow(id);

        assertThat(run(id).status()).isEqualTo("PARTIAL");
        PhaseProgress digest = FullRunJson.phases(run(id).phases()).get(0);
        assertThat(digest.done()).isEqualTo(10);
        assertThat(digest.failed()).isEqualTo(2);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_files WHERE analysis_id = ? AND"
                                        + " digest_hash IS NULL",
                                Integer.class,
                                id))
                .isEqualTo(2);

        org.mockito.Mockito.reset(llmClient);
        perform(post("/api/analyses/{id}/full-run", id), me)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));
        waitFinished(id);

        assertThat(run(id).status()).isEqualTo("DONE");
        assertThat(run(id).attempts()).isEqualTo(2);
        List<LlmRequest> digests = requests(LlmStage.DIGEST);
        assertThat(digests).hasSize(1);
        assertThat(digests.get(0).prompt())
                .contains("path=zz/Z0.java")
                .doesNotContain("path=a/F0.java");
    }

    @Test
    void AC5_진행_중이면_409_ANALYSIS_034_DONE이_아니면_409_ANALYSIS_033_남이면_404() throws Exception {
        long me = user("ac5b");
        long other = user("ac5c");
        long id = sample(me, true);
        mapper.insertRun(id, FullRunService.initialPhases(), LocalDateTime.now(clock));

        perform(post("/api/analyses/{id}/full-run", id), me)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_034"));
        perform(post("/api/analyses/{id}/full-run", id), other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        jdbc.update("UPDATE analyses SET status = 'EXPLAINING' WHERE id = ?", id);
        perform(post("/api/analyses/{id}/full-run", id), me)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_033"));
    }

    @Test
    void 자체점검_끝난_실행은_409_ANALYSIS_039_횟수를_다_쓰면_429_ANALYSIS_040이다() throws Exception {
        long me = user("ac5d");
        long id = sample(me, false);
        runNow(id);
        assertThat(run(id).status()).isEqualTo("DONE");

        perform(post("/api/analyses/{id}/full-run", id), me)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_039"));
        jdbc.update(
                "UPDATE analysis_full_runs SET status = 'PARTIAL', attempts = 10 WHERE analysis_id"
                        + " = ?",
                id);
        perform(post("/api/analyses/{id}/full-run", id), me)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_040"));
        assertThat(run(id).attempts()).isEqualTo(10);
    }

    @Test
    void 자체점검_차례를_기다리는_PENDING은_오래돼도_감시가_실패시키지_않는다() {
        long me = user("ac6p");
        long id = sample(me, true);
        mapper.insertRun(
                id, FullRunService.initialPhases(), LocalDateTime.now(clock).minusMinutes(90));

        fullRunService.failInterrupted(LocalDateTime.now(clock).minusMinutes(60));
        assertThat(run(id).status()).isEqualTo("PENDING");

        // 서버가 다시 뜨면 기다리던 것도 끊긴 것이다
        fullRunService.failInterrupted();
        assertThat(run(id).status()).isEqualTo("FAILED");
    }

    @Test
    void 자체점검_예산이_다해_못_만든_층은_앞_실행의_요약을_지우지_않는다() {
        long me = user("ac13k");
        long id = sample(me, false);
        runNow(id);
        int before = mapper.findModules(id).size();
        assertThat(before).isPositive();
        jdbc.update("UPDATE analysis_full_runs SET status = 'PARTIAL' WHERE analysis_id = ?", id);
        mapper.restartRun(id, FullRunService.initialPhases(), LocalDateTime.now(clock));
        given(llmBudget.available()).willReturn(false);

        job.run(id, 2);

        assertThat(mapper.findModules(id)).hasSize(before);
    }

    private void waitFinished(long id) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            if (!FullRunStatus.valueOf(run(id).status()).inProgress()) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("전체 실행이 끝나지 않음: " + run(id));
    }

    // ── AC6 멈춘 실행 ──

    @Test
    void AC6_오래_갱신되지_않은_실행은_FAILED_STUCK이고_만든_요약은_남는다() {
        long me = user("ac6");
        long id = sample(me, false);
        runNow(id);
        jdbc.update(
                "UPDATE analysis_full_runs SET status = 'RUNNING', updated_at = ? WHERE analysis_id"
                        + " = ?",
                LocalDateTime.now(clock).minusMinutes(61),
                id);

        fullRunService.failInterrupted(LocalDateTime.now(clock).minusMinutes(60));

        assertThat(run(id).status()).isEqualTo("FAILED");
        assertThat(run(id).errorCode()).isEqualTo("STUCK");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_files WHERE analysis_id = ? AND"
                                        + " digest_hash IS NOT NULL",
                                Integer.class,
                                id))
                .isEqualTo(5);
    }

    // ── AC7 비밀 ──

    @Test
    void AC7_설정_파일_값과_비밀은_프롬프트에_없다() {
        long me = user("ac7");
        long id = analysis(me, true, false);
        file(
                id,
                "src/main/resources/application.yml",
                "config",
                false,
                "# " + nonce + "\nspring:\n  datasource:\n    password: abc123\n");
        file(
                id,
                "src/main/resources/app.properties",
                "config",
                false,
                "# " + nonce + "\njwt.secret=supersecretvalue\n");

        runNow(id);

        String prompts =
                String.join(
                        "\n", requests(LlmStage.DIGEST).stream().map(LlmRequest::prompt).toList());
        assertThat(prompts)
                .contains("password: «값 제거»", "jwt.secret= «값 제거»")
                .doesNotContain("abc123", "supersecretvalue");
    }

    // ── AC8~AC12 파일 요약 ──

    @Test
    void AC8_doc을_뺀_모든_코드_파일에_요약이_생기고_간단_해설로_본다() throws Exception {
        long me = user("ac8");
        long id = sample(me, false);

        runNow(id);

        List<Map<String, Object>> rows =
                jdbc.queryForList(
                        "SELECT path, digest_hash FROM analysis_files WHERE analysis_id = ? ORDER"
                                + " BY path",
                        id);
        assertThat(rows)
                .filteredOn(r -> !"README.md".equals(r.get("path")))
                .allSatisfy(r -> assertThat(r.get("digest_hash")).isNotNull());
        assertThat(rows)
                .filteredOn(r -> "README.md".equals(r.get("path")))
                .allSatisfy(r -> assertThat(r.get("digest_hash")).isNull());
        long fileId =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_files WHERE analysis_id = ? AND path ="
                                + " 'be/service/TodoService.java'",
                        Long.class,
                        id);
        perform(get("/api/analyses/{id}/files/{fileId}/digest", id, fileId), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("CODE"))
                .andExpect(jsonPath("$.role").isString())
                .andExpect(
                        jsonPath("$.summary")
                                .value(org.hamcrest.Matchers.containsString("`TodoService`")))
                .andExpect(jsonPath("$.tags[0]").value("비즈니스 로직"))
                .andExpect(jsonPath("$.symbols[0]").value("TodoService"))
                .andExpect(jsonPath("$.evidence[0].startLine").value(2))
                .andExpect(jsonPath("$.grounded").value(true));
    }

    @Test
    void AC9_긴_파일은_앞부분과_메서드_목록만_보낸다() {
        long me = user("ac9");
        long id = analysis(me, true, false);
        StringBuilder big = new StringBuilder("// " + nonce + "\npublic class Big {\n");
        for (int i = 0; i < 400; i++) {
            big.append("    void method")
                    .append(i)
                    .append("() { int x = ")
                    .append(i)
                    .append("; }\n");
        }
        big.append("}\n");
        file(id, "be/Big.java", "service", false, big.toString());

        runNow(id);

        String prompt = requests(LlmStage.DIGEST).get(0).prompt();
        assertThat(prompt)
                .contains("자 생략)", "메서드 목록 (잘린 뒤", "method150: ")
                .doesNotContain("int x = 150;", "- method0: ");
    }

    @Test
    void AC10_AC11_AC12_없는_이름은_한_번_다시_쓰고_그래도_없으면_추정이고_근거_태그도_거른다() throws Exception {
        long me = user("ac10");
        long id = analysis(me, true, false);
        long fileId =
                file(id, "be/service/TodoService.java", "service", false, java("TodoService"));
        String ghost =
                """
                {"files":[{"no":1,"role":"할 일 저장","summary":"`GhostRepository`에 저장합니다.",
                "tags":["API","할 일"],"symbols":["GhostRepository","TodoService"],
                "evidence":[{"startLine":2,"endLine":2,"symbol":"TodoService"},{"startLine":1,"endLine":99,"symbol":null}],
                "layerGuess":"service","verifies":null,"targets":[],"schemaChange":null}]}
                """;
        doAnswer(inv -> new LlmResponse(ghost, "mock-model", 10, 5))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.DIGEST));

        runNow(id);

        assertThat(requests(LlmStage.DIGEST)).hasSize(2);
        perform(get("/api/analyses/{id}/files/{fileId}/digest", id, fileId), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grounded").value(false))
                .andExpect(
                        jsonPath("$.symbols").value(org.hamcrest.Matchers.contains("TodoService")))
                .andExpect(jsonPath("$.evidence.length()").value(1))
                .andExpect(jsonPath("$.tags").value(org.hamcrest.Matchers.contains("API")));
    }

    @Test
    void AC17_파일_요약_재시도에서_예산이_다되면_첫_초안은_남기고_PARTIAL_LLM_BUDGET이다_Codex_리뷰() throws Exception {
        long me = user("ac17d");
        long id = analysis(me, true, false);
        long fileId =
                file(id, "be/service/TodoService.java", "service", false, java("TodoService"));
        String ghost =
                """
                {"files":[{"no":1,"role":"할 일 저장","summary":"`GhostRepository`에 저장합니다.",
                "tags":["API"],"symbols":["TodoService"],"evidence":[],
                "layerGuess":"service","verifies":null,"targets":[],"schemaChange":null}]}
                """;
        java.util.concurrent.atomic.AtomicBoolean out =
                new java.util.concurrent.atomic.AtomicBoolean();
        given(llmBudget.available()).willAnswer(inv -> !out.get());
        doAnswer(
                        inv -> {
                            LlmRequest req = inv.getArgument(0);
                            if (req.stage() != LlmStage.DIGEST) {
                                return inv.callRealMethod();
                            }
                            if (out.get()) {
                                throw new BusinessException(ErrorCode.LLM_503);
                            }
                            // 첫 응답으로 하루 예산이 다 됐다. 이름 실존 검사 재시도는 막힌다
                            out.set(true);
                            return new LlmResponse(ghost, "mock-model", 10, 5);
                        })
                .when(llmClient)
                .complete(any());

        runNow(id);

        assertThat(run(id).status()).isEqualTo("PARTIAL");
        assertThat(run(id).errorCode()).isEqualTo("LLM_BUDGET");
        assertThat(requests(LlmStage.DIGEST)).hasSize(2);
        assertThat(requests(LlmStage.MODULE)).isEmpty();
        perform(get("/api/analyses/{id}/files/{fileId}/digest", id, fileId), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grounded").value(false));
    }

    // ── AC13~AC15 모듈·캐시 ──

    @Test
    void AC13_모듈과_층_요약이_생기고_지도는_층_모듈_파일로_준다() throws Exception {
        long me = user("ac13");
        long id = sample(me, false);

        runNow(id);

        assertThat(mapper.findModules(id))
                .extracting(ModuleRow::moduleKey)
                .contains("be/web", "be/service", "#layer:API", "#layer:SERVICE", "#layer:SCREEN");
        perform(get("/api/analyses/{id}/map", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullRunStatus").value("DONE"))
                .andExpect(
                        jsonPath("$.layers[*].group")
                                .value(org.hamcrest.Matchers.contains("SCREEN", "API", "SERVICE")))
                .andExpect(jsonPath("$.layers[1].summary").isString())
                .andExpect(jsonPath("$.layers[1].modules[0].key").value("be/web"))
                .andExpect(jsonPath("$.layers[1].modules[0].name").value("web"))
                .andExpect(jsonPath("$.layers[1].modules[0].files.length()").value(2))
                .andExpect(
                        jsonPath("$.layers[1].modules[0].files[1].summarySource").value("DIGEST"))
                .andExpect(jsonPath("$.layers[1].fileCount").value(2));
    }

    @Test
    void AC14_모듈_요약에_없는_클래스가_나오면_한_번_다시_쓰고_추정이다() {
        long me = user("ac14");
        long id = sample(me, false);
        String ghost =
                """
                {"modules":[{"no":1,"name":"유령","summary":"`GhostController`가 받습니다.","symbols":[]}],
                "layer":{"summary":"층 요약입니다.","symbols":[]}}
                """;
        doAnswer(inv -> new LlmResponse(ghost, "mock-model", 10, 5))
                .when(llmClient)
                .complete(
                        argThat(
                                r ->
                                        r != null
                                                && r.stage() == LlmStage.MODULE
                                                && r.prompt().contains("key=be/web")));

        runNow(id);

        ModuleRow web =
                mapper.findModules(id).stream()
                        .filter(m -> m.moduleKey().equals("be/web"))
                        .findFirst()
                        .orElseThrow();
        assertThat(web.grounded()).isFalse();
        assertThat(
                        requests(LlmStage.MODULE).stream()
                                .filter(r -> r.prompt().contains("key=be/web"))
                                .count())
                .isEqualTo(2);
    }

    @Test
    void AC15_같은_내용_파일과_모듈은_다른_분석에서도_LLM을_부르지_않는다() {
        long me = user("ac15");
        long first = sample(me, false);
        runNow(first);
        org.mockito.Mockito.reset(llmClient);

        long second = sample(me, false);
        runNow(second);

        // 요약(DIGEST·MODULE)만 캐시한다. EXPAND(AC28)·그 퀴즈는 분석마다 다시 부른다
        assertThat(requests(LlmStage.DIGEST)).isEmpty();
        assertThat(requests(LlmStage.MODULE)).isEmpty();
        assertThat(run(second).status()).isEqualTo("DONE");
        assertThat(mapper.findModules(second))
                .extracting(ModuleRow::name)
                .contains("web", "service");
    }

    @Test
    void AC15_하위_파일_요약이_빠진_채_쓴_모듈_층_요약은_다음_분석이_재사용하지_않는다_Codex_리뷰() {
        long me = user("ac15miss");
        long first = sample(me, false);
        doAnswer(
                        inv -> {
                            LlmRequest req = inv.getArgument(0);
                            if (req.stage() == LlmStage.DIGEST) {
                                throw new IllegalStateException("digest down");
                            }
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(any());
        runNow(first);
        assertThat(mapper.findBriefs(first)).isEmpty();
        assertThat(mapper.findModules(first)).isNotEmpty().allMatch(m -> m.cacheKey() == null);
        org.mockito.Mockito.reset(llmClient);

        long second = sample(me, false);
        runNow(second);

        // 파일 요약이 다시 생겼으니 모듈·층 요약도 새로 쓰고, 이번에는 캐시 키를 단다
        assertThat(requests(LlmStage.MODULE)).isNotEmpty();
        assertThat(mapper.findModules(second))
                .filteredOn(m -> m.summary() != null)
                .isNotEmpty()
                .allMatch(m -> m.cacheKey() != null);
    }

    // ── AC17 예산 ──

    @Test
    void AC17_하루_토큰_예산이_다되면_멈추고_PARTIAL_LLM_BUDGET이다() {
        long me = user("ac17");
        long id = sample(me, false);
        doThrow(new BusinessException(ErrorCode.LLM_503)).when(llmClient).complete(any());
        given(llmBudget.available()).willReturn(false);

        runNow(id);

        assertThat(run(id).status()).isEqualTo("PARTIAL");
        assertThat(run(id).errorCode()).isEqualTo("LLM_BUDGET");
    }

    @Test
    void AC17_모듈_요약에서_예산이_다되어도_PARTIAL_LLM_BUDGET이고_파일_요약은_남는다_Codex_리뷰() {
        long me = user("ac17m");
        long id = sample(me, false);
        java.util.concurrent.atomic.AtomicBoolean out =
                new java.util.concurrent.atomic.AtomicBoolean();
        given(llmBudget.available()).willAnswer(inv -> !out.get());
        doAnswer(
                        inv -> {
                            LlmRequest req = inv.getArgument(0);
                            if (req.stage() == LlmStage.MODULE) {
                                // 파일 요약까지는 예산 안, 모듈 요약에서 다 됐다
                                out.set(true);
                                throw new BusinessException(ErrorCode.LLM_503);
                            }
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(any());

        runNow(id);

        assertThat(run(id).status()).isEqualTo("PARTIAL");
        assertThat(run(id).errorCode()).isEqualTo("LLM_BUDGET");
        assertThat(mapper.findBriefs(id)).isNotEmpty();
        assertThat(requests(LlmStage.ROUTE)).isEmpty();
    }

    @Test
    void AC13_층_요약은_캐시된_모듈까지_층의_모든_모듈을_보고_쓴다_Codex_리뷰() {
        long me = user("ac13l");
        long first = analysis(me, true, false);
        file(first, "be/web/TodoController.java", "controller", true, java("TodoController"));
        file(first, "be/web/UserController.java", "controller", false, java("UserController"));
        file(first, "be/api/ApiController.java", "controller", false, java("ApiController"));
        file(first, "be/api/HookController.java", "controller", false, java("HookController"));
        runNow(first);
        org.mockito.Mockito.reset(llmClient);

        long second = analysis(me, true, false);
        file(second, "be/web/TodoController.java", "controller", true, java("TodoController"));
        file(second, "be/web/UserController.java", "controller", false, java("UserController"));
        file(second, "be/api/HookController.java", "controller", false, java("HookController"));
        file(
                second,
                "be/api/ApiController.java",
                "controller",
                false,
                java("ApiController") + "// changed\n");
        runNow(second);

        // 바뀐 모듈(be/api)만 모듈 요약을 다시 받고, 층 요약은 캐시된 be/web까지 함께 보낸다
        List<LlmRequest> module = requests(LlmStage.MODULE);
        assertThat(module)
                .anySatisfy(
                        r ->
                                assertThat(r.prompt())
                                        .contains("key=be/api")
                                        .doesNotContain("key=be/web"));
        assertThat(module)
                .anySatisfy(
                        r ->
                                assertThat(r.prompt())
                                        .contains("key=be/web", "key=be/api", "(모듈 요약)"));
    }

    @Test
    void AC13_층_요약_호출이_실패하면_모듈_요약은_남기고_MODULE과_실행은_PARTIAL이다_Codex_리뷰() {
        long me = user("ac13f");
        long first = analysis(me, true, false);
        file(first, "be/web/TodoController.java", "controller", true, java("TodoController"));
        file(first, "be/web/UserController.java", "controller", false, java("UserController"));
        file(first, "be/api/ApiController.java", "controller", false, java("ApiController"));
        file(first, "be/api/HookController.java", "controller", false, java("HookController"));
        runNow(first);
        org.mockito.Mockito.reset(llmClient);

        long second = analysis(me, true, false);
        file(second, "be/web/TodoController.java", "controller", true, java("TodoController"));
        file(second, "be/web/UserController.java", "controller", false, java("UserController"));
        file(second, "be/api/HookController.java", "controller", false, java("HookController"));
        file(
                second,
                "be/api/ApiController.java",
                "controller",
                false,
                java("ApiController") + "// changed\n");
        // 캐시된 모듈(be/web)이 있어 층 요약은 따로 부른다. 그 호출(모듈 요약 줄을 보낸 것)만 실패한다
        doAnswer(
                        inv -> {
                            LlmRequest req = inv.getArgument(0);
                            if (req.stage() == LlmStage.MODULE
                                    && req.prompt().contains("(모듈 요약)")) {
                                throw new IllegalStateException("layer down");
                            }
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(any());
        runNow(second);

        assertThat(mapper.findModules(second))
                .filteredOn(m -> !m.moduleKey().startsWith(ModuleRow.LAYER_PREFIX))
                .isNotEmpty()
                .allMatch(m -> m.summary() != null);
        assertThat(mapper.findModules(second))
                .filteredOn(m -> m.moduleKey().startsWith(ModuleRow.LAYER_PREFIX))
                .allMatch(m -> m.summary() == null);
        PhaseProgress p =
                FullRunJson.phases(run(second).phases()).stream()
                        .filter(x -> x.phase().equals("MODULE"))
                        .findFirst()
                        .orElseThrow();
        assertThat(p.status()).isEqualTo("PARTIAL");
        assertThat(p.failed()).isEqualTo(1);
        assertThat(run(second).status()).isEqualTo("PARTIAL");
    }

    @Test
    void AC5_실행이_멈추면_아직_호출하지_않은_요약_묶음은_부르지_않는다_PR_리뷰() {
        long me = user("ac5stop");
        long id = analysis(me, true, false);
        // 묶음 10개씩 5묶음, 동시 호출 4 → 다섯째 묶음은 앞 묶음이 끝난 뒤에야 시작한다
        for (int i = 0; i < 50; i++) {
            file(id, "be/service/S" + i + ".java", "service", false, java("S" + i));
        }
        Object lock = new Object();
        java.util.concurrent.atomic.AtomicBoolean cancelled =
                new java.util.concurrent.atomic.AtomicBoolean();
        doAnswer(
                        inv -> {
                            LlmRequest req = inv.getArgument(0);
                            if (req.stage() == LlmStage.DIGEST) {
                                // 첫 호출이 분석 삭제처럼 실행을 멈춘다. 다른 묶음은 이 취소가 끝난 뒤에 진행한다
                                synchronized (lock) {
                                    if (cancelled.compareAndSet(false, true)) {
                                        mapper.cancelRun(
                                                id, "ANALYSIS_404", LocalDateTime.now(clock));
                                    }
                                }
                            }
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(any());

        runNow(id);

        assertThat(requests(LlmStage.DIGEST)).hasSizeLessThanOrEqualTo(4);
        assertThat(run(id).status()).isEqualTo("FAILED");
    }

    @Test
    void AC5_응답을_기다리는_사이_실행이_취소되면_늦게_온_결과를_저장하지_않는다_Codex_리뷰() {
        long me = user("ac5late");
        long id = sample(me, false);
        doAnswer(
                        inv -> {
                            LlmRequest req = inv.getArgument(0);
                            Object out = inv.callRealMethod();
                            if (req.stage() == LlmStage.MODULE) {
                                // 모듈 응답이 오는 사이 분석이 지워졌다
                                mapper.cancelRun(id, "ANALYSIS_404", LocalDateTime.now(clock));
                            }
                            return out;
                        })
                .when(llmClient)
                .complete(any());

        runNow(id);

        assertThat(mapper.findModules(id)).isEmpty();
        assertThat(run(id).status()).isEqualTo("FAILED");
    }

    // ── AC21 남의 지도 ──

    @Test
    void AC21_주인이_아니면_선별_파일과_그_모듈_층만_보이고_선별_밖_해설은_404다() throws Exception {
        long me = user("ac21me");
        long other = user("ac21o");
        long id = sample(me, true);
        runNow(id);
        long hidden =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_files WHERE analysis_id = ? AND path ="
                                + " 'be/service/TodoService.java'",
                        Long.class,
                        id);

        perform(get("/api/analyses/{id}/map", id), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.layers.length()").value(1))
                .andExpect(jsonPath("$.layers[0].group").value("API"))
                .andExpect(jsonPath("$.layers[0].modules[0].files.length()").value(1))
                .andExpect(
                        jsonPath("$.layers[0].modules[0].files[0].name")
                                .value("TodoController.java"));
        perform(get("/api/analyses/{id}/files/{fileId}/digest", id, hidden), other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
        perform(get("/api/analyses/{id}/files/{fileId}/digest", id, hidden), null)
                .andExpect(status().isNotFound());
    }
}
