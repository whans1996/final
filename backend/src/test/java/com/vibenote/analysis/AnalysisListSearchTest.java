package com.vibenote.analysis;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** WP-11 U6 내 분석 목록 검색·상태 필터 (docs/specs/WP-11-qa-search.md AC1~AC3). */
class AnalysisListSearchTest extends AnalysisTestSupport {

    /** params는 이름·값 쌍. URI 템플릿을 쓰면 %가 다시 인코딩되므로 param으로 넘긴다. */
    private ResultActions list(long userId, String... params) throws Exception {
        var request = get("/api/analyses").header(HttpHeaders.AUTHORIZATION, bearer(userId));
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        return mockMvc.perform(request);
    }

    private LocalDateTime at(int minute) {
        return LocalDateTime.of(2026, 12, 1, 10, minute);
    }

    @Test
    void AC1_검색어가_제목_메모_프로젝트_이름에_든_내_분석만_최신순으로_받는다() throws Exception {
        long me = createUser("wp11list1", "BEGINNER");
        long other = createUser("wp11list2", "BEGINNER");
        long byTitle = insertAnalysis(me, "DONE", at(1), false, "결제 모듈");
        long byMemo = insertAnalysis(me, "DONE", at(2), false, "주문");
        jdbc.update("UPDATE analyses SET memo = '토스 결제 연동' WHERE id = ?", byMemo);
        long byProject = insertAnalysis(me, "DONE", at(3), false, "장바구니");
        jdbc.update("UPDATE analyses SET project_name = 'PAY-결제-서버' WHERE id = ?", byProject);
        insertAnalysis(me, "DONE", at(4), false, "회원");
        insertAnalysis(me, "DONE", at(5), true, "결제 지운 것");
        insertAnalysis(other, "DONE", at(6), false, "남의 결제");

        list(me, "keyword", " 결제 ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(
                        jsonPath("$.items[*].id")
                                .value(contains((int) byProject, (int) byMemo, (int) byTitle)));
    }

    @Test
    void AC1_이름을_바꾼_프로젝트의_지금_이름으로도_찾는다() throws Exception {
        long me = createUser("wp11list6", "BEGINNER");
        long renamed = insertAnalysis(me, "DONE", at(1), false, "첫 분석");
        insertAnalysis(me, "DONE", at(2), false, "다른 분석");
        jdbc.update(
                "INSERT INTO projects (user_id, source_type, source_url, name)"
                        + " VALUES (?, 'ZIP', NULL, '정산-배치')",
                me);
        long projectId =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM projects WHERE user_id = ?", Long.class, me);
        jdbc.update(
                "UPDATE analyses SET project_id = ?, project_name = 'shop.zip' WHERE id = ?",
                projectId,
                renamed);

        list(me, "keyword", "정산")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[*].id").value(contains((int) renamed)));
    }

    @Test
    void AC1_검색어는_대소문자를_무시하고_LIKE_와일드카드를_글자로_본다() throws Exception {
        long me = createUser("wp11list3", "BEGINNER");
        long shop = insertAnalysis(me, "DONE", at(1), false, "Shop API");
        insertAnalysis(me, "DONE", at(2), false, "board");

        list(me, "keyword", "shop")
                .andExpect(jsonPath("$.items[*].id").value(contains((int) shop)));
        list(me, "keyword", "%").andExpect(jsonPath("$.total").value(0));
        list(me, "keyword", "  ").andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void AC2_상태_묶음으로_거른다() throws Exception {
        long me = createUser("wp11list4", "BEGINNER");
        long done = insertAnalysis(me, "DONE", at(1), false, "a");
        long failed = insertAnalysis(me, "FAILED", at(2), false, "b");
        long queued = insertAnalysis(me, "QUEUED", at(3), false, "c");
        long explaining = insertAnalysis(me, "EXPLAINING", at(4), false, "d 결제");

        list(me, "status", "DONE").andExpect(jsonPath("$.items[*].id").value(contains((int) done)));
        list(me, "status", "FAILED")
                .andExpect(jsonPath("$.items[*].id").value(contains((int) failed)));
        list(me, "status", "RUNNING")
                .andExpect(
                        jsonPath("$.items[*].id").value(contains((int) explaining, (int) queued)));
        list(me, "status", "RUNNING", "keyword", "결제")
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[*].id").value(contains((int) explaining)));
    }

    @Test
    void AC3_검색어_51자나_모르는_상태는_400() throws Exception {
        long me = createUser("wp11list5", "BEGINNER");

        list(me, "keyword", "가".repeat(51))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        list(me, "status", "CANCELED")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        list(me, "keyword", "가".repeat(50)).andExpect(status().isOk());
    }
}
