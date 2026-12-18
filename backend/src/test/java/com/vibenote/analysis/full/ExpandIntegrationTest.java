package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.llm.LlmBudget;
import com.vibenote.llm.LlmClient;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * AX-1 C4 AC28·AC29 개념·퀴즈 보강 통합 테스트. 보강 응답은 스파이로 바꾸고(근거 줄 실존 검사를 보려고), 퀴즈 문항은 mock fixture가 개념 이름으로
 * 붙인다. 원문마다 nonce를 넣어 전역 요약 캐시가 겹치지 않게 한다.
 */
class ExpandIntegrationTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final String REST = "@RestController와 요청 매핑";
    private static final String DI = "의존성 주입 (DI)";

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
        jdbc.update("DELETE FROM users WHERE email LIKE '%@ax1ex.test'");
    }

    private long user(String name) {
        return userService.signup(
                new SignupRequest(name + "@ax1ex.test", "vibe1234", name, "JUNIOR"));
    }

    private long analysis(long userId) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, is_public, full_analysis, concept_status, quiz_status,"
                        + " created_at) VALUES (?, ?, 'ZIP', 'todo-app', 'todo-app', 'JUNIOR',"
                        + " 'DONE', 0, 1, 'EMPTY', 'READY', ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    private long file(long analysisId, String path, String layer, boolean selected, String body) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, ?, ?, ?, SHA2(?, 256))",
                analysisId,
                path,
                layer,
                selected,
                TestBlobs.put(jdbc, body));
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ? AND path = ?",
                Long.class,
                analysisId,
                path);
    }

    private long concept(String name) {
        return jdbc.queryForObject("SELECT id FROM concepts WHERE name = ?", Long.class, name);
    }

    /** 선별 컨트롤러 1개(이미 DI 개념 연결)와 선별 밖 컨트롤러 1개. 선별 밖 파일 2번 줄에 @RestController가 있다. */
    private long[] sample(long me) {
        long id = analysis(me);
        long selected =
                file(
                        id,
                        "be/web/TodoController.java",
                        "controller",
                        true,
                        "// " + nonce + "\npublic class TodoController {\n}\n");
        long outside =
                file(
                        id,
                        "be/web/TagController.java",
                        "controller",
                        false,
                        "// "
                                + nonce
                                + "\n@RestController\npublic class TagController {\n"
                                + "    void tags() {}\n}\n");
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id) VALUES (?, ?, ?)",
                id,
                concept(DI),
                selected);
        return new long[] {id, outside};
    }

    private void runNow(long analysisId) {
        mapper.insertRun(analysisId, FullRunService.initialPhases(), LocalDateTime.now(clock));
        job.run(analysisId, 1);
    }

    private void expandAnswer(String json) {
        doAnswer(inv -> new LlmResponse(json, "mock-model", 10, 5))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.CONCEPT_EXPAND));
    }

    private PhaseProgress phase(long analysisId, FullRunPhase phase) {
        return FullRunJson.phases(mapper.findRun(analysisId).orElseThrow().phases()).stream()
                .filter(p -> p.phase().equals(phase.name()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void AC28_근거_줄에_이름이_있는_제안만_EXPANDED로_연결하고_이름으로도_기존_카드를_찾는다() {
        long me = user("ac28");
        long[] s = sample(me);
        long rest = concept(REST);
        String validation = "Bean Validation (@Valid)";
        expandAnswer(
                """
                {"concepts":[
                 {"conceptId":%d,"name":"","fileNo":1,"line":2,"symbol":"RestController","contextNote":"요청을 받습니다"},
                 {"conceptId":null,"name":"%s","fileNo":1,"line":4,"symbol":"tags","contextNote":"이름으로 찾은 카드"},
                 {"conceptId":null,"name":"없는 개념 이름","fileNo":1,"line":3,"symbol":"TagController","contextNote":"버림"},
                 {"conceptId":%d,"name":"","fileNo":1,"line":3,"symbol":"Ghost","contextNote":"줄에 없는 이름이라 버림"},
                 {"conceptId":%d,"name":"","fileNo":1,"line":3,"symbol":"TagController","contextNote":"이미 연결돼 버림"}
                ]}
                """
                        .formatted(rest, validation, rest, concept(DI)));

        runNow(s[0]);

        List<Map<String, Object>> rows =
                jdbc.queryForList(
                        "SELECT concept_id, file_id, line_hint, origin FROM analysis_concepts"
                                + " WHERE analysis_id = ? AND origin = 'EXPANDED' ORDER BY"
                                + " line_hint",
                        s[0]);
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0))
                .containsEntry("concept_id", rest)
                .containsEntry("file_id", s[1])
                .containsEntry("line_hint", "L2");
        assertThat(rows.get(1)).containsEntry("concept_id", concept(validation));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT concept_status FROM analyses WHERE id = ?",
                                String.class,
                                s[0]))
                .isEqualTo("READY");
        assertThat(phase(s[0], FullRunPhase.EXPAND).status()).isIn("DONE", "PARTIAL");
    }

    @Test
    void AC29_보강_개념_문항을_개념당_2개까지_EXPANDED로_덧붙이고_기존_문항은_그대로다() throws Exception {
        long me = user("ac29");
        long[] s = sample(me);
        jdbc.update(
                "INSERT INTO quizzes (analysis_id, created_at) VALUES (?, ?)",
                s[0],
                LocalDateTime.now(KST).withNano(0));
        long quizId =
                jdbc.queryForObject(
                        "SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, s[0]);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation) VALUES (?, ?, '기존 문항', '[\"가\",\"나\",\"다\",\"라\"]',"
                        + " 0, '해설')",
                quizId,
                concept(DI));
        expandAnswer(
                """
                {"concepts":[{"conceptId":%d,"name":"","fileNo":1,"line":2,"symbol":"RestController","contextNote":"요청을 받습니다"}]}
                """
                        .formatted(concept(REST)));

        runNow(s[0]);

        List<Map<String, Object>> expanded =
                jdbc.queryForList(
                        "SELECT concept_id, evidence FROM quiz_questions WHERE quiz_id = ? AND"
                                + " origin = 'EXPANDED'",
                        quizId);
        assertThat(expanded).isNotEmpty().hasSizeLessThanOrEqualTo(2);
        assertThat(expanded)
                .allSatisfy(
                        q -> {
                            assertThat(q.get("concept_id")).isEqualTo(concept(REST));
                            assertThat(String.valueOf(q.get("evidence")))
                                    .contains("TagController.java");
                        });
        assertThat(
                        jdbc.queryForObject(
                                "SELECT question FROM quiz_questions WHERE quiz_id = ? ORDER BY id"
                                        + " LIMIT 1",
                                String.class,
                                quizId))
                .isEqualTo("기존 문항");
        assertThat(phase(s[0], FullRunPhase.EXPAND).status()).isEqualTo("DONE");

        mockMvc.perform(
                        get("/api/analyses/{id}/quiz", s[0])
                                .header(
                                        "Authorization",
                                        "Bearer " + tokenProvider.createAccessToken(me, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].origin").value("PIPELINE"))
                .andExpect(jsonPath("$.questions[*].origin").value(hasItem("EXPANDED")));
    }

    @Test
    void AC29_보강_문항_생성이_실패하면_PARTIAL이고_다시_채우기는_새_개념이_없어도_문항_0개_개념을_다시_채운다() {
        long me = user("ac29r");
        long[] s = sample(me);
        long rest = concept(REST);
        expandAnswer(
                """
                {"concepts":[{"conceptId":%d,"name":"","fileNo":1,"line":2,"symbol":"RestController","contextNote":"요청을 받습니다"}]}
                """
                        .formatted(rest));
        // 실제 공급자 실패처럼 BusinessException(LLM_503): generateMoreOrThrow가 올려 EXPAND가 PARTIAL이다
        doThrow(new BusinessException(ErrorCode.LLM_503))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QUIZ));

        runNow(s[0]);

        assertThat(expandedQuestions(s[0], rest)).isZero();
        assertThat(phase(s[0], FullRunPhase.EXPAND).status()).isEqualTo("PARTIAL");
        assertThat(mapper.findRun(s[0]).orElseThrow().status()).isEqualTo("PARTIAL");

        org.mockito.Mockito.reset(llmClient);
        expandAnswer("{\"concepts\":[]}");
        mapper.restartRun(s[0], FullRunService.initialPhases(), LocalDateTime.now(clock));
        job.run(s[0], 2);

        assertThat(expandedQuestions(s[0], rest)).isBetween(1, 2);
        assertThat(phase(s[0], FullRunPhase.EXPAND).status()).isEqualTo("DONE");
        assertThat(mapper.findRun(s[0]).orElseThrow().status()).isEqualTo("DONE");

        // 문항이 생긴 개념은 다음 실행에서 다시 만들지 않는다 (개념당 최대 2개)
        int filled = expandedQuestions(s[0], rest);
        org.mockito.Mockito.clearInvocations(llmClient);
        mapper.restartRun(s[0], FullRunService.initialPhases(), LocalDateTime.now(clock));
        job.run(s[0], 3);
        assertThat(expandedQuestions(s[0], rest)).isEqualTo(filled);
        verify(llmClient, never()).complete(argThat(r -> r != null && r.stage() == LlmStage.QUIZ));
    }

    @Test
    void AC29_다시_채우기는_숨긴_카드_숨긴_연결_숨긴_문항이라도_문항이_있는_개념은_다시_채우지_않는다() {
        long me = user("ac29h");
        long[] s = sample(me);
        List<Long> ids = otherConcepts(4);
        long open = ids.get(0);
        long hiddenLink = ids.get(1);
        long hiddenQuestion = ids.get(2);
        long hiddenCard = ids.get(3);
        ids.forEach(id -> expandedLink(s[0], id, s[1]));
        jdbc.update(
                "UPDATE analysis_concepts SET hidden_at = NOW() WHERE analysis_id = ? AND"
                        + " concept_id = ?",
                s[0],
                hiddenLink);
        jdbc.update(
                "INSERT INTO quizzes (analysis_id, created_at) VALUES (?, ?)",
                s[0],
                LocalDateTime.now(KST).withNano(0));
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation, origin, hidden_at) SELECT id, ?, '숨긴 보강 문항',"
                        + " '[\"가\",\"나\",\"다\",\"라\"]', 0, '해설', 'EXPANDED', NOW()"
                        + " FROM quizzes WHERE analysis_id = ?",
                hiddenQuestion,
                s[0]);
        String status =
                jdbc.queryForObject(
                        "SELECT status FROM concepts WHERE id = ?", String.class, hiddenCard);
        jdbc.update("UPDATE concepts SET status = 'HIDDEN' WHERE id = ?", hiddenCard);
        try {
            assertThat(mapper.findExpandedWithoutQuestions(s[0]))
                    .extracting(l -> l.conceptId())
                    .containsExactly(open);
        } finally {
            jdbc.update("UPDATE concepts SET status = ? WHERE id = ?", status, hiddenCard);
        }
    }

    @Test
    void AC29_다시_채울_개념이_max_concepts보다_많으면_그만큼만_보내고_PARTIAL로_남긴다() {
        long me = user("ac29m");
        long[] s = sample(me);
        List<Long> ids = otherConcepts(9);
        ids.forEach(id -> expandedLink(s[0], id, s[1]));
        expandAnswer("{\"concepts\":[]}");
        List<String> quizPrompts = new java.util.concurrent.CopyOnWriteArrayList<>();
        doAnswer(
                        inv -> {
                            quizPrompts.add(
                                    inv.<com.vibenote.llm.LlmRequest>getArgument(0).prompt());
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QUIZ));

        runNow(s[0]);

        assertThat(quizPrompts).hasSize(1);
        String last = name(ids.get(8));
        assertThat(quizPrompts.get(0)).contains(name(ids.get(0))).doesNotContain(last);
        PhaseProgress expand = phase(s[0], FullRunPhase.EXPAND);
        assertThat(expand.status()).isEqualTo("PARTIAL");
        assertThat(expand.failed()).isEqualTo(1);
    }

    @Test
    void AC29_보강_문항에서_예산이_다되면_PARTIAL_LLM_BUDGET이다() {
        long me = user("ac29b");
        long[] s = sample(me);
        expandAnswer(
                """
                {"concepts":[{"conceptId":%d,"name":"","fileNo":1,"line":2,"symbol":"RestController","contextNote":"요청을 받습니다"}]}
                """
                        .formatted(concept(REST)));
        java.util.concurrent.atomic.AtomicBoolean out =
                new java.util.concurrent.atomic.AtomicBoolean();
        given(llmBudget.available()).willAnswer(inv -> !out.get());
        doAnswer(
                        inv -> {
                            out.set(true);
                            throw new BusinessException(ErrorCode.LLM_503);
                        })
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QUIZ));

        runNow(s[0]);

        FullRunRow run = mapper.findRun(s[0]).orElseThrow();
        assertThat(run.status()).isEqualTo("PARTIAL");
        assertThat(run.errorCode()).isEqualTo("LLM_BUDGET");
        assertThat(phase(s[0], FullRunPhase.EXPAND).status()).isEqualTo("PARTIAL");
        assertThat(expandedQuestions(s[0], concept(REST))).isZero();
    }

    /** REST·DI가 아닌 숨기지 않은 카드 n개 (id 순). */
    private List<Long> otherConcepts(int n) {
        return jdbc.queryForList(
                "SELECT id FROM concepts WHERE status <> 'HIDDEN' AND name NOT IN (?, ?) ORDER BY"
                        + " id LIMIT ?",
                Long.class,
                REST,
                DI,
                n);
    }

    private String name(long conceptId) {
        return jdbc.queryForObject(
                "SELECT name FROM concepts WHERE id = ?", String.class, conceptId);
    }

    private void expandedLink(long analysisId, long conceptId, long fileId) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint,"
                        + " origin) VALUES (?, ?, ?, 'L2', 'EXPANDED')",
                analysisId,
                conceptId,
                fileId);
    }

    private int expandedQuestions(long analysisId, long conceptId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM quiz_questions q JOIN quizzes z ON z.id = q.quiz_id"
                        + " WHERE z.analysis_id = ? AND q.concept_id = ? AND q.origin = 'EXPANDED'",
                Integer.class,
                analysisId,
                conceptId);
    }

    @Test
    void AC28_mock만으로도_보강이_돌고_실패하지_않는다() {
        long me = user("ac28m");
        long[] s = sample(me);

        runNow(s[0]);

        assertThat(phase(s[0], FullRunPhase.EXPAND).status()).isIn("DONE", "PARTIAL");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_concepts WHERE analysis_id = ? AND"
                                        + " origin = 'EXPANDED'",
                                Integer.class,
                                s[0]))
                .isEqualTo(1);
    }
}
