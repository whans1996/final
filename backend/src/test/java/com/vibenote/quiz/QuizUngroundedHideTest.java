package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.quiz.domain.QuestionType;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-1d AC44: 근거 줄이 없는 AI 문항은 확인 문제·퀴즈에 보이지 않는다 (docs/specs/FR-1-flow-redesign.md 2.4절·10절). 저장할 때
 * 숨김 ({@code hidden_at})으로 두어 퀴즈·제출 전체 집합·여정·팀 집계가 같은 "보이는 문항"을 쓴다. 퀴즈 문항이 모두 근거 없으면 숨기지 않는다.
 */
class QuizUngroundedHideTest extends QuizTestSupport {

    @Autowired QuizSaveService quizSaveService;

    private static GeneratedQuestion grounded(String q) {
        return new GeneratedQuestion(
                null,
                q,
                List.of("가", "나", "다", "라"),
                0,
                "해설",
                QuestionType.MCQ,
                null,
                new QuizEvidence("src/A.java", "todoService.add(request);"));
    }

    private static GeneratedQuestion ungrounded(String q) {
        return new GeneratedQuestion(null, q, List.of("가", "나", "다", "라"), 0, "해설");
    }

    private static GeneratedQuestion predictNext(String q) {
        return new GeneratedQuestion(
                null, q, List.of("가", "나", "다", "라"), 0, "해설", QuestionType.PREDICT_NEXT, "code");
    }

    /** QUIZ 단계에 있는 분석 (저장 경로가 진행 중일 때만 쓴다). */
    private long quizStageAnalysis(long userId) {
        long id = insertAnalysis(userId, false);
        jdbc.update("UPDATE analyses SET status = 'QUIZ' WHERE id = ?", id);
        return id;
    }

    /** 그 문항의 숨긴 시각 (보이면 null). */
    private LocalDateTime hiddenAt(long analysisId, String question) {
        return jdbc.queryForObject(
                "SELECT q.hidden_at FROM quiz_questions q JOIN quizzes z ON z.id = q.quiz_id"
                        + " WHERE z.analysis_id = ? AND q.question = ?",
                LocalDateTime.class,
                analysisId,
                question);
    }

    private boolean hidden(long analysisId, String question) {
        return jdbc.queryForObject(
                "SELECT q.hidden_at IS NOT NULL FROM quiz_questions q JOIN quizzes z ON z.id ="
                        + " q.quiz_id WHERE z.analysis_id = ? AND q.question = ?",
                Boolean.class,
                analysisId,
                question);
    }

