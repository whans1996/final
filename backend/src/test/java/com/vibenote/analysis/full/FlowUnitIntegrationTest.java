package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.flow.unit.FlowSelfExplanationGenerator;
import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.interview.AudioSamples;
import com.vibenote.llm.LlmBudget;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/**
 * UX-8a 흐름 단원 통합 테스트 (AC1·AC4·AC6·AC8~AC19·AC21). 입력은 {@link StaticRouteBuilderTest}의 가짜 할 일
 * 프로젝트(저장소 구조를 본뜸, eval 데이터 금지)이고 LLM은 mock이다. file_digests는 전역 캐시라 원문에 nonce를 넣는다.
 */
class FlowUnitIntegrationTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;
    @Autowired FullRunMapper mapper;
    @Autowired FullAnalysisJob job;
    @Autowired FullRunService fullRunService;
    @Autowired FlowSelfExplanationGenerator explanationGenerator;
    @Autowired Clock clock;

    @MockitoBean LlmBudget llmBudget;

    private String nonce;

    @BeforeEach
    void setUp() {
        given(llmBudget.available()).willReturn(true);
        nonce = UUID.randomUUID().toString();
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@ux8a.test'");
    }

    // ── 데이터 ──

    private long user(String name) {
        return userService.signup(
                new SignupRequest(name + "@ux8a.test", "vibe1234", name, "JUNIOR"));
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

    private void file(long analysisId, String path, String layer, boolean selected, String code) {
        String content = code + "\n// " + nonce + "\n";
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, importance,"
                        + " content_hash) VALUES (?, ?, ?, ?, ?, SHA2(?, 256))",
                analysisId,
                path,
                layer,
                selected,
                path.length(),
                TestBlobs.put(jdbc, content));
    }

    /**
     * FE 호출 → 컨트롤러 → 서비스 → 매퍼 → XML 경로 하나(POST /api/todos)와 단계 하나짜리 경로(GET /api/todos/{id})가 있는 분석.
     * 선별은 XML·유틸만 빼고 모두. 퀴즈가 있으면 빈 퀴즈를 만든다.
     */
    private long sample(long userId, boolean isPublic, boolean quiz) {
        long id = analysis(userId, true, isPublic);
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
                true,
                StaticRouteBuilderTest.SERVICE);
        file(
                id,
                "backend/src/main/java/com/example/todo/mapper/TodoMapper.java",
                "mapper",
                true,
                StaticRouteBuilderTest.MAPPER);
        file(
                id,
                "backend/src/main/resources/mapper/TodoMapper.xml",
                "mapper",
                false,
                StaticRouteBuilderTest.XML);
        file(
                id,
                "backend/src/main/java/com/example/todo/util/Strings.java",
                "util",
                false,
                "public class Strings { static boolean blank(String s) { return s.isBlank(); } }");
        file(id, "README.md", "doc", false, "# todo");
        if (quiz) {
            jdbc.update(
                    "INSERT INTO quizzes (analysis_id, created_at) VALUES (?, ?)",
                    id,
                    LocalDateTime.now(KST).withNano(0));
        }
        return id;
    }

    private void runNow(long analysisId) {
        mapper.insertRun(analysisId, FullRunService.initialPhases(), LocalDateTime.now(clock));
        job.run(analysisId, 1);
    }

    private long unitId(long analysisId) {
        return jdbc.queryForObject(
                "SELECT id FROM analysis_flow_units WHERE analysis_id = ? AND no = 1",
                Long.class,
                analysisId);
    }

    private PhaseProgress phase(long analysisId, FullRunPhase phase) {
        return FullRunJson.phases(mapper.findRun(analysisId).orElseThrow().phases()).stream()
                .filter(p -> p.phase().equals(phase.name()))
                .findFirst()
                .orElseThrow();
    }

    private ResultActions perform(MockHttpServletRequestBuilder req, Long userId) throws Exception {
        if (userId != null) {
            req.header(
                    "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
        }
        return mockMvc.perform(req);
    }

    private void waitUntil(String sql, Object... args) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            Integer n = jdbc.queryForObject(sql, Integer.class, args);
            if (n != null && n > 0) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("기다린 상태가 되지 않음: " + sql);
    }

    // ── AC1·AC4·AC6·AC17 생성·저장 ──

    @Test
    void AC1_AC4_AC6_AC17_FLOWS가_흐름_단원과_확인_문항_3개와_면접_질문_2개를_저장한다() {
        long me = user("ac1");
        long id = sample(me, false, true);

        runNow(id);

        PhaseProgress flows = phase(id, FullRunPhase.FLOWS);
        assertThat(flows.status()).isEqualTo("DONE");
        assertThat(flows.total()).isEqualTo(1);
        Map<String, Object> unit =
                jdbc.queryForMap(
                        "SELECT method, path, title, grounded, JSON_LENGTH(steps) n FROM"
                                + " analysis_flow_units WHERE analysis_id = ?",
                        id);
        assertThat(unit.get("method")).isEqualTo("POST");
        assertThat(unit.get("path")).isEqualTo("/api/todos");
        assertThat(((Number) unit.get("n")).intValue()).isGreaterThanOrEqualTo(4);
        long unitId = unitId(id);
        List<String> types =
                jdbc.queryForList(
                        "SELECT type FROM quiz_questions WHERE flow_unit_id = ? AND origin = 'FLOW'"
                                + " ORDER BY id",
                        String.class,
                        unitId);
        assertThat(types).containsExactly("MCQ", "MCQ", "PREDICT_NEXT");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM interview_questions WHERE flow_unit_id = ?"
                                        + " AND category = 'FLOW'",
                                Integer.class,
                                unitId))
                .isEqualTo(2);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM analysis_interviews WHERE analysis_id = ?",
                                String.class,
                                id))
                .isEqualTo("NONE");
    }

    @Test
    void AC8_퀴즈가_없으면_확인_문항_없이_흐름을_저장한다() throws Exception {
        long me = user("ac8");
        long id = sample(me, false, false);

        runNow(id);

        assertThat(phase(id, FullRunPhase.FLOWS).status()).isEqualTo("DONE");
        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId(id)), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checks.available").value(true))
                .andExpect(jsonPath("$.checks.questions").isEmpty())
                // 문항 0개면 확인은 끝난 것으로 본다 (AC13)
                .andExpect(jsonPath("$.progress.checked").value(true));
    }

    // ── AC9·AC11·AC13 조회 ──

    @Test
    void AC9_AC13_주인은_흐름_목록과_진행을_본다() throws Exception {
        long me = user("ac9");
        long id = sample(me, false, true);
        runNow(id);

        perform(get("/api/analyses/{id}/flow-units", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ui").value("FLOW_UNITS"))
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.summary.total").value(1))
                .andExpect(jsonPath("$.summary.explained").value(0))
                .andExpect(jsonPath("$.units[0].no").value(1))
                .andExpect(jsonPath("$.units[0].method").value("POST"))
                .andExpect(jsonPath("$.units[0].progress.read").value(false))
                .andExpect(jsonPath("$.units[0].nextStage").value("READ"));
    }

    @Test
    void AC9_전체_실행을_끈_분석은_OFF다() throws Exception {
        long me = user("ac9off");
        long id = analysis(me, false, false);

        perform(get("/api/analyses/{id}/flow-units", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OFF"))
                .andExpect(jsonPath("$.units").isEmpty());
    }

    @Test
    void AC11_상세는_정답_없이_문항과_질문과_단계를_준다() throws Exception {
        long me = user("ac11");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);

        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps[0].order").value(1))
                .andExpect(jsonPath("$.steps[0].why").isString())
                .andExpect(jsonPath("$.checks.quizId").isNumber())
                .andExpect(jsonPath("$.checks.questions.length()").value(3))
                .andExpect(jsonPath("$.checks.questions[2].type").value("PREDICT_NEXT"))
                .andExpect(jsonPath("$.checks.questions[2].code").isString())
                .andExpect(jsonPath("$.checks.questions[0].answerIndex").doesNotExist())
                .andExpect(jsonPath("$.checks.questions[0].lastResult").isEmpty())
                .andExpect(jsonPath("$.interview.questions.length()").value(2))
                .andExpect(jsonPath("$.selfExplanation.available").value(true))
                .andExpect(jsonPath("$.selfExplanation.last").isEmpty());
    }

    @Test
    void AC11_비주인은_선별_파일만인_흐름만_보고_문항은_못_본다() throws Exception {
        long me = user("ac11o");
        long other = user("ac11p");
        long id = sample(me, true, true);
        runNow(id);
        long unitId = unitId(id);
        // 모든 단계 파일이 선별이면 비주인도 본다
        jdbc.update("UPDATE analysis_files SET selected = TRUE WHERE analysis_id = ?", id);

        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checks.available").value(false))
                .andExpect(jsonPath("$.checks.questions").isEmpty())
                .andExpect(jsonPath("$.interview.available").value(false))
                .andExpect(jsonPath("$.selfExplanation.available").value(false));
        jdbc.update(
                "UPDATE analysis_files SET selected = FALSE WHERE analysis_id = ? AND path LIKE"
                        + " '%/TodoMapper.java'",
                id);
        perform(get("/api/analyses/{id}/flow-units", id), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.units").isEmpty());
        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_037"));
    }

    @Test
    void FR1b_AC15_공개_샘플_분석의_흐름_단원은_비회원도_목록과_4단계_상세를_보고_비공개는_404다() throws Exception {
        long me = user("fr1bs");
        long id = sample(me, true, true);
        runNow(id);
        long unitId = unitId(id);
        jdbc.update("UPDATE analysis_files SET selected = TRUE WHERE analysis_id = ?", id);

        perform(get("/api/analyses/{id}/flow-units", id), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.units[0].id").value(unitId));
        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps").isNotEmpty())
                .andExpect(jsonPath("$.selfExplanation.available").value(false));

        jdbc.update("UPDATE analyses SET is_public = FALSE WHERE id = ?", id);
        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void AC12_AC13_읽음과_정답이_진행을_움직이고_남의_읽음은_섞이지_않는다() throws Exception {
        long me = user("ac12");
        long other = user("ac12o");
        long id = sample(me, true, true);
        runNow(id);
        jdbc.update("UPDATE analysis_files SET selected = TRUE WHERE analysis_id = ?", id);
        long unitId = unitId(id);

        perform(
                        put("/api/analyses/{id}/flow-units/{u}/read", id, unitId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"read\":true}"),
                        other)
                .andExpect(status().isOk());
        perform(get("/api/analyses/{id}/flow-units", id), me)
                .andExpect(jsonPath("$.units[0].progress.read").value(false));

        for (int i = 0; i < 2; i++) {
            perform(
                            put("/api/analyses/{id}/flow-units/{u}/read", id, unitId)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"read\":true}"),
                            me)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.read").value(true));
        }
        perform(get("/api/analyses/{id}/flow-units", id), me)
                .andExpect(jsonPath("$.units[0].progress.read").value(true))
                .andExpect(jsonPath("$.units[0].nextStage").value("CHECK"));

        // 마지막 답이 모두 정답이면 확인 끝 (앞 시도의 오답은 보지 않는다)
        long quizId =
                jdbc.queryForObject(
                        "SELECT quiz_id FROM quiz_questions WHERE flow_unit_id = ? LIMIT 1",
                        Long.class,
                        unitId);
        List<Long> questions =
                jdbc.queryForList(
                        "SELECT id FROM quiz_questions WHERE flow_unit_id = ?", Long.class, unitId);
        attempt(quizId, me, questions, false, LocalDateTime.now(KST).minusMinutes(5).withNano(0));
        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), me)
                .andExpect(jsonPath("$.checks.questions[0].lastResult").value("WRONG"))
                .andExpect(jsonPath("$.nextStage").value("CHECK"));
        attempt(quizId, me, questions, true, LocalDateTime.now(KST).withNano(0));
        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), me)
                .andExpect(jsonPath("$.checks.questions[0].lastResult").value("CORRECT"))
                .andExpect(jsonPath("$.progress.checked").value(true))
                .andExpect(jsonPath("$.nextStage").value("EXPLAIN"));

        perform(
                        put("/api/analyses/{id}/flow-units/{u}/read", id, unitId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"read\":false}"),
                        me)
                .andExpect(jsonPath("$.read").value(false));
        perform(
                        put("/api/analyses/{id}/flow-units/{u}/read", id, unitId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"),
                        me)
                .andExpect(status().isBadRequest());
        perform(
                        put("/api/analyses/{id}/flow-units/{u}/read", id, unitId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"read\":true}"),
                        null)
                .andExpect(status().isUnauthorized());
    }

    private void attempt(
            long quizId, long userId, List<Long> questions, boolean correct, LocalDateTime at) {
        jdbc.update(
                "INSERT INTO quiz_attempts (quiz_id, user_id, score, total, created_at) VALUES (?,"
                        + " ?, ?, ?, ?)",
                quizId,
                userId,
                correct ? questions.size() : 0,
                questions.size(),
                at);
        long attemptId =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM quiz_attempts WHERE user_id = ?", Long.class, userId);
        for (long q : questions) {
            jdbc.update(
                    "INSERT INTO quiz_answers (attempt_id, question_id, selected_index, is_correct)"
                            + " VALUES (?, ?, 0, ?)",
                    attemptId,
                    q,
                    correct);
        }
    }

    // ── AC10 만들기 ──

    @Test
    void AC10_이미_DONE이면_409_ANALYSIS_035_ROUTE_전이면_036_비주인은_404() throws Exception {
        long me = user("ac10");
        long other = user("ac10o");
        long done = sample(me, false, true);
        runNow(done);
        long noRun = sample(me, false, true);

        perform(post("/api/analyses/{id}/flow-units", done), me)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_035"));
        perform(post("/api/analyses/{id}/flow-units", noRun), me)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_036"));
        perform(post("/api/analyses/{id}/flow-units", done), other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    @Test
    void AC10_흐름이_없는_끝난_실행에서_흐름만_다시_만든다() throws Exception {
        long me = user("ac10r");
        long id = sample(me, false, true);
        runNow(id);
        // UX-8 전 실행처럼: 흐름 없음, FLOWS 단계 없음
        jdbc.update("DELETE FROM analysis_flow_units WHERE analysis_id = ?", id);
        jdbc.update(
                "UPDATE analysis_full_runs SET phases = JSON_REMOVE(phases, '$[3]') WHERE"
                        + " analysis_id = ?",
                id);
        perform(get("/api/analyses/{id}/flow-units", id), me)
                .andExpect(jsonPath("$.status").value("NONE"));

        perform(post("/api/analyses/{id}/flow-units", id), me)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));

        waitUntil(
                "SELECT COUNT(*) FROM analysis_full_runs WHERE analysis_id = ? AND status NOT IN"
                        + " ('PENDING', 'RUNNING')",
                id);
        assertThat(mapper.findRun(id).orElseThrow().status()).isEqualTo("DONE");
        assertThat(phase(id, FullRunPhase.FLOWS).status()).isEqualTo("DONE");
        assertThat(phase(id, FullRunPhase.DIGEST).status()).isEqualTo("DONE");
        perform(get("/api/analyses/{id}/flow-units", id), me)
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.units.length()").value(1));
        // 다시 만든 흐름의 문항도 3개 (앞 흐름 문항은 FK로 지워짐)
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM quiz_questions q JOIN quizzes z ON z.id ="
                                    + " q.quiz_id WHERE z.analysis_id = ? AND q.origin = 'FLOW'",
                                Integer.class,
                                id))
                .isEqualTo(3);
    }

    @Test
    void 자체점검_실행_횟수를_다_쓰면_흐름_다시_만들기도_429_ANALYSIS_040이다() throws Exception {
        long me = user("ac10m");
        long id = sample(me, false, true);
        runNow(id);
        jdbc.update("DELETE FROM analysis_flow_units WHERE analysis_id = ?", id);
        jdbc.update(
                "UPDATE analysis_full_runs SET phases = JSON_REMOVE(phases, '$[3]'), attempts = ?"
                        + " WHERE analysis_id = ?",
                FullRunService.MAX_ATTEMPTS,
                id);

        perform(post("/api/analyses/{id}/flow-units", id), me)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_040"));
    }

    @Test
    void AC4_다시_채우기가_흐름_전에_멈춰도_끝난_FLOWS는_DONE으로_남는다() {
        long me = user("ac4h");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);
        // 요약이 없는 새 파일이 있어야 DIGEST가 LLM을 부르고, 그때 예산이 다해 실행이 흐름 전에 멈춘다
        file(
                id,
                "backend/src/main/java/com/example/todo/web/NewController.java",
                "controller",
                false,
                "public class NewController { void ping() {} }");
        jdbc.update("UPDATE analysis_full_runs SET status = 'PARTIAL' WHERE analysis_id = ?", id);
        mapper.restartRun(id, fullRunService.restartPhases(id), LocalDateTime.now(clock));
        given(llmBudget.available()).willReturn(false);

        job.run(id, 2);

        assertThat(mapper.findRun(id).orElseThrow().status()).isEqualTo("PARTIAL");
        assertThat(phase(id, FullRunPhase.FLOWS).status()).isEqualTo("DONE");
        assertThat(unitId(id)).isEqualTo(unitId);
    }

    @Test
    void AC4_전체_실행을_다시_채워도_끝난_흐름_단원과_읽음은_그대로다() throws Exception {
        long me = user("ac4r");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);
        perform(
                        put("/api/analyses/{id}/flow-units/{u}/read", id, unitId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"read\":true}"),
                        me)
                .andExpect(status().isOk());
        // EXPLAIN 묶음 하나가 실패한 것처럼 실행을 PARTIAL로 두면 다시 채우기가 열린다
        jdbc.update("UPDATE analysis_full_runs SET status = 'PARTIAL' WHERE analysis_id = ?", id);

        perform(post("/api/analyses/{id}/full-run", id), me).andExpect(status().isAccepted());
        waitUntil(
                "SELECT COUNT(*) FROM analysis_full_runs WHERE analysis_id = ? AND attempts = 2"
                        + " AND status NOT IN ('PENDING', 'RUNNING')",
                id);

        // 흐름 행을 지우면 FLOW 문항·풀이·면접 답·읽음이 CASCADE로 사라진다 (spec 4절)
        assertThat(unitId(id)).isEqualTo(unitId);
        assertThat(phase(id, FullRunPhase.FLOWS).status()).isEqualTo("DONE");
        assertThat(phase(id, FullRunPhase.FLOWS).total()).isEqualTo(1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM quiz_questions WHERE flow_unit_id = ?",
                                Integer.class,
                                unitId))
                .isEqualTo(3);
        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progress.read").value(true));
    }

    @Test
    void AC14_흐름_문항을_기존_풀이_API로_일부_제출하면_결과에_단계가_붙고_확인이_끝난다() throws Exception {
        long me = user("ac14");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);
        long quizId =
                jdbc.queryForObject("SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, id);
        List<Map<String, Object>> questions =
                jdbc.queryForList(
                        "SELECT id, answer_index, step_order FROM quiz_questions WHERE flow_unit_id"
                                + " = ? ORDER BY id",
                        unitId);
        StringBuilder answers = new StringBuilder();
        for (Map<String, Object> q : questions) {
            answers.append(answers.isEmpty() ? "" : ",")
                    .append("{\"questionId\":")
                    .append(q.get("id"))
                    .append(",\"selectedIndex\":")
                    .append(q.get("answer_index"))
                    .append('}');
        }

        perform(
                        post("/api/quizzes/{quizId}/attempts", quizId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"partial\":true,\"answers\":[" + answers + "]}"),
                        me)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results.length()").value(3))
                .andExpect(jsonPath("$.results[0].flowUnitId").value(unitId))
                .andExpect(
                        jsonPath("$.results[0].stepOrder")
                                .value(((Number) questions.get(0).get("step_order")).intValue()));

        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progress.checked").value(true));
    }

    // ── AC15·AC16 흐름 내 말로 설명 ──

    @Test
    void AC15_AC16_흐름_설명을_첨삭하고_통과를_코드로_계산한다() throws Exception {
        long me = user("ac15");
        long other = user("ac15o");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);
        String text =
                "{\"text\":\"할 일 추가 요청은 화면의 addTodo가 보내고 컨트롤러 create가 서비스로 넘긴 다음 매퍼가"
                        + " todos 테이블에 저장해요.\"}";

        perform(
                        post("/api/analyses/{id}/flow-units/{u}/self-explanations", id, unitId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"text\":\"짧아요\"}"),
                        me)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        perform(
                        post("/api/analyses/{id}/flow-units/{u}/self-explanations", id, unitId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(text),
                        other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        perform(
                        post("/api/analyses/{id}/flow-units/{u}/self-explanations", id, unitId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(text),
                        null)
                .andExpect(status().isUnauthorized());
        perform(
                        post("/api/analyses/{id}/flow-units/{u}/self-explanations", id, 999999L)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(text),
                        me)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_037"));

        String body =
                perform(
                                post(
                                                "/api/analyses/{id}/flow-units/{u}/self-explanations",
                                                id,
                                                unitId)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(text),
                                me)
                        .andExpect(status().isAccepted())
                        .andExpect(jsonPath("$.status").value("PENDING"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long explanationId = objectMapper.readTree(body).get("id").asLong();
        explanationGenerator.generate(explanationId);
        waitUntil(
                "SELECT COUNT(*) FROM self_explanations WHERE id = ? AND status = 'DONE'",
                explanationId);

        // mock fixture: CORRECT 2 · MISSING 1 → 통과
        perform(get("/api/analyses/{id}/flow-units/{u}/self-explanations", id, unitId), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].flowUnitId").value(unitId))
                .andExpect(jsonPath("$.items[0].status").value("DONE"))
                .andExpect(jsonPath("$.items[0].passed").value(true))
                .andExpect(jsonPath("$.items[0].result.items.length()").value(3))
                .andExpect(jsonPath("$.items[0].result.feedback").isString());
        perform(get("/api/analyses/{id}/flow-units", id), me)
                .andExpect(jsonPath("$.summary.explained").value(1))
                .andExpect(jsonPath("$.units[0].progress.explained").value(true));
        perform(get("/api/analyses/{id}/flow-units/{u}", id, unitId), me)
                .andExpect(jsonPath("$.selfExplanation.last.passed").value(true));
    }

    // ── AC18 면접 ──

    @Test
    void UX17_AC32_흐름_설명을_녹음하면_받아쓴_글을_주고_남의_분석과_없는_흐름은_404다() throws Exception {
        long me = user("ux17a");
        long other = user("ux17b");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);
        byte[] audio = AudioSamples.webmOpus(4);

        send(recording(id, unitId, audio), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").isNotEmpty())
                .andExpect(jsonPath("$.durationSeconds").value(4.0));
        send(recording(id, unitId, audio), other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        send(recording(id, 999999L, audio), me)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_037"));
        send(recording(id, unitId, audio), null).andExpect(status().isUnauthorized());
        send(recording(id, unitId, "text".getBytes()), me)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SPEECH_400"));

        // 받아쓰기만으로는 설명이 저장되지 않는다: 고친 뒤 직접 제출한다
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM self_explanations WHERE user_id = ?",
                                Integer.class,
                                me))
                .isZero();

        jdbc.update("UPDATE analyses SET status = 'EXPLAINING' WHERE id = ?", id);
        send(recording(id, unitId, audio), me)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_033"));
    }

    private MockMultipartHttpServletRequestBuilder recording(long id, long unitId, byte[] audio) {
        MockMultipartHttpServletRequestBuilder req =
                multipart("/api/analyses/{id}/flow-units/{u}/transcriptions", id, unitId);
        req.file(new MockMultipartFile("audio", "explain.webm", "audio/webm;codecs=opus", audio));
        req.param("durationSeconds", "4");
        return req;
    }

    private ResultActions send(MockMultipartHttpServletRequestBuilder req, Long userId)
            throws Exception {
        if (userId != null) {
            req.header(
                    "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
        }
        return mockMvc.perform(req);
    }

    @Test
    void AC18_흐름_질문만_있으면_면접은_NONE이고_질문에_flowUnitId가_붙는다() throws Exception {
        long me = user("ac18");
        long id = sample(me, false, true);
        runNow(id);

        perform(get("/api/analyses/{id}/interview", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NONE"))
                .andExpect(jsonPath("$.questions[0].flowUnitId").value(unitId(id)));
    }

    @Test
    void AC18_면접_질문을_만들고_다시_만들어도_흐름_질문은_그대로다() throws Exception {
        long me = user("ac18r");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);

        perform(post("/api/analyses/{id}/interview", id), me).andExpect(status().isAccepted());
        waitUntil(
                "SELECT COUNT(*) FROM analysis_interviews WHERE analysis_id = ? AND status <>"
                        + " 'PENDING'",
                id);
        assertThat(flowQuestions(unitId)).isEqualTo(2);
        String first =
                jdbc.queryForObject(
                        "SELECT status FROM analysis_interviews WHERE analysis_id = ?",
                        String.class,
                        id);
        if ("DONE".equals(first)) {
            perform(post("/api/analyses/{id}/interview", id), me).andExpect(status().isAccepted());
            waitUntil(
                    "SELECT COUNT(*) FROM analysis_interviews WHERE analysis_id = ? AND status <>"
                            + " 'PENDING'",
                    id);
            assertThat(flowQuestions(unitId)).isEqualTo(2);
        }
    }

    /** 보관하지 않은 그 흐름의 면접 질문 수 (generation 0). */
    private int flowQuestions(long unitId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM interview_questions WHERE flow_unit_id = ? AND archived_at IS"
                        + " NULL AND generation = 0",
                Integer.class,
                unitId);
    }

    // ── AC20 학습 길 ──

    @Test
    void AC20_학습_길_다음_할_일은_첫_미완료_흐름이다() throws Exception {
        long me = user("ac20");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);

        perform(get("/api/analyses/{id}/journey", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next.kind").value("FLOW_UNIT"))
                .andExpect(jsonPath("$.next.unitId").value(unitId))
                .andExpect(jsonPath("$.next.title").value("(mock) 흐름 1"))
                .andExpect(jsonPath("$.next.stage").value("READ"));
    }

    // ── AC19 EXPLAIN ──

    @Test
    void AC19_선별_밖_코드_파일에_해설을_만들고_문서는_뺀다() {
        long me = user("ac19");
        long id = sample(me, false, true);

        runNow(id);

        PhaseProgress explain = phase(id, FullRunPhase.EXPLAIN);
        assertThat(explain.status()).isEqualTo("DONE");
        assertThat(explain.total()).isEqualTo(2);
        assertThat(explain.done()).isEqualTo(2);
        assertThat(
                        jdbc.queryForList(
                                "SELECT path FROM analysis_files WHERE analysis_id = ? AND"
                                        + " explain_source = 'FULL_RUN' AND summary IS NOT NULL",
                                String.class,
                                id))
                .containsExactlyInAnyOrder(
                        "backend/src/main/resources/mapper/TodoMapper.xml",
                        "backend/src/main/java/com/example/todo/util/Strings.java");
    }

    @Test
    void AC19_파일_수_상한에_닿으면_멈추고_capped에_남은_수를_적는다() {
        long me = user("ac19c");
        long id = sample(me, false, true);
        FullRunProperties original =
                (FullRunProperties) ReflectionTestUtils.getField(job, "properties");
        ReflectionTestUtils.setField(
                job,
                "properties",
                with(original, true, new FullRunProperties.Explain(true, 1, 600_000)));
        try {
            runNow(id);
        } finally {
            ReflectionTestUtils.setField(job, "properties", original);
        }

        PhaseProgress explain = phase(id, FullRunPhase.EXPLAIN);
        assertThat(explain.status()).isEqualTo("DONE");
        assertThat(explain.done()).isEqualTo(1);
        assertThat(explain.failed()).isZero();
        assertThat(explain.capped()).isEqualTo(1);
        assertThat(mapper.findRun(id).orElseThrow().status()).isEqualTo("DONE");
    }

    @Test
    void 자체점검_파일_수_상한은_분석당이라_다시_채워도_늘지_않는다() {
        long me = user("ac19d");
        long id = sample(me, false, true);
        FullRunProperties original =
                (FullRunProperties) ReflectionTestUtils.getField(job, "properties");
        ReflectionTestUtils.setField(
                job,
                "properties",
                with(original, true, new FullRunProperties.Explain(true, 1, 600_000)));
        try {
            runNow(id);
            jdbc.update(
                    "UPDATE analysis_full_runs SET status = 'PARTIAL' WHERE analysis_id = ?", id);
            mapper.restartRun(id, fullRunService.restartPhases(id), LocalDateTime.now(clock));
            job.run(id, 2);
        } finally {
            ReflectionTestUtils.setField(job, "properties", original);
        }

        assertThat(mapper.countFullRunExplained(id)).isEqualTo(1);
        assertThat(phase(id, FullRunPhase.EXPLAIN).capped()).isEqualTo(1);
    }

    @Test
    void AC19_EXPLAIN_중에_하루_예산이_다하면_멈추고_실행은_PARTIAL_LLM_BUDGET이다() {
        long me = user("ac19b");
        long id = sample(me, false, true);
        // EXPLAIN 단계(FullAnalysisJob.explain 아래)에서만 예산이 다한 것처럼 본다. 파일 해설기는 LLM_503을 빈 결과로 바꾼다
        given(llmBudget.available())
                .willAnswer(
                        inv ->
                                java.util.Arrays.stream(Thread.currentThread().getStackTrace())
                                        .noneMatch(
                                                e ->
                                                        e.getClassName()
                                                                        .equals(
                                                                                FullAnalysisJob
                                                                                        .class
                                                                                        .getName())
                                                                && e.getMethodName()
                                                                        .equals("explain")));

        runNow(id);

        FullRunRow run = mapper.findRun(id).orElseThrow();
        assertThat(run.status()).isEqualTo("PARTIAL");
        assertThat(run.errorCode()).isEqualTo("LLM_BUDGET");
        PhaseProgress explain = phase(id, FullRunPhase.EXPLAIN);
        assertThat(explain.status()).isEqualTo("PARTIAL");
        assertThat(explain.done()).isZero();
        assertThat(phase(id, FullRunPhase.FLOWS).status()).isEqualTo("DONE");
    }

    // ── AC21 스위치 ──

    @Test
    void AC21_flows와_explain이_꺼지면_두_단계는_total_0으로_건너뛴다() {
        long me = user("ac21");
        long id = sample(me, false, true);
        FullRunProperties original =
                (FullRunProperties) ReflectionTestUtils.getField(job, "properties");
        ReflectionTestUtils.setField(
                job,
                "properties",
                with(original, false, new FullRunProperties.Explain(false, 150, 600_000)));
        try {
            runNow(id);
        } finally {
            ReflectionTestUtils.setField(job, "properties", original);
        }

        assertThat(phase(id, FullRunPhase.FLOWS).status()).isEqualTo("SKIPPED");
        assertThat(phase(id, FullRunPhase.FLOWS).total()).isZero();
        assertThat(phase(id, FullRunPhase.EXPLAIN).status()).isEqualTo("SKIPPED");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_flow_units WHERE analysis_id = ?",
                                Integer.class,
                                id))
                .isZero();
    }

    private static FullRunProperties with(
            FullRunProperties p, boolean flows, FullRunProperties.Explain explain) {
        return new FullRunProperties(
                p.enabled(),
                p.digest(),
                p.module(),
                p.route(),
                p.expand(),
                p.embed(),
                p.batchSize(),
                p.maxFileChars(),
                p.modulesPerCall(),
                p.routesPerCall(),
                p.maxConcepts(),
                p.concurrency(),
                p.tokensPerMinute(),
                p.maxRetries(),
                flows,
                explain);
    }

    // ── 강사 리뷰 12-23: 다시 만들기가 회원 기록을 지우지 않는다 ──

    /** 주인이 흐름 문항을 풀고 면접 질문에 답한 상태로 만든다. 면접 답 id를 돌려준다. */
    private long learn(long me, long unitId) {
        List<Long> questions =
                jdbc.queryForList(
                        "SELECT id FROM quiz_questions WHERE flow_unit_id = ? ORDER BY id",
                        Long.class,
                        unitId);
        long quizId =
                jdbc.queryForObject(
                        "SELECT quiz_id FROM quiz_questions WHERE id = ?",
                        Long.class,
                        questions.get(0));
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        attempt(quizId, me, questions, true, now);
        jdbc.update(
                "INSERT INTO interview_answers (question_id, user_id, answer, status, requested_at,"
                        + " created_at, updated_at) SELECT MIN(id), ?, '컨트롤러가 요청을 받아 서비스로"
                        + " 넘깁니다', 'DONE', ?, ?, ? FROM interview_questions WHERE flow_unit_id = ?",
                me,
                now,
                now,
                now,
                unitId);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM interview_answers WHERE user_id = ?", Long.class, me);
    }

    private int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    private void flowsPartial(long analysisId) {
        jdbc.update(
                "UPDATE analysis_full_runs SET status = 'PARTIAL' WHERE analysis_id = ?",
                analysisId);
        List<PhaseProgress> phases =
                FullRunJson.phases(mapper.findRun(analysisId).orElseThrow().phases()).stream()
                        .map(
                                p ->
                                        p.phase().equals("FLOWS")
                                                ? PhaseProgress.pending(FullRunPhase.FLOWS)
                                                : p)
                        .toList();
        jdbc.update(
                "UPDATE analysis_full_runs SET phases = ? WHERE analysis_id = ?",
                FullRunJson.write(phases),
                analysisId);
    }

    @Test
    void 리뷰1_FLOWS를_다시_돌려도_다_만든_단원과_풀이와_면접_답은_그대로다() {
        long me = user("rv1");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);
        long answer = learn(me, unitId);
        flowsPartial(id);
        mapper.restartRun(id, fullRunService.restartPhases(id), LocalDateTime.now(clock));

        job.run(id, 2);

        assertThat(phase(id, FullRunPhase.FLOWS).status()).isEqualTo("DONE");
        assertThat(unitId(id)).isEqualTo(unitId);
        assertThat(count("SELECT COUNT(*) FROM analysis_flow_units WHERE analysis_id = ?", id))
                .isEqualTo(1);
        // 문항·질문이 두 벌이 되지 않는다
        assertThat(count("SELECT COUNT(*) FROM quiz_questions WHERE flow_unit_id = ?", unitId))
                .isEqualTo(3);
        assertThat(count("SELECT COUNT(*) FROM interview_questions WHERE flow_unit_id = ?", unitId))
                .isEqualTo(2);
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM quiz_answers a JOIN quiz_questions q ON q.id"
                                        + " = a.question_id WHERE q.flow_unit_id = ?",
                                unitId))
                .isEqualTo(3);
        assertThat(count("SELECT COUNT(*) FROM interview_answers WHERE id = ?", answer))
                .isEqualTo(1);
    }

    @Test
    void 리뷰1_이번에_고르지_않은_흐름은_답이_있으면_남고_없으면_지운다(
            @Autowired com.vibenote.analysis.flow.unit.FlowUnitSaver saver) {
        long me = user("rv1b");
        long id = sample(me, false, true);
        runNow(id);
        long unitId = unitId(id);
        long answer = learn(me, unitId);

        // 고르는 규칙이 바뀌어 이 흐름이 이번 결과에 없다
        saver.save(id, emptyFlows(), java.util.Map.of());

        assertThat(count("SELECT COUNT(*) FROM interview_answers WHERE id = ?", answer))
                .isEqualTo(1);
        jdbc.update("DELETE FROM interview_answers WHERE id = ?", answer);
        jdbc.update("DELETE FROM quiz_attempts WHERE user_id = ?", me);

        saver.save(id, emptyFlows(), java.util.Map.of());

        assertThat(count("SELECT COUNT(*) FROM analysis_flow_units WHERE analysis_id = ?", id))
                .isZero();
    }

    private static com.vibenote.analysis.flow.unit.FlowUnitGenerator.Result emptyFlows() {
        return new com.vibenote.analysis.flow.unit.FlowUnitGenerator.Result(
                List.of(), false, 0, "mock");
    }

    @Test
    void 리뷰7_FLOWS_중에_서버가_꺼지면_목록은_고르는_중이_아니라_다시_만들_수_있는_상태다() throws Exception {
        long me = user("rv7");
        long id = sample(me, false, true);
        List<PhaseProgress> phases =
                java.util.Arrays.stream(FullRunPhase.values())
                        .map(
                                p ->
                                        switch (p) {
                                            case DIGEST, MODULE, ROUTE ->
                                                    new PhaseProgress(p.name(), "DONE", 1, 1, 0);
                                            case FLOWS ->
                                                    new PhaseProgress(p.name(), "RUNNING", 0, 3, 0);
                                            default -> PhaseProgress.pending(p);
                                        })
                        .toList();
        mapper.insertRun(id, FullRunJson.write(phases), LocalDateTime.now(clock));
        jdbc.update("UPDATE analysis_full_runs SET status = 'RUNNING' WHERE analysis_id = ?", id);
        perform(get("/api/analyses/{id}/flow-units", id), me)
                .andExpect(jsonPath("$.status").value("RUNNING"));

        fullRunService.failInterrupted();

        perform(get("/api/analyses/{id}/flow-units", id), me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NONE"));
    }
}
