package com.vibenote.concept;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/**
 * WP-13a G4 학습 상태 배지·필터 (AC1~AC3)와 I8 내 카드 목록 (AC8). 회원 U의 카드 A~E와 다른 회원 V의 기록을 SQL로 준비하고, 고유 토큰
 * {@code zls13}을 keyword로 걸어 시드 카드와 섞이지 않게 본다.
 */
@Transactional
class ConceptLearningStatusTest extends IntegrationTestBase {

    private static final String TOKEN = "zls13";
    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 6, 9, 0);

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired UserService userService;

    long u;
    long v;
    long cardA; // 오답 있음 + 복습 TODO → WRONG
    long cardB; // 복습 TODO만 → PLANNED
    long cardC; // 퀴즈 정답 → LEARNED
    long cardD; // 퀴즈 필요·복습 완료·미통과 → READ
    long cardE; // U 기록 없음 (V는 오답) → null
    long cardF; // U가 찜만 → null, 내 카드
    long cardG; // U가 메모만 → null, 내 카드

    @BeforeEach
    void setUp() {
        u = createUser("ls13u");
        v = createUser("ls13v");
        cardA = insertConcept(TOKEN + " A");
        cardB = insertConcept(TOKEN + " B");
        cardC = insertConcept(TOKEN + " C");
        cardD = insertConcept(TOKEN + " D");
        cardE = insertConcept(TOKEN + " E");
        cardF = insertConcept(TOKEN + " F");
        cardG = insertConcept(TOKEN + " G");

        long quizU = insertQuiz(insertAnalysis(u));
        long qA = insertQuestion(quizU, cardA);
        long qC = insertQuestion(quizU, cardC);
        insertQuestion(quizU, cardD); // 풀지 않은 문항 → 퀴즈 필요
        insertAttempt(quizU, u, qA, false);
        insertAttempt(quizU, u, qC, true);
        insertPlan(u, cardA, "TODO");
        insertPlan(u, cardB, "TODO");
        insertPlan(u, cardD, "DONE");

        long quizV = insertQuiz(insertAnalysis(v));
        long qE = insertQuestion(quizV, cardE);
        insertAttempt(quizV, v, qE, false);
        insertPlan(v, cardF, "TODO");

        jdbc.update("INSERT INTO concept_wishes (user_id, concept_id) VALUES (?, ?)", u, cardF);
        jdbc.update(
                "INSERT INTO concept_notes (user_id, concept_id, content, created_at, updated_at)"
                        + " VALUES (?, ?, '메모', ?, ?)",
                u,
                cardG,
                T,
                T);
        // V의 메모·찜은 U의 내 카드에 섞이지 않는다
        jdbc.update("INSERT INTO concept_wishes (user_id, concept_id) VALUES (?, ?)", v, cardE);
    }

    // ── AC1 ──

    @Test
    void AC1_회원이면_목록_카드마다_학습_상태를_준다() throws Exception {
        Map<Long, JsonNode> items = list(u, "");

        assertThat(statusOf(items, cardA)).isEqualTo("WRONG");
        assertThat(statusOf(items, cardB)).isEqualTo("PLANNED");
        assertThat(statusOf(items, cardC)).isEqualTo("LEARNED");
        assertThat(statusOf(items, cardD)).isEqualTo("READ");
        assertThat(statusOf(items, cardE)).isNull();
        assertThat(statusOf(items, cardF)).isNull();
        assertThat(statusOf(items, cardG)).isNull();
    }

    @Test
    void AC1_남의_기록은_섞이지_않는다() throws Exception {
        Map<Long, JsonNode> items = list(v, "");

        assertThat(statusOf(items, cardE)).isEqualTo("WRONG");
        assertThat(statusOf(items, cardF)).isEqualTo("PLANNED");
        assertThat(statusOf(items, cardA)).isNull();
        assertThat(statusOf(items, cardC)).isNull();
    }

    @Test
    void AC1_비회원이면_모든_카드가_null이다() throws Exception {
        Map<Long, JsonNode> items = list(null, "");

        assertThat(items).hasSize(7);
        items.values().forEach(item -> assertThat(item.get("learningStatus").isNull()).isTrue());
    }

    // ── AC2 ──

    @Test
    void AC2_status로_그_상태인_카드만_받고_total도_거른_결과다() throws Exception {
        assertThat(list(u, "&status=WRONG").keySet()).containsExactly(cardA);
        assertThat(list(u, "&status=PLANNED").keySet()).containsExactly(cardB);
        assertThat(list(u, "&status=LEARNED").keySet()).containsExactly(cardC);
        assertThat(list(u, "&status=READ").keySet()).containsExactly(cardD);
        assertThat(list(u, "&status=NONE").keySet()).containsExactlyInAnyOrder(cardE, cardF, cardG);

        mockMvc.perform(
                        auth(get("/api/concepts"), u)
                                .param("keyword", TOKEN)
                                .param("status", "NONE")
                                .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void AC2_status는_다른_조건과_AND로_걸린다() throws Exception {
        jdbc.update("UPDATE concepts SET difficulty = 'SENIOR' WHERE id = ?", cardE);

        assertThat(list(u, "&status=NONE&difficulty=SENIOR").keySet()).containsExactly(cardE);
        assertThat(list(u, "&status=WRONG&difficulty=SENIOR")).isEmpty();
    }

    @Test
    void AC2_허용_밖_status는_400() throws Exception {
        mockMvc.perform(auth(get("/api/concepts"), u).param("status", "DONE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.status").exists());
    }

    @Test
    void AC2_비회원이_status를_보내면_무시한다() throws Exception {
        assertThat(list(null, "&status=WRONG")).hasSize(7);
    }

    // ── AC3 ──

    @Test
    void AC3_상세의_learningStatus가_목록과_같은_규칙이다() throws Exception {
        detail(u, cardA).andExpect(jsonPath("$.learningStatus").value("WRONG"));
        detail(u, cardB).andExpect(jsonPath("$.learningStatus").value("PLANNED"));
        detail(u, cardC).andExpect(jsonPath("$.learningStatus").value("LEARNED"));
        detail(u, cardD).andExpect(jsonPath("$.learningStatus").value("READ"));
        detail(u, cardE).andExpect(jsonPath("$.learningStatus").isEmpty());
        detail(null, cardA).andExpect(jsonPath("$.learningStatus").isEmpty());
    }

    // ── TR-1 AC3 (퀴즈 문항이 없는 카드는 마지막 복습 평가가 "다시"면 학습함이 아니다) ──

    @Test
    void TR1_AC3_퀴즈_없는_카드의_마지막_복습이_다시면_학습함이_아니다() throws Exception {
        long again = insertConcept(TOKEN + " H");
        insertGradedPlan(u, again, "AGAIN", T);

        assertThat(statusOf(list(u, ""), again)).isNotEqualTo("LEARNED");
        detail(u, again)
                .andExpect(
                        jsonPath("$.learningStatus").value(org.hamcrest.Matchers.not("LEARNED")));
    }

    @Test
    void TR1_AC3_다시_뒤에_더_나은_평가를_하면_학습함이_된다() throws Exception {
        long recovered = insertConcept(TOKEN + " I");
        insertGradedPlan(u, recovered, "AGAIN", T);
        insertGradedPlan(u, recovered, "GOOD", T.plusDays(1));

        assertThat(statusOf(list(u, ""), recovered)).isEqualTo("LEARNED");
    }

    @Test
    void TR1_AC3_알았음_뒤에_다시를_누르면_학습함에서_빠진다() throws Exception {
        long relapsed = insertConcept(TOKEN + " J");
        insertGradedPlan(u, relapsed, "GOOD", T);
        insertGradedPlan(u, relapsed, "AGAIN", T.plusDays(1));

        assertThat(statusOf(list(u, ""), relapsed)).isNotEqualTo("LEARNED");
    }

    // ── AC8 ──

    @Test
    void AC8_scope_MINE이면_찜_메모_학습_상태가_있는_카드만_온다() throws Exception {
        assertThat(list(u, "&scope=MINE").keySet())
                .containsExactlyInAnyOrder(cardA, cardB, cardC, cardD, cardF, cardG);
        assertThat(list(u, "&scope=MINE&status=NONE").keySet())
                .containsExactlyInAnyOrder(cardF, cardG);
        assertThat(list(u, "&scope=ALL")).hasSize(7);
    }

    @Test
    void AC8_회원이면_wished와_hasNote를_비회원이면_null을_준다() throws Exception {
        Map<Long, JsonNode> mine = list(u, "");
        assertThat(mine.get(cardF).get("wished").asBoolean()).isTrue();
        assertThat(mine.get(cardF).get("hasNote").asBoolean()).isFalse();
        assertThat(mine.get(cardG).get("wished").asBoolean()).isFalse();
        assertThat(mine.get(cardG).get("hasNote").asBoolean()).isTrue();
        assertThat(mine.get(cardE).get("wished").isBoolean()).isTrue();
        assertThat(mine.get(cardE).get("wished").asBoolean()).isFalse();

        Map<Long, JsonNode> guest = list(null, "&scope=MINE");
        assertThat(guest).hasSize(7);
        assertThat(guest.get(cardF).get("wished").isNull()).isTrue();
        assertThat(guest.get(cardF).get("hasNote").isNull()).isTrue();
    }

    @Test
    void AC8_허용_밖_scope는_400() throws Exception {
        mockMvc.perform(auth(get("/api/concepts"), u).param("scope", "OTHERS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.scope").exists());
    }

    // ── 준비 ──

    private Map<Long, JsonNode> list(Long userId, String extraQuery) throws Exception {
        MockHttpServletRequestBuilder request =
                get("/api/concepts?keyword=" + TOKEN + "&size=50" + extraQuery);
        String body =
                mockMvc.perform(userId == null ? request : auth(request, userId))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        Map<Long, JsonNode> byId = new LinkedHashMap<>();
        objectMapper.readTree(body).get("items").forEach(n -> byId.put(n.get("id").asLong(), n));
        return byId;
    }

    private static String statusOf(Map<Long, JsonNode> items, long id) {
        JsonNode value = items.get(id).get("learningStatus");
        return value.isNull() ? null : value.asString();
    }

    private org.springframework.test.web.servlet.ResultActions detail(Long userId, long id)
            throws Exception {
        MockHttpServletRequestBuilder request = get("/api/concepts/{id}", id);
        return mockMvc.perform(userId == null ? request : auth(request, userId))
                .andExpect(status().isOk());
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, long userId) {
        return request.header(
                "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
    }

    private long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp13a.test", "vibe1234", name, "JUNIOR"));
    }

    private long insertConcept(String name) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'cs', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                name);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertAnalysis(long userId) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at) VALUES (?, ?, 'ZIP', 'p', 'p',"
                        + " 'JUNIOR', 'DONE', 100, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                T.minusHours(1));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertQuiz(long analysisId) {
        jdbc.update(
                "INSERT INTO quizzes (analysis_id, created_at) VALUES (?, ?)",
                analysisId,
                T.minusHours(1));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertQuestion(long quizId, long conceptId) {
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation) VALUES (?, ?, '질문', '[\"a\", \"b\", \"c\", \"d\"]', 0,"
                        + " '해설')",
                quizId,
                conceptId);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void insertAttempt(long quizId, long userId, long questionId, boolean correct) {
        jdbc.update(
                "INSERT INTO quiz_attempts (quiz_id, user_id, score, total, created_at) VALUES (?,"
                        + " ?, ?, 1, ?)",
                quizId,
                userId,
                correct ? 1 : 0,
                T);
        long attemptId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO quiz_answers (attempt_id, question_id, selected_index, is_correct)"
                        + " VALUES (?, ?, ?, ?)",
                attemptId,
                questionId,
                correct ? 0 : 1,
                correct);
    }

    private void insertPlan(long userId, long conceptId, String planStatus) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, '2026-12-07', ?, 'MANUAL', ?, ?)",
                userId,
                conceptId,
                planStatus,
                "DONE".equals(planStatus) ? T : null,
                "DONE".equals(planStatus) ? "CHECK" : null);
    }

    private void insertGradedPlan(long userId, long conceptId, String grade, LocalDateTime doneAt) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via, grade) VALUES (?, ?, ?, 'DONE', 'MANUAL', ?, 'CHECK', ?)",
                userId,
                conceptId,
                doneAt.toLocalDate(),
                doneAt,
                grade);
    }
}
