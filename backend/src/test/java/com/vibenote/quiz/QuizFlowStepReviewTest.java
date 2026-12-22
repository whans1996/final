package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * TR-1 AC6: 흐름 확인 문항(개념 없음)을 틀리면 그 단계 파일에 연결된 카드가 복습에 들어간다 (docs/specs/TR-1-trust-fixes.md). 맞힌 답은
 * 카드에 영향을 주지 않는다.
 */
class QuizFlowStepReviewTest extends QuizTestSupport {

    /** 2단계(10~20줄)가 {@code fileId}인 흐름의 확인 문항 하나 (정답 0). */
    private long flowQuestion(long analysisId, long quizId, long fileId) {
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, steps,"
                    + " grounded, created_at) VALUES (?, 1, 'POST', '/api/todos', '할 일 추가',"
                    + " JSON_ARRAY(JSON_OBJECT('order', 1, 'fileId', 0), JSON_OBJECT('order', 2,"
                    + " 'fileId', ?, 'startLine', 10, 'endLine', 20)), TRUE, ?)",
                analysisId,
                fileId,
                FIXED_NOW);
        long unit = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index, origin,"
                        + " flow_unit_id, step_order) VALUES (?, '흐름 문항',"
                        + " JSON_ARRAY('가','나','다','라'), 0, 'FLOW', ?, 2)",
                quizId,
                unit);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertFile(long analysisId, String path) {
        jdbc.update(
                "INSERT IGNORE INTO file_blobs (hash, content) VALUES (SHA2('a', 256),"
                        + " 'class A {}')");
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, ?, 'service', SHA2('a', 256), TRUE)",
                analysisId,
                path);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void link(long analysisId, long conceptId, long fileId, String lineHint) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint) VALUES"
                        + " (?, ?, ?, ?)",
                analysisId,
                conceptId,
                fileId,
                lineHint);
    }

    private ResultActions submit(long userId, long quizId, long questionId, int selected)
            throws Exception {
        return mockMvc.perform(
                post("/api/quizzes/{id}/attempts", quizId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"answers\":[{\"questionId\":%d,\"selectedIndex\":%d}]}"
                                        .formatted(questionId, selected)));
    }

    @Test
    void TR1_AC6_틀리면_단계_줄과_겹치는_카드_하나가_내일_복습에_들어간다() throws Exception {
        long u = createUser("tr1a");
        long a = insertAnalysis(u, false);
        long file = insertFile(a, "src/TodoService.java");
        long far = insertConcept("f14-test-tr1a-far", "PUBLISHED");
        long near = insertConcept("f14-test-tr1a-near", "PUBLISHED");
        link(a, far, file, "L40-L50");
        link(a, near, file, "L18-L25");
        long quiz = insertQuiz(a);
        long q = flowQuestion(a, quiz, file);

        submit(u, quiz, q, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].concept.id").value(near))
                .andExpect(jsonPath("$.results[0].review.action").value("ADDED"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-20"))
                .andExpect(jsonPath("$.reviewAdded[0].conceptId").value(near));

        assertThat(count("review_plans", "user_id = ? AND concept_id = ?", u, near)).isEqualTo(1);
        assertThat(count("review_plans", "user_id = ? AND concept_id = ?", u, far)).isZero();

        // 지난 풀이를 다시 열어도 같은 카드가 보인다
        long attempt =
                jdbc.queryForObject(
                        "SELECT id FROM quiz_attempts WHERE quiz_id = ?", Long.class, quiz);
        mockMvc.perform(
                        get("/api/quizzes/{id}/attempts/{attempt}", quiz, attempt)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].concept.id").value(near));
    }

    @Test
    void TR1_AC6_줄이_겹치는_카드가_없으면_그_파일의_첫_카드를_넣고_숨긴_연결은_쓰지_않는다() throws Exception {
        long u = createUser("tr1b");
        long a = insertAnalysis(u, false);
        long file = insertFile(a, "src/TodoService.java");
        long hidden = insertConcept("f14-test-tr1b-hidden", "PUBLISHED");
        long first = insertConcept("f14-test-tr1b-first", "PUBLISHED");
        long second = insertConcept("f14-test-tr1b-second", "PUBLISHED");
        link(a, hidden, file, "L10-L20");
        jdbc.update("UPDATE analysis_concepts SET hidden_at = NOW() WHERE concept_id = ?", hidden);
        link(a, first, file, null);
        link(a, second, file, "L40-L50");
        long quiz = insertQuiz(a);
        long q = flowQuestion(a, quiz, file);

        submit(u, quiz, q, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].concept.id").value(first));
        assertThat(count("review_plans", "user_id = ?", u)).isEqualTo(1);
    }

    @Test
    void TR1_AC6_연결된_카드가_없으면_지금처럼_넘어간다() throws Exception {
        long u = createUser("tr1c");
        long a = insertAnalysis(u, false);
        long file = insertFile(a, "src/TodoService.java");
        long other = insertFile(a, "src/Other.java");
        link(a, insertConcept("f14-test-tr1c-other", "PUBLISHED"), other, "L10-L20");
        long quiz = insertQuiz(a);
        long q = flowQuestion(a, quiz, file);

        submit(u, quiz, q, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].correct").value(false))
                .andExpect(jsonPath("$.results[0].concept").value(nullValue()));
        assertThat(count("review_plans", "user_id = ?", u)).isZero();
    }

    @Test
    void TR1_AC6_맞히면_카드의_복습도_학습함도_바꾸지_않는다() throws Exception {
        long u = createUser("tr1d");
        long a = insertAnalysis(u, false);
        long file = insertFile(a, "src/TodoService.java");
        long c = insertConcept("f14-test-tr1d", "PUBLISHED");
        link(a, c, file, "L10-L20");
        long quiz = insertQuiz(a);
        long q = flowQuestion(a, quiz, file);

        submit(u, quiz, q, 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].correct").value(true))
                .andExpect(jsonPath("$.results[0].concept").value(nullValue()))
                .andExpect(jsonPath("$.results[0].review").value(nullValue()));
        assertThat(count("review_plans", "user_id = ?", u)).isZero();
    }

    @Test
    void TR1_AC6_흐름_문항을_틀린_날_그_카드의_문항을_맞혀도_내일_복습이_남는다() throws Exception {
        long u = createUser("tr1e");
        long a = insertAnalysis(u, false);
        long file = insertFile(a, "src/TodoService.java");
        long concept = insertConcept("f14-test-tr1e", "PUBLISHED");
        link(a, concept, file, "L10-L20");
        long flowQuiz = insertQuiz(a);
        submit(u, flowQuiz, flowQuestion(a, flowQuiz, file), 1).andExpect(status().isCreated());

        long quiz = insertQuiz(insertAnalysis(u, false));
        long q = insertQuestions(quiz, new int[] {0}, concept).get(0);
        submit(u, quiz, q, 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("RECHECK"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-20"));

        assertThat(
                        count(
                                "review_plans",
                                "user_id = ? AND concept_id = ? AND status = 'TODO'",
                                u,
                                concept))
                .isEqualTo(1);
    }

    @Test
    void TR1_AC6_공개_전_카드보다_공개_카드를_먼저_고른다() throws Exception {
        long u = createUser("tr1f");
        long a = insertAnalysis(u, false);
        long file = insertFile(a, "src/TodoService.java");
        long draft = insertConcept("f14-test-tr1f-draft", "DRAFT");
        long open = insertConcept("f14-test-tr1f-open", "PUBLISHED");
        link(a, draft, file, "L10-L20");
        link(a, open, file, "L40-L50");
        long quiz = insertQuiz(a);

        submit(u, quiz, flowQuestion(a, quiz, file), 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewAdded[0].conceptId").value(open));
    }
}
