package com.vibenote.analysis;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * WP-4 AC6 대기 순번 (docs/specs/WP-4-analysis-request.md). 접수 응답·재실행·재시작 복구의 QUEUED는 {@code
 * AnalysisControllerTest}· {@code AnalysisRerunApiTest}·{@code AnalysisRecoveryTest}가 본다. 여기서는 행을
 * 직접 넣어 실행기 상태를 흉내 낸다.
 */
class AnalysisQueueApiTest extends AnalysisTestSupport {

    private org.springframework.test.web.servlet.ResultActions getStatus(long userId, long id)
            throws Exception {
        return mockMvc.perform(
                get("/api/analyses/" + id + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    @Test
    void AC6_대기_중이면_QUEUED와_진행률_0과_전체_회원_기준_대기_순번을_준다() throws Exception {
        long me = createUser("wp4ac6", "JUNIOR");
        long other = createUser("wp4ac6o", "JUNIOR");
        // 실행기 두 스레드가 처리 중인 분석
        insertAnalysis(other, "EXPLAINING", null, false, "running1");
        insertAnalysis(other, "FETCHING", null, false, "running2");
        // 먼저 기다리는 분석 2개(다른 회원 포함)와 삭제된 대기 분석 1개
        long before1 = insertAnalysis(other, "QUEUED", null, false, "q1");
        long before2 = insertAnalysis(me, "QUEUED", null, false, "q2");
        insertAnalysis(other, "QUEUED", null, true, "deleted");
        long mine = insertAnalysis(me, "QUEUED", null, false, "mine");
        long after = insertAnalysis(other, "QUEUED", null, false, "after");

        getStatus(me, mine)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andExpect(jsonPath("$.progress").value(0))
                .andExpect(jsonPath("$.queuePosition").value(3))
                .andExpect(jsonPath("$.recentFiles").isEmpty());
        getStatus(me, before2).andExpect(jsonPath("$.queuePosition").value(2));
        getStatus(other, before1).andExpect(jsonPath("$.queuePosition").value(1));
        getStatus(other, after).andExpect(jsonPath("$.queuePosition").value(4));

        // 실행기가 앞의 분석을 시작하면 순번이 당겨지고, 내 분석이 시작되면 null이다
        jdbc.update("UPDATE analyses SET status = 'FETCHING', progress = 5 WHERE id = ?", before1);
        getStatus(me, mine).andExpect(jsonPath("$.queuePosition").value(2));
        jdbc.update("UPDATE analyses SET status = 'FETCHING', progress = 5 WHERE id = ?", mine);
        getStatus(me, mine)
                .andExpect(jsonPath("$.status").value("FETCHING"))
                .andExpect(jsonPath("$.queuePosition").isEmpty());
    }
}
