package com.vibenote.quiz;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** WP-7 AC18: OX·CODE_BLANK 문항의 조회·채점 (docs/specs/WP-7-learning-loop.md 2.3, G11). */
class QuizQuestionTypeTest extends QuizTestSupport {

    private long question(long quizId, String type, String choices, int answer, String code) {
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index, explanation,"
                        + " type, code) VALUES (?, '질문', ?, ?, '해설', ?, ?)",
                quizId,
                choices,
                answer,
                type,
                code);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private ResultActions submit(long userId, long quizId, String answers) throws Exception {
        return mockMvc.perform(
                post("/api/quizzes/{quizId}/attempts", quizId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\": [" + answers + "]}"));
    }

    @Test
    void WP7_AC18_조회와_채점_결과에_유형과_코드가_오고_OX는_선지_2개_밖을_고르면_400() throws Exception {
        long u = createUser("qtype");
        long analysis = insertAnalysis(u, false);
        long quiz = insertQuiz(analysis);
        long ox = question(quiz, "OX", "[\"맞다\", \"아니다\"]", 1, null);
        long blank =
                question(
                        quiz,
                        "CODE_BLANK",
                        "[\"@Service\", \"@Mapper\", \"@Entity\", \"@Bean\"]",
                        0,
                        "____\nclass TodoService {}");

        mockMvc.perform(
                        get("/api/analyses/{id}/quiz", analysis)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].type").value("OX"))
                .andExpect(jsonPath("$.questions[0].choices.length()").value(2))
                .andExpect(jsonPath("$.questions[0].code").isEmpty())
                .andExpect(jsonPath("$.questions[1].type").value("CODE_BLANK"))
                .andExpect(jsonPath("$.questions[1].code").value("____\nclass TodoService {}"));

        String blankAnswer = "{\"questionId\": %d, \"selectedIndex\": 0}".formatted(blank);
        submit(u, quiz, "{\"questionId\": %d, \"selectedIndex\": 2},".formatted(ox) + blankAnswer)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUIZ_400"));
        submit(u, quiz, "{\"questionId\": %d, \"selectedIndex\": 1},".formatted(ox) + blankAnswer)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(2))
                .andExpect(jsonPath("$.results[0].type").value("OX"))
                .andExpect(jsonPath("$.results[1].code").value("____\nclass TodoService {}"));
    }
}
