package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.learning.LearningQueryService;
import com.vibenote.learning.domain.ConceptLearningState;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** WP-7 AC19: 분석 주인의 퀴즈 문항 숨김 (docs/specs/WP-7-learning-loop.md 2.3, I5). */
class QuizQuestionHideTest extends QuizTestSupport {

    @org.springframework.beans.factory.annotation.Autowired
    LearningQueryService learningQueryService;

    private ResultActions hide(long userId, long analysisId, long qid, boolean hidden)
            throws Exception {
        return mockMvc.perform(
                patch("/api/analyses/{id}/quiz/questions/{qid}", analysisId, qid)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hidden\":" + hidden + "}"));
    }

    private ResultActions quiz(long userId, long analysisId) throws Exception {
        return mockMvc.perform(
                get("/api/analyses/{id}/quiz", analysisId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private ResultActions submit(long userId, long quizId, String answers) throws Exception {
        return mockMvc.perform(
                post("/api/quizzes/{quizId}/attempts", quizId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\": [" + answers + "]}"));
    }

    private static String answer(long qid, int index) {
        return "{\"questionId\": %d, \"selectedIndex\": %d}".formatted(qid, index);
    }

    @Test
    void WP7_AC19_숨긴_문항은_팀원의_퀴즈와_채점에서_빠지고_주인에게만_숨긴_목록이_온다() throws Exception {
        long owner = createUser("hideowner");
        long member = createUser("hidemember");
        long analysis = insertAnalysis(owner, false);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0});
        long team = insertTeam(owner);
        addMember(team, member, "MEMBER");
        share(team, analysis);

        hide(owner, analysis, q.get(1), true)
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.questions[*].id")
                                .value(contains(q.get(0).intValue(), q.get(2).intValue())))
                .andExpect(jsonPath("$.questions[1].no").value(2))
                .andExpect(jsonPath("$.hiddenQuestions[0].id").value(q.get(1).intValue()));

        quiz(member, analysis)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(2)))
                .andExpect(jsonPath("$.hiddenQuestions", hasSize(0)));
        // 보이는 두 문항만 답하면 된다. 숨긴 문항에 답을 보내면 400
        submit(member, quiz, answer(q.get(0), 0) + "," + answer(q.get(2), 0))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(2));
        submit(
                        member,
                        quiz,
                        answer(q.get(0), 0) + "," + answer(q.get(1), 0) + "," + answer(q.get(2), 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUIZ_400"));

        hide(owner, analysis, q.get(1), false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(3)))
                .andExpect(jsonPath("$.hiddenQuestions", hasSize(0)));
    }

    @Test
    void WP7_AC19_숨긴_문항은_오답_노트에서_빠진다() throws Exception {
        long u = createUser("hidewrong");
        long c = insertConcept("f14-test-hide-wrong", "PUBLISHED");
        long analysis = insertAnalysis(u, false);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0}, c, c);
        submit(u, quiz, answer(q.get(0), 1) + "," + answer(q.get(1), 1))
                .andExpect(status().isCreated());

        hide(u, analysis, q.get(0), true).andExpect(status().isOk());

        mockMvc.perform(
                        get("/api/users/me/wrong-notes")
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(jsonPath("$.totalCount").value(1));
    }

    @Test
    void 이슈464_AC5_틀린_문항만_숨겨도_학습함이_되지_않고_그_뒤_다른_문항을_맞혀야_된다() throws Exception {
        long u = createUser("hidelearned");
        long c = insertConcept("f14-test-hide-learned", "PUBLISHED");
        long analysis = insertAnalysis(u, false);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0}, c, c);
        // 1번 맞힘, 2번 틀림 → 학습함 아님
        submit(u, quiz, answer(q.get(0), 0) + "," + answer(q.get(1), 1))
                .andExpect(status().isCreated());
        assertThat(learned(u, c)).isFalse();

        hide(u, analysis, q.get(1), true).andExpect(status().isOk());

        // 숨겨도 그 오답은 지워지지 않는다: 오답 뒤에 보이는 문항을 맞힌 기록이 없으면 학습함이 아니다
        assertThat(learned(u, c)).isFalse();

        // 고정 시각이라 첫 풀이를 1시간 앞으로 옮기고, 보이는 1번을 다시 맞히면 학습함이다
        jdbc.update(
                "UPDATE quiz_attempts SET created_at = created_at - INTERVAL 1 HOUR WHERE user_id ="
                        + " ?",
                u);
        submit(u, quiz, answer(q.get(0), 0)).andExpect(status().isCreated());
        assertThat(learned(u, c)).isTrue();
    }

    private boolean learned(long userId, long conceptId) {
        ConceptLearningState state =
                learningQueryService.states(userId, List.of(conceptId)).get(conceptId);
        return state != null && state.learned();
    }

    @Test
    void WP7_AC19_보이는_문항이_하나뿐이면_409_주인이_아니면_404() throws Exception {
        long owner = createUser("hidelast");
        long other = createUser("hideother");
        long analysis = insertAnalysis(owner, false);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0});

        hide(owner, analysis, q.get(0), true).andExpect(status().isOk());
        hide(owner, analysis, q.get(1), true)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUIZ_409"));
        hide(other, analysis, q.get(1), false)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        hide(owner, analysis, 999_999L, true)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUIZ_404"));
        assertThat(count("quiz_questions", "quiz_id = ? AND hidden_at IS NULL", quiz)).isEqualTo(1);
    }
}
