package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.vibenote.analysis.level.ExplanationTarget;
import com.vibenote.analysis.level.LevelContent;
import com.vibenote.analysis.level.LevelMapper;
import com.vibenote.analysis.level.LevelRun;
import com.vibenote.analysis.level.LevelRunJob;
import com.vibenote.analysis.level.LevelRunService;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.Level;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

/**
 * WP-6 AC3·AC4·AC7·AC8·AC9·AC11: 수준 전환 작업 실행. PENDING 행을 직접 넣고 {@link LevelRunJob#run}을 부른다. LLM은
 * mock 프로필이고 실패는 spy로 만든다. 데이터는 코드로 만든 예다 (eval 금지, 절대 규칙 11).
 */
class LevelRunJobTest extends AnalysisTestSupport {

    @MockitoSpyBean LlmClient llmClient;

    @Autowired LevelRunJob job;
    @Autowired LevelRunService levelRunService;
    @Autowired AnalysisRecovery recovery;
    @Autowired AiUsageService aiUsageService;
    @Autowired LevelMapper levelMapper;
    @Autowired PlatformTransactionManager txManager;

    /** 원래 수준 JUNIOR인 분석과 그 파일·흐름 id. */
    private record Fixture(long analysisId, long ctrl, long svc, long extra, long flow) {}