    private long quizOf(long analysisId) {
        return jdbc.queryForObject(
                "SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, analysisId);
    }

    private ResultActions getQuiz(long userId, long analysisId) throws Exception {
        return mockMvc.perform(
                get("/api/analyses/{id}/quiz", analysisId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private long flowUnit(long analysisId) {
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, steps,"
                        + " grounded, created_at) VALUES (?, 1, 'POST', '/api/todos', '할 일 추가',"
                        + " JSON_ARRAY(), TRUE, ?)",
                analysisId,
                FIXED_NOW);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    // ── 저장 경로 ──

    @Test
    void AC44_분석_퀴즈를_저장할_때_근거_없는_문항만_지금_시각으로_숨긴다() {
        long u = createUser("ac44s");
        long a = quizStageAnalysis(u);

        quizSaveService.save(a, List.of(grounded("근거1"), ungrounded("없음1"), grounded("근거2")));

        assertThat(hidden(a, "근거1")).isFalse();
        assertThat(hidden(a, "근거2")).isFalse();
        assertThat(hidden(a, "없음1")).isTrue();
        assertThat(hiddenAt(a, "없음1")).isEqualTo(FIXED_NOW);
    }

    @Test
    void AC44_퀴즈_문항이_모두_근거_없으면_숨기지_않는다() {
        long u = createUser("ac44n");
        long a = quizStageAnalysis(u);

        quizSaveService.save(a, List.of(ungrounded("없음1"), ungrounded("없음2")));

        assertThat(hidden(a, "없음1")).isFalse();
        assertThat(hidden(a, "없음2")).isFalse();
    }

    @Test
    void AC44_흐름_확인_문항과_예측_문항은_숨기지_않고_덧붙인_근거_없는_보강_문항은_숨긴다() {
        long u = createUser("ac44f");
        long a = insertAnalysis(u, false);
        long unit = flowUnit(a);
        // 처음 퀴즈(근거 있음) + 주인이 되살린 옛 근거 없는 문항
        quizSaveService.appendExpanded(a, List.of(grounded("근거1")));
        long quiz = quizOf(a);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index) VALUES (?,"
                        + " '되살림', JSON_ARRAY('가','나','다','라'), 0)",
                quiz);

        assertThat(
                        quizSaveService.appendFlow(
                                a,
                                List.of(
                                        new FlowQuizQuestion(unit, 1, ungrounded("흐름1")),
                                        new FlowQuizQuestion(unit, 2, predictNext("예측1")))))
                .isTrue();
        quizSaveService.appendExpanded(a, List.of(ungrounded("보강없음"), grounded("보강근거")));

        assertThat(hidden(a, "흐름1")).isFalse();
        assertThat(hidden(a, "예측1")).isFalse();
        assertThat(hidden(a, "보강근거")).isFalse();
        assertThat(hidden(a, "보강없음")).isTrue();
        // 저장 때만 판정한다: 그전에 있던(주인이 되살린) 문항은 다시 숨기지 않는다
        assertThat(hidden(a, "되살림")).isFalse();
    }

    @Test
    void AC44_더_만들기로_덧붙인_근거_없는_문항도_숨긴다() {
        long u = createUser("ac44m");
        long a = quizStageAnalysis(u);
        quizSaveService.save(a, List.of(grounded("근거1")));
        jdbc.update(
                "UPDATE analyses SET status = 'DONE', quiz_status = 'GENERATING' WHERE id = ?", a);

        quizSaveService.saveMore(a, quizOf(a), List.of(ungrounded("더없음"), grounded("더근거")), null);

        assertThat(hidden(a, "더없음")).isTrue();
        assertThat(hidden(a, "더근거")).isFalse();
    }

    // ── 풀이·팀 ──

    @Test
    void AC44_숨긴_뒤_남은_문항을_모두_풀면_partial이_아닌_전체_풀이다() throws Exception {
        long u = createUser("ac44p");
        long a = quizStageAnalysis(u);
        quizSaveService.save(a, List.of(grounded("근거1"), ungrounded("없음1"), grounded("근거2")));
        jdbc.update("UPDATE analyses SET status = 'DONE' WHERE id = ?", a);
        long quiz = quizOf(a);
        List<Long> visible =
                jdbc.queryForList(
                        "SELECT id FROM quiz_questions WHERE quiz_id = ? AND hidden_at IS NULL"
                                + " ORDER BY id",
                        Long.class,
                        quiz);

        getQuiz(u, a)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(2)))
                .andExpect(jsonPath("$.hiddenQuestions", hasSize(1)));
        mockMvc.perform(
                        post("/api/quizzes/{quizId}/attempts", quiz)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        ("{\"answers\": [{\"questionId\": %d, \"selectedIndex\":"
                                             + " 0}, {\"questionId\": %d, \"selectedIndex\": 0}]}")
                                                .formatted(visible.get(0), visible.get(1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(2));

        assertThat(count("quiz_attempts", "quiz_id = ? AND user_id = ? AND NOT partial", quiz, u))
                .isEqualTo(1);
        getQuiz(u, a).andExpect(jsonPath("$.lastAttempt.score").value(2));
    }

    @Test
    void AC44_퀴즈만_공유받은_팀원도_근거_있는_문항을_받는다() throws Exception {
        long u = createUser("ac44tu");
        long w = createUser("ac44tw");
        long team = insertTeam(u);
        addMember(team, w, "MEMBER");
        long a = quizStageAnalysis(u);
        quizSaveService.save(a, List.of(grounded("근거1"), ungrounded("없음1"), grounded("근거2")));
        jdbc.update("UPDATE analyses SET status = 'DONE' WHERE id = ?", a);
        share(team, a);

        // 팀원은 분석을 열 수 없어 근거 위치는 null이지만 문항은 보인다
        getQuiz(w, a)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(2)))
                .andExpect(jsonPath("$.questions[0].question").value("근거1"))
                .andExpect(jsonPath("$.questions[0].evidence").value(nullValue()))
                .andExpect(jsonPath("$.questions[1].question").value("근거2"))
                .andExpect(jsonPath("$.hiddenQuestions", hasSize(0)));
    }

    // ── 기존 데이터 (V79) ──

    @Test
    void AC44_V79는_근거_있는_보이는_문항이_있는_퀴즈의_근거_없는_문항만_숨긴다() {
        long u = createUser("ac44v");
        long mixed = insertAnalysis(u, false);
        long unit = flowUnit(mixed);
        long q1 = insertQuiz(mixed);
        long allBare = insertAnalysis(u, false);
        long q2 = insertQuiz(allBare);
        long ownerHid = insertAnalysis(u, false);
        long q3 = insertQuiz(ownerHid);
        String ins =
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index, type,"
                        + " evidence, flow_unit_id, step_order, hidden_at) VALUES (?, ?,"
                        + " JSON_ARRAY('가','나','다','라'), 0, ?, ?, ?, ?, ?)";
        String ev = "{\"path\":\"src/A.java\",\"quote\":\"todoService.add(request);\"}";
        jdbc.update(ins, q1, "v근거", "MCQ", ev, null, null, null);
        jdbc.update(ins, q1, "v없음", "MCQ", null, null, null, null);
        jdbc.update(ins, q1, "v예측", "PREDICT_NEXT", null, unit, null, null);
        jdbc.update(ins, q1, "v흐름단계", "MCQ", null, unit, 2, null);
        jdbc.update(ins, q1, "v흐름없음", "MCQ", null, unit, null, null);
        jdbc.update(ins, q2, "v전부없음1", "MCQ", null, null, null, null);
        jdbc.update(ins, q2, "v전부없음2", "OX", null, null, null, null);
        // 근거 있는 문항을 주인이 숨겼으면 보이는 근거 문항이 없어 건드리지 않는다 (퀴즈가 비지 않게)
        jdbc.update(ins, q3, "v숨긴근거", "MCQ", ev, null, null, FIXED_NOW);
        jdbc.update(ins, q3, "v남은없음", "MCQ", null, null, null, null);

        for (String sql : v79Statements()) {
            jdbc.update(sql);
        }

        assertThat(hidden(mixed, "v근거")).isFalse();
        assertThat(hidden(mixed, "v없음")).isTrue();
        assertThat(hidden(mixed, "v예측")).isFalse();
        assertThat(hidden(mixed, "v흐름단계")).isFalse();
        assertThat(hidden(mixed, "v흐름없음")).isTrue();
        assertThat(hidden(allBare, "v전부없음1")).isFalse();
        assertThat(hidden(allBare, "v전부없음2")).isFalse();
        assertThat(hidden(ownerHid, "v남은없음")).isFalse();
        // 이미 숨긴 시각은 그대로
        assertThat(hiddenAt(ownerHid, "v숨긴근거")).isEqualTo(FIXED_NOW);
    }

    private static List<String> v79Statements() {
        try (InputStream in =
                QuizUngroundedHideTest.class.getResourceAsStream(
                        "/db/migration/V79__fr1d_hide_ungrounded_questions.sql")) {
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return java.util.Arrays.stream(text.replaceAll("(?m)^--.*$", "").split(";"))
                    .map(String::strip)
                    .filter(sql -> sql.startsWith("UPDATE"))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
