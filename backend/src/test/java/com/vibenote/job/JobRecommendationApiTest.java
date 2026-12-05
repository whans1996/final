package com.vibenote.job;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** WP-8 AC12·AC13 {@code GET /api/users/me/job-recommendations}. */
class JobRecommendationApiTest extends JobTestSupport {

    private ResultActions recommend(long userId) throws Exception {
        return mockMvc.perform(
                get("/api/users/me/job-recommendations")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    @Test
    void AC12_AC13_학습과_내_코드로_직무마다_점수를_내고_가장_높은_하나를_추천한다() throws Exception {
        clearLinks();
        long u = createUser("wp8rec");
        // M(DB) 본선에 학습함 3장 (한 장은 두 역에 걸려도 한 번), 읽음 1장
        long l1 = insertConcept("wp8-rec-l1", "PUBLISHED");
        long l2 = insertConcept("wp8-rec-l2", "PUBLISHED");
        long l3 = insertConcept("wp8-rec-l3", "PUBLISHED");
        long r1 = insertConcept("wp8-rec-r1", "PUBLISHED");
        link(l1, DB_IMPL, DATA_STD);
        link(l2, DATA_STD);
        link(l3, DATA_CONV);
        link(r1, DATA_CONV);
        // M(APP_SW)(화면 구현, M(UI_UX) 환승역이기도 함)에 학습함 1장
        long s1 = insertConcept("wp8-rec-s1", "PUBLISHED");
        link(s1, SCREEN);
        for (long id : new long[] {l1, l2, l3, s1, r1}) {
            checkDone(u, id);
        }
        long quiz = insertQuiz(insertAnalysis(u, "DONE", false));
        insertQuestions(quiz, r1); // r1은 퀴즈 필요 + 체크 → 읽음
        // 초안 카드 학습은 세지 않는다
        long draft = insertConcept("wp8-rec-draft", "DRAFT");
        link(draft, DB_IMPL);
        checkDone(u, draft);

        // 내 DONE 분석: 화면 구현 개념 4개, DB 개념 1개
        long done = insertAnalysis(u, "DONE", false);
        for (int i = 0; i < 4; i++) {
            long c = insertConcept("wp8-rec-code" + i, "PUBLISHED");
            link(c, SCREEN);
            linkAnalysis(done, c, null);
        }
        long dbCode = insertConcept("wp8-rec-dbcode", "PUBLISHED");
        link(dbCode, DB_IMPL);
        linkAnalysis(done, dbCode, null);
        // 삭제한 분석·실패한 분석·남의 분석은 세지 않는다
        long other = createUser("wp8rec-o");
        for (long a :
                List.of(
                        insertAnalysis(u, "DONE", true),
                        insertAnalysis(u, "FAILED", false),
                        insertAnalysis(other, "DONE", false))) {
            long c = insertConcept("wp8-rec-x" + a, "PUBLISHED");
            link(c, DB_IMPL);
            linkAnalysis(a, c, null);
        }

        recommend(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(
                        jsonPath("$[*].code")
                                .value(
                                        contains(
                                                "DB",
                                                "APP_SW",
                                                "UI_UX",
                                                "SECURITY",
                                                "ARCHITECTURE",
                                                "TEST")))
                .andExpect(jsonPath("$[0].name").value("DB 엔지니어"))
                .andExpect(jsonPath("$[0].learnedCount").value(3))
                .andExpect(jsonPath("$[0].readCount").value(1))
                .andExpect(jsonPath("$[0].codeConceptCount").value(1))
                .andExpect(jsonPath("$[0].score").value(8))
                .andExpect(jsonPath("$[0].recommended").value(true))
                .andExpect(jsonPath("$[1].learnedCount").value(1))
                .andExpect(jsonPath("$[1].readCount").value(0))
                .andExpect(jsonPath("$[1].codeConceptCount").value(4))
                .andExpect(jsonPath("$[1].score").value(6))
                .andExpect(jsonPath("$[1].recommended").value(false))
                .andExpect(jsonPath("$[2].score").value(6))
                .andExpect(jsonPath("$[3].score").value(0))
                .andExpect(
                        jsonPath("$[*].recommended")
                                .value(contains(true, false, false, false, false, false)));
    }

    @Test
    void AC13_모두_0점이면_추천이_없고_고정_순서다() throws Exception {
        clearLinks();
        long u = createUser("wp8rec0");
        recommend(u)
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$[*].code")
                                .value(
                                        contains(
                                                "APP_SW",
                                                "DB",
                                                "SECURITY",
                                                "UI_UX",
                                                "ARCHITECTURE",
                                                "TEST")))
                .andExpect(
                        jsonPath("$[*].recommended")
                                .value(contains(false, false, false, false, false, false)));
    }

    @Test
    void AC13_비로그인은_401() throws Exception {
        mockMvc.perform(get("/api/users/me/job-recommendations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }
}
