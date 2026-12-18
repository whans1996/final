package com.vibenote.interview;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestProjects;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * NU-3 AC17: 내 프로젝트별 설명 준비도 {@code GET /api/users/me/interview-readiness}
 * (docs/specs/NU-3-ux-cleanup.md 3절). 최근에 분석한 프로젝트 순, 프로젝트마다 최신 분석의 지금 면접 질문 기준.
 */
class InterviewReadinessControllerTest extends InterviewAnswerTestSupport {

    private static final LocalDateTime NOW = LocalDateTime.now(KST).withNano(0);

    private long project(long userId, String name) {
        long id = TestProjects.zip(jdbc, userId);
        jdbc.update("UPDATE projects SET name = ? WHERE id = ?", name, id);
        return id;
    }

    private long analysisIn(
            long userId, long projectId, String status, LocalDateTime at, boolean deleted) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, created_at, deleted_at) VALUES (?, ?, 'ZIP', 'p', 'p',"
                        + " 'JUNIOR', ?, ?, IF(?, NOW(), NULL))",
                userId,
                projectId,
                status,
                at,
                deleted);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** 근거 파일 하나를 넣고 질문 {@code no}를 만든다. 질문 id. */
    private long question(long analysisId, long interviewId, int no) {
        long fileId =
                insertFile(analysisId, "src/A" + no + ".java", "service", 50, true, "class A {}");
        insertQuestion(interviewId, no, fileId, "[]");
        return jdbc.queryForObject(
                "SELECT id FROM interview_questions WHERE interview_id = ? AND no = ? AND"
                        + " archived_at IS NULL",
                Long.class,
                interviewId,
                no);
    }

    private long answer(long questionId, long userId, String status, String grade) {
        return insertAnswer(questionId, userId, status, null, grade, null);
    }

    private long me;
    private long p1;
    private long p2;
    private long p4;
    private long a1;
    private long b1;
    private long d1;

    /**
     * P2(가장 최근, FAILED 분석, 질문 없음) · P1(최신 분석 a1: 질문 3개 중 답 2·잘 답함 1, 보관한 질문 1개, 옛 분석 a0 질문은 안 셈) ·
     * P4(가장 옛, 질문 1·답 0). 삭제한 분석만 있는 P3와 남의 프로젝트는 빠진다.
     */
    private void fixture(String name) {
        me = createUser(name);
        long other = createUser(name + "o");

        p1 = project(me, "studymate");
        long a0 = analysisIn(me, p1, "DONE", NOW.minusDays(4), false);
        long q0 = question(a0, insertInterview(a0, "DONE", 0, null), 1);
        answer(q0, me, "DONE", "GOOD");
        a1 = analysisIn(me, p1, "DONE", NOW.minusDays(2), false);
        long i1 = insertInterview(a1, "DONE", 0, null);
        long q1 = question(a1, i1, 1);
        long q2 = question(a1, i1, 2);
        question(a1, i1, 3);
        // q1: 예전엔 GOOD이었지만 가장 최근 DONE이 WEAK → 잘 답함 아님. 그 답의 꼬리 답(GOOD)은 원래 질문의 등급이 아니다
        answer(q1, me, "DONE", "GOOD");
        long weak = answer(q1, me, "DONE", "WEAK");
        long followUp = answer(q1, me, "DONE", "GOOD");
        jdbc.update(
                "UPDATE interview_answers SET follow_up_of = ?, follow_up_question = '꼬리' WHERE"
                        + " id = ?",
                weak,
                followUp);
        // q2: PARTIAL 뒤 GOOD, 그 뒤 대기 중 답 → 가장 최근 DONE이 GOOD
        answer(q2, me, "DONE", "PARTIAL");
        answer(q2, me, "DONE", "GOOD");
        answer(q2, me, "PENDING", null);
        // 보관한 옛 묶음 질문(답 GOOD)은 세지 않는다
        jdbc.update(
                "INSERT INTO interview_questions (interview_id, generation, no, category, question,"
                    + " key_points, evidence, concept_ids, archived_at) VALUES (?, 0, 9, 'FLOW', '옛"
                    + " 질문', '[\"p\"]', '[]', '[]', NOW())",
                i1);
        long archived =
                jdbc.queryForObject(
                        "SELECT id FROM interview_questions WHERE interview_id = ? AND no = 9",
                        Long.class,
                        i1);
        answer(archived, me, "DONE", "GOOD");

        p2 = project(me, "newest");
        b1 = analysisIn(me, p2, "FAILED", NOW.minusDays(1), false);

        long p3 = project(me, "deleted-only");
        analysisIn(me, p3, "DONE", NOW.minusHours(1), true);

        p4 = project(me, "oldest");
        d1 = analysisIn(me, p4, "DONE", NOW.minusDays(5), false);
        question(d1, insertInterview(d1, "DONE", 0, null), 1);

        long theirs = project(other, "theirs");
        analysisIn(other, theirs, "DONE", NOW, false);
    }

    @Test
    void AC17_최근에_분석한_프로젝트_순으로_최신_분석의_질문_답한_질문_잘_답한_질문_수를_준다() throws Exception {
        fixture("nu3r1");

        mockMvc.perform(
                        get("/api/users/me/interview-readiness")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projects", hasSize(3)))
                .andExpect(jsonPath("$.projects[0].projectId").value(p2))
                .andExpect(jsonPath("$.projects[0].projectName").value("newest"))
                .andExpect(jsonPath("$.projects[0].analysisId").value(b1))
                .andExpect(jsonPath("$.projects[0].analysisStatus").value("FAILED"))
                .andExpect(jsonPath("$.projects[0].questionCount").value(0))
                .andExpect(jsonPath("$.projects[0].answeredCount").value(0))
                .andExpect(jsonPath("$.projects[0].goodCount").value(0))
                .andExpect(jsonPath("$.projects[1].projectId").value(p1))
                .andExpect(jsonPath("$.projects[1].projectName").value("studymate"))
                .andExpect(jsonPath("$.projects[1].analysisId").value(a1))
                .andExpect(jsonPath("$.projects[1].analysisStatus").value("DONE"))
                .andExpect(jsonPath("$.projects[1].questionCount").value(3))
                .andExpect(jsonPath("$.projects[1].answeredCount").value(2))
                .andExpect(jsonPath("$.projects[1].goodCount").value(1))
                .andExpect(jsonPath("$.projects[2].projectId").value(p4))
                .andExpect(jsonPath("$.projects[2].analysisId").value(d1))
                .andExpect(jsonPath("$.projects[2].questionCount").value(1))
                .andExpect(jsonPath("$.projects[2].answeredCount").value(0))
                .andExpect(jsonPath("$.projects[2].goodCount").value(0));
    }

    @Test
    void AC17_최근_분석이_실패해도_질문은_면접_화면과_같은_기준_분석_DONE에서_센다() throws Exception {
        fixture("nu3r5");
        long failed = analysisIn(me, p1, "FAILED", NOW.minusHours(2), false);

        mockMvc.perform(
                        get("/api/users/me/interview-readiness")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projects[0].projectId").value(p1))
                .andExpect(jsonPath("$.projects[0].analysisId").value(failed))
                .andExpect(jsonPath("$.projects[0].analysisStatus").value("FAILED"))
                .andExpect(jsonPath("$.projects[0].questionCount").value(3))
                .andExpect(jsonPath("$.projects[0].answeredCount").value(2))
                .andExpect(jsonPath("$.projects[0].goodCount").value(1));
    }

    @Test
    void AC17_limit만큼만_주고_프로젝트가_없으면_빈_목록이다() throws Exception {
        fixture("nu3r2");

        mockMvc.perform(
                        get("/api/users/me/interview-readiness")
                                .param("limit", "2")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projects", hasSize(2)))
                .andExpect(jsonPath("$.projects[0].projectId").value(p2))
                .andExpect(jsonPath("$.projects[1].projectId").value(p1));

        long empty = createUser("nu3r2e");
        mockMvc.perform(
                        get("/api/users/me/interview-readiness")
                                .header(HttpHeaders.AUTHORIZATION, bearer(empty)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projects", hasSize(0)));
    }

    @Test
    void AC17_limit가_1에서_10_밖이거나_숫자가_아니면_COMMON_400이다() throws Exception {
        long user = createUser("nu3r3");
        for (String limit : new String[] {"0", "11", "-1", "abc"}) {
            mockMvc.perform(
                            get("/api/users/me/interview-readiness")
                                    .param("limit", limit)
                                    .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"));
        }
        mockMvc.perform(
                        get("/api/users/me/interview-readiness")
                                .param("limit", "10")
                                .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk());
    }

    @Test
    void AC17_로그인하지_않으면_AUTH_401이다() throws Exception {
        mockMvc.perform(get("/api/users/me/interview-readiness"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }
}