    private Fixture analysis(long userId) {
        long id = insertAnalysis(userId, "DONE", null, false, "todo-app");
        long ctrl =
                file(
                        id,
                        "src/main/java/todo/TodoController.java",
                        "controller",
                        "public class TodoController { private final TodoService todoService; }",
                        "컨트롤러 설명");
        long svc =
                file(
                        id,
                        "src/main/java/todo/TodoService.java",
                        "service",
                        "public class TodoService { }",
                        "서비스 설명");
        long extra = file(id, "src/main/java/todo/Todo.java", "domain", "class Todo {}", "도메인 설명");
        file(id, "src/main/java/todo/Util.java", "other", "class Util {}", null);
        jdbc.update(
                "UPDATE analyses SET level = 'JUNIOR', progress = 100, overview = ? WHERE id = ?",
                "{\"summary\":\"원래 개요\",\"techStack\":[],\"layers\":[],\"readingOrder\":[],"
                        + "\"apis\":[{\"method\":\"POST\",\"path\":\"/api/todos\",\"fileId\":"
                        + ctrl
                        + "}]}",
                id);
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, summary, steps,"
                        + " created_at, updated_at) VALUES (?, 'POST /api/todos', 'DONE', '원래 흐름',"
                        + " ?, NOW(), NOW())",
                id,
                "[{\"no\":1,\"layer\":\"controller\",\"fileId\":"
                        + ctrl
                        + ",\"path\":\"src/main/java/todo/TodoController.java\","
                        + "\"symbol\":\"TodoController.create\",\"title\":\"요청 받기\","
                        + "\"description\":\"원래 1\"},{\"no\":2,\"layer\":\"service\",\"fileId\":"
                        + svc
                        + ",\"path\":\"src/main/java/todo/TodoService.java\","
                        + "\"symbol\":\"TodoService.create\",\"title\":\"저장\","
                        + "\"description\":\"원래 2\"}]");
        long flow =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM analysis_flows WHERE analysis_id = ?", Long.class, id);
        return new Fixture(id, ctrl, svc, extra, flow);
    }

    private long file(long analysisId, String path, String layer, String content, String summary) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                        + " summary) VALUES (?, ?, ?, TRUE, SHA2(?, 256), ?)",
                analysisId,
                path,
                layer,
                TestBlobs.put(jdbc, content),
                summary);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    private long pendingRun(long analysisId, long userId, Long focus, int done) {
        return pendingRun(analysisId, userId, focus, done, "SENIOR");
    }

    private long pendingRun(long analysisId, long userId, Long focus, int done, String level) {
        jdbc.update(
                "INSERT INTO analysis_level_runs (analysis_id, level, status, focus_file_id,"
                        + " total_units, done_units, requested_by, requested_at) VALUES (?,"
                        + " ?, 'PENDING', ?, 5, ?, ?, ?)",
                analysisId,
                level,
                focus,
                done,
                userId,
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT id FROM analysis_level_runs WHERE analysis_id = ?", Long.class, analysisId);
    }

    private Map<String, Object> run(long runId) {
        return jdbc.queryForMap("SELECT * FROM analysis_level_runs WHERE id = ?", runId);
    }

    private List<String> explanationKeys(long analysisId) {
        return jdbc.queryForList(
                "SELECT CONCAT(target_type, ':', target_id) FROM analysis_level_explanations"
                        + " WHERE analysis_id = ? AND level = 'SENIOR' ORDER BY id",
                String.class,
                analysisId);
    }

    private JsonNode content(long analysisId, String type, long targetId) {
        return objectMapper.readTree(
                jdbc.queryForObject(
                        "SELECT content FROM analysis_level_explanations WHERE analysis_id = ? AND"
                                + " target_type = ? AND target_id = ?",
                        String.class,
                        analysisId,
                        type,
                        targetId));
    }

    private List<LlmRequest> llmCalls() {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeastOnce()).complete(captor.capture());
        return captor.getAllValues();
    }

    private static LlmRequest stage(LlmStage stage) {
        return argThat(r -> r != null && r.stage() == stage);
    }

    private long analysisUsed(long userId) {
        return aiUsageService.todayUsage(userId).items().get(0).used();
    }

    // ───────────── AC3 ─────────────

    @Test
    void AC3_개요_focus_파일_나머지_파일_흐름_순으로_만들고_DONE() {
        long userId = createUser("wp6job3", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, f.svc(), 0);

        job.run(runId);

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("done_units")).isEqualTo(5);
        assertThat(row.get("made_units")).isEqualTo(5);
        assertThat(row.get("failed_units")).isEqualTo(0);
        assertThat(row.get("finished_at")).isNotNull();
        assertThat(explanationKeys(f.analysisId()))
                .containsExactly(
                        "OVERVIEW:" + f.analysisId(),
                        "FILE:" + f.svc(),
                        "FILE:" + f.ctrl(),
                        "FILE:" + f.extra(),
                        "FLOW:" + f.flow());

        List<LlmRequest> calls = llmCalls();
        assertThat(calls)
                .extracting(LlmRequest::stage)
                .containsExactly(
                        LlmStage.OVERVIEW, LlmStage.FILE, LlmStage.FILE, LlmStage.FLOW_LEVEL);
        assertThat(calls).allMatch(r -> r.level() == Level.SENIOR);
        String newSummary =
                content(f.analysisId(), "OVERVIEW", f.analysisId()).path("summary").asString();
        assertThat(newSummary).isNotBlank().isNotEqualTo("원래 개요");
        // 첫 파일 묶음은 focus 파일 하나이고, 파일 프롬프트에는 그 수준의 새 개요 요약이 들어간다
        assertThat(calls.get(1).prompt())
                .contains("TodoService.java")
                .doesNotContain("TodoController.java")
                .contains(newSummary);
        assertThat(content(f.analysisId(), "FILE", f.svc()).path("summary").asString())
                .isNotBlank();
        assertThat(analysisUsed(userId)).isEqualTo(2); // 분석 1 + DONE 작업 1
    }

    // ───────────── AC4 ─────────────

    @Test
    void AC4_흐름은_원래_단계_수만큼_글만_다시_쓴다() throws Exception {
        long userId = createUser("wp6job4", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);

        job.run(runId);

        LlmRequest flowCall =
                llmCalls().stream()
                        .filter(r -> r.stage() == LlmStage.FLOW_LEVEL)
                        .findFirst()
                        .orElseThrow();
        assertThat(flowCall.prompt())
                .contains(
                        "<<<STEP no=1 layer=controller path=src/main/java/todo/TodoController.java")
                .contains("<<<STEP no=2 layer=service")
                .contains("원래 단계 이름: 요청 받기")
                .contains("public class TodoController");
        JsonNode flow = content(f.analysisId(), "FLOW", f.flow());
        assertThat(flow.path("summary").asString()).isNotBlank();
        assertThat(flow.path("steps")).hasSize(2);

        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                                        "/api/analyses/{id}/explanations", f.analysisId())
                                .param("level", "SENIOR")
                                .header("Authorization", bearer(userId)))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                                        "$.flows[0].steps[1].symbol")
                                .value("TodoService.create"))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                                        "$.flows[0].steps.length()")
                                .value(2));
    }

    @Test
    void AC4_단계_수가_다르게_오면_그_흐름은_실패한_단위() {
        long userId = createUser("wp6job4b", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        doReturn(
                        new LlmResponse(
                                "{\"summary\":\"요약\",\"steps\":[{\"no\":1,\"title\":\"t\","
                                        + "\"description\":\"d\"}]}",
                                "mock",
                                0,
                                0))
                .when(llmClient)
                .complete(stage(LlmStage.FLOW_LEVEL));

        job.run(runId);

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("done_units")).isEqualTo(4);
        assertThat(row.get("failed_units")).isEqualTo(1);
        assertThat(explanationKeys(f.analysisId())).doesNotContain("FLOW:" + f.flow());
    }

    // ───────────── AC7 ─────────────

    @Test
    void AC7_일부가_실패하면_끝까지_가서_DONE과_실패_수() {
        long userId = createUser("wp6job7", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        doThrow(new BusinessException(ErrorCode.LLM_503))
                .when(llmClient)
                .complete(stage(LlmStage.FILE));

        job.run(runId);

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("done_units")).isEqualTo(2);
        assertThat(row.get("failed_units")).isEqualTo(3);
        assertThat(row.get("error_code")).isNull();
    }

    @Test
    void AC7_만든_단위가_0이면_FAILED이고_한도에서_빠진다() {
        long userId = createUser("wp6job7b", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        assertThat(analysisUsed(userId)).isEqualTo(2); // 분석 1 + PENDING 작업 1
        doThrow(new BusinessException(ErrorCode.LLM_503))
                .when(llmClient)
                .complete(argThat(r -> r != null));

        job.run(runId);

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("LLM_503");
        assertThat(row.get("made_units")).isEqualTo(0);
        assertThat(row.get("failed_units")).isEqualTo(5);
        assertThat(analysisUsed(userId)).isEqualTo(1);
    }

    // ───────────── AC8 ─────────────

    @Test
    void AC8_취소하면_응답을_기다리던_단위는_버리고_다음_단위_전에_멈춘다() {
        long userId = createUser("wp6job8", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        doAnswer(
                        inv -> {
                            jdbc.update(
                                    "UPDATE analysis_level_runs SET status = 'CANCELED' WHERE id ="
                                            + " ?",
                                    runId);
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(stage(LlmStage.OVERVIEW));

        job.run(runId);

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("CANCELED");
        assertThat(row.get("done_units")).isEqualTo(0);
        assertThat(row.get("made_units")).isEqualTo(0);
        assertThat(explanationKeys(f.analysisId())).isEmpty();
        assertThat(llmCalls()).extracting(LlmRequest::stage).containsExactly(LlmStage.OVERVIEW);
        // 취소 뒤에 온 응답은 저장하지 않으므로 만든 단위 0 → 한도에서 빠진다 (분석 1회만)
        assertThat(analysisUsed(userId)).isEqualTo(1);
    }

    @Test
    void AC8_취소하면_이미_만든_단위는_남고_1회_차감이다() {
        long userId = createUser("wp6job8c", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        doAnswer(
                        inv -> {
                            jdbc.update(
                                    "UPDATE analysis_level_runs SET status = 'CANCELED' WHERE id ="
                                            + " ?",
                                    runId);
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(stage(LlmStage.FILE));

        job.run(runId);

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("CANCELED");
        assertThat(row.get("made_units")).isEqualTo(1);
        assertThat(explanationKeys(f.analysisId())).containsExactly("OVERVIEW:" + f.analysisId());
        assertThat(analysisUsed(userId)).isEqualTo(2);
    }

    @Test
    void AC8_AC9_취소_직후_다시_요청하면_옛_작업은_저장하지_않고_멈추며_새_작업만_센다() {
        long userId = createUser("wp6job8r", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        AtomicBoolean first = new AtomicBoolean(true);
        doAnswer(
                        inv -> {
                            if (first.getAndSet(false)) {
                                // 옛 작업이 개요 응답을 기다리는 동안 취소 → 같은 행으로 다시 요청 (attempt +1)
                                jdbc.update(
                                        "UPDATE analysis_level_runs SET status = 'PENDING',"
                                                + " attempt = attempt + 1, done_units = 0,"
                                                + " made_units = 0 WHERE id = ?",
                                        runId);
                            }
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(stage(LlmStage.OVERVIEW));

        job.run(runId);

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("PENDING");
        assertThat(row.get("done_units")).isEqualTo(0);
        assertThat(row.get("made_units")).isEqualTo(0);
        assertThat(row.get("failed_units")).isEqualTo(0);
        assertThat(explanationKeys(f.analysisId())).isEmpty();
        assertThat(llmCalls()).extracting(LlmRequest::stage).containsExactly(LlmStage.OVERVIEW);

        job.run(runId); // 새 요청의 작업

        row = run(runId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("done_units")).isEqualTo(5);
        assertThat(row.get("made_units")).isEqualTo(5);
    }

    @Test
    void AC8_단위_저장과_취소가_겹쳐도_데드락_없이_취소가_이기고_늦은_저장은_버린다() throws Exception {
        long userId = createUser("wp6job8l", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        jdbc.update("UPDATE analysis_level_runs SET status = 'RUNNING' WHERE id = ?", runId);
        LevelRun run = levelMapper.findRunById(runId).orElseThrow();
        TransactionTemplate tx = new TransactionTemplate(txManager);
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            // 취소·삭제처럼 분석 행을 먼저 잠그고 작업 행을 바꾸는 트랜잭션
            Future<?> cancel =
                    pool.submit(
                            () ->
                                    tx.executeWithoutResult(
                                            status -> {
                                                jdbc.queryForObject(
                                                        "SELECT id FROM analyses WHERE id = ? FOR"
                                                                + " UPDATE",
                                                        Long.class,
                                                        f.analysisId());
                                                locked.countDown();
                                                awaitQuietly(release);
                                                jdbc.update(
                                                        "UPDATE analysis_level_runs SET status ="
                                                                + " 'CANCELED' WHERE id = ?",
                                                        runId);
                                            }));
            assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();
            Future<Boolean> save =
                    pool.submit(
                            () ->
                                    levelRunService.saveUnit(
                                            run,
                                            ExplanationTarget.OVERVIEW,
                                            f.analysisId(),
                                            new LevelContent(
                                                    "숙련 개요", null, null, null, null, null, null,
                                                    null)));
            Thread.sleep(500); // 저장이 잠금을 기다리는 곳까지 가게 둔다
            release.countDown();

            cancel.get(20, TimeUnit.SECONDS);
            assertThat(save.get(20, TimeUnit.SECONDS)).isFalse();
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
        assertThat(run(runId).get("status")).isEqualTo("CANCELED");
        assertThat(run(runId).get("done_units")).isEqualTo(0);
        assertThat(explanationKeys(f.analysisId())).isEmpty();
    }

    @Test
    void WP5_AC27_LLM을_기다리는_사이_지운_흐름의_단위는_세되_설명은_남기지_않는다() {
        long userId = createUser("wp5lvl27", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        jdbc.update("UPDATE analysis_level_runs SET status = 'RUNNING' WHERE id = ?", runId);
        LevelRun run = levelMapper.findRunById(runId).orElseThrow();

        boolean counted =
                levelRunService.saveUnit(
                        run,
                        ExplanationTarget.FLOW,
                        987_654L,
                        new LevelContent("지운 흐름", null, null, null, null, null, null, null));

        assertThat(counted).isTrue();
        assertThat(run(runId).get("done_units")).isEqualTo(1);
        assertThat(explanationKeys(f.analysisId())).isEmpty();
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void AC8_시작_전에_취소된_작업은_실행하지_않고_한도에서_빠진다() {
        long userId = createUser("wp6job8b", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        jdbc.update("UPDATE analysis_level_runs SET status = 'CANCELED' WHERE id = ?", runId);

        job.run(runId);

        assertThat(run(runId).get("status")).isEqualTo("CANCELED");
        assertThat(explanationKeys(f.analysisId())).isEmpty();
        assertThat(analysisUsed(userId)).isEqualTo(1);
    }

    // ───────────── AC9 ─────────────

    @Test
    void AC9_이미_만든_단위는_건너뛰고_빠진_단위만_만든다() {
        long userId = createUser("wp6job9", "JUNIOR");
        Fixture f = analysis(userId);
        jdbc.update(
                "INSERT INTO analysis_level_explanations (analysis_id, level, target_type,"
                        + " target_id, content, created_at) VALUES (?, 'SENIOR', 'OVERVIEW', ?,"
                        + " '{\"summary\":\"저장된 숙련 개요\"}', NOW()), (?, 'SENIOR', 'FILE', ?,"
                        + " '{\"summary\":\"저장된 A\"}', NOW())",
                f.analysisId(),
                f.analysisId(),
                f.analysisId(),
                f.ctrl());
        long runId = pendingRun(f.analysisId(), userId, null, 2);

        job.run(runId);

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("done_units")).isEqualTo(5);
        assertThat(row.get("made_units")).isEqualTo(3);
        List<LlmRequest> calls = llmCalls();
        assertThat(calls)
                .extracting(LlmRequest::stage)
                .containsExactly(LlmStage.FILE, LlmStage.FLOW_LEVEL);
        assertThat(calls.get(0).prompt())
                .contains("저장된 숙련 개요")
                .doesNotContain("TodoController.java");
    }

    @Test
    void 이슈465_이미_만든_단위가_있는_작업은_이번에_모두_실패해도_DONE과_실패_수로_닫는다() {
        long userId = createUser("wp6job465", "JUNIOR");
        Fixture f = analysis(userId);
        jdbc.update(
                "INSERT INTO analysis_level_explanations (analysis_id, level, target_type,"
                        + " target_id, content, created_at) VALUES (?, 'SENIOR', 'OVERVIEW', ?,"
                        + " '{\"summary\":\"저장된 숙련 개요\"}', NOW())",
                f.analysisId(),
                f.analysisId());
        long runId = pendingRun(f.analysisId(), userId, null, 1);
        doThrow(new BusinessException(ErrorCode.LLM_503))
                .when(llmClient)
                .complete(argThat(r -> r != null));

        job.run(runId);

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("done_units")).isEqualTo(1);
        assertThat(row.get("failed_units")).isEqualTo(4);
        assertThat(row.get("error_code")).isNull();
    }

    // ───────────── AC11 ─────────────

    @Test
    void AC11_재기동되면_진행_중_작업은_FAILED이고_한도에서_빠진다() {
        long userId = createUser("wp6job11", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0);
        jdbc.update(
                "UPDATE analysis_level_runs SET status = 'RUNNING', made_units = 2 WHERE id = ?",
                runId);

        recovery.recover();

        Map<String, Object> row = run(runId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(row.get("finished_at")).isNotNull();
        assertThat(analysisUsed(userId)).isEqualTo(1);
    }

    // ───────────── WP-6 F2 비유 (AC15·AC16) ─────────────

    @Test
    void AC15_AC16_입문으로_전환하면_새_개요의_비유를_저장하고_파일_흐름_프롬프트에_넣는다() throws Exception {
        long userId = createUser("wp6job15", "JUNIOR");
        Fixture f = analysis(userId);
        long runId = pendingRun(f.analysisId(), userId, null, 0, "BEGINNER");

        job.run(runId);

        JsonNode overview =
                objectMapper.readTree(
                        jdbc.queryForObject(
                                "SELECT content FROM analysis_level_explanations WHERE"
                                        + " analysis_id = ? AND level = 'BEGINNER' AND target_type"
                                        + " = 'OVERVIEW'",
                                String.class,
                                f.analysisId()));
        String theme = overview.path("metaphor").path("theme").asString();
        assertThat(theme).isNotBlank();
        String firstRole =
                overview.path("metaphor").path("mappings").get(0).path("role").asString();
        List<LlmRequest> calls = llmCalls();
        assertThat(calls)
                .filteredOn(r -> r.stage() == LlmStage.FILE || r.stage() == LlmStage.FLOW_LEVEL)
                .isNotEmpty()
                .allSatisfy(
                        r ->
                                assertThat(r.prompt())
                                        .contains(theme + " — ")
                                        .contains(firstRole)
                                        .contains("새 비유를 만들지 않는다"));

        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                                        "/api/analyses/{id}/explanations", f.analysisId())
                                .param("level", "BEGINNER")
                                .header("Authorization", bearer(userId)))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                                        "$.overview.metaphor.theme")
                                .value(theme));
    }
}
