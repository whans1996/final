package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;

/** UX-7 AC89 실무 수준으로 고쳐 보기 과제, AC90 포트폴리오 Markdown. */
class PracticeApiTest extends AnalysisTestSupport {

    private static final String TASKS = "/api/analyses/{id}/practice-tasks";
    private static final String PORTFOLIO = "/api/analyses/{id}/portfolio.md";

    @AfterEach
    void cleanUpConcepts() {
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'ux7p-%'");
    }

    private long file(long analysisId, String path, boolean selected, String content) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, ?, 'service', ?, SHA2(?, 256))",
                analysisId,
                path,
                selected,
                TestBlobs.put(jdbc, content));
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ? AND path = ?",
                Long.class,
                analysisId,
                path);
    }

    private static final String SERVICE =
            """
            @Service
            public class TodoService {
                @Autowired
                private TodoMapper todoMapper;

                public void save() {
                    System.out.println("saved");
                }
            }
            """;

    private static final String KEYS =
            """
            public class Keys {
                private static final String JWT_SECRET = "s3cr3t-value-xyz";
            }
            """;

    @Test
    void AC89_주인은_선정_파일에서_규칙으로_찾은_과제를_중요한_순으로_받고_비밀값은_돌려받지_않는다() throws Exception {
        long me = createUser("ux7p1", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        long service = file(id, "src/main/java/TodoService.java", true, SERVICE);
        long keys = file(id, "src/main/java/Keys.java", true, KEYS);
        file(
                id,
                "src/main/java/Hidden.java",
                false,
                "class H { void a() { try {} catch (Exception e) {} } }");

        MockHttpServletResponse response =
                mockMvc.perform(get(TASKS, id).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.tasks.length()").value(3))
                        .andExpect(jsonPath("$.tasks[0].rule").value("HARDCODED_SECRET"))
                        .andExpect(
                                jsonPath("$.tasks[0].title").value(containsString("비밀값을 코드에 적음")))
                        .andExpect(jsonPath("$.tasks[0].fileId").value(keys))
                        .andExpect(jsonPath("$.tasks[0].path").value("src/main/java/Keys.java"))
                        .andExpect(jsonPath("$.tasks[0].startLine").value(2))
                        .andExpect(jsonPath("$.tasks[0].endLine").value(2))
                        .andExpect(jsonPath("$.tasks[1].rule").value("FIELD_INJECTION"))
                        .andExpect(jsonPath("$.tasks[1].fileId").value(service))
                        .andExpect(jsonPath("$.tasks[1].startLine").value(3))
                        .andExpect(jsonPath("$.tasks[1].endLine").value(4))
                        .andExpect(jsonPath("$.tasks[1].why").isNotEmpty())
                        .andExpect(jsonPath("$.tasks[1].fixHint").isNotEmpty())
                        .andExpect(jsonPath("$.tasks[2].rule").value("SYSTEM_OUT"))
                        .andExpect(jsonPath("$.tasks[2].startLine").value(7))
                        .andReturn()
                        .getResponse();

        // 선정 밖 파일(빈 catch)은 보지 않고, 비밀값 원문은 응답 어디에도 없다
        assertThat(response.getContentAsString(StandardCharsets.UTF_8))
                .doesNotContain("EMPTY_CATCH")
                .doesNotContain("s3cr3t-value-xyz");
    }

    @Test
    void AS1_AC3_선정_밖_테스트_파일의_확인_없는_테스트는_주인에게만_알린다() throws Exception {
        long me = createUser("as1p1", "BEGINNER");
        long other = createUser("as1p2", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        file(id, "src/main/java/TodoService.java", true, SERVICE);
        long test =
                file(
                        id,
                        "src/test/java/TodoServiceTest.java",
                        false,
                        "class TodoServiceTest {\n  @Test\n  void save() { service.save(); }\n}");
        jdbc.update("UPDATE analysis_files SET layer = 'test' WHERE id = ?", test);

        mockMvc.perform(get(TASKS, id).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks.length()").value(3))
                .andExpect(jsonPath("$.tasks[1].rule").value("TEST_WITHOUT_ASSERT"))
                .andExpect(jsonPath("$.tasks[1].fileId").value(test))
                .andExpect(jsonPath("$.tasks[1].startLine").value(3));
        mockMvc.perform(get(TASKS, id).header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks.length()").value(2))
                .andExpect(jsonPath("$.tasks[1].rule").value("SYSTEM_OUT"));
    }

    @Test
    void AC89_남의_비공개_분석은_404이고_공개_분석은_남도_같은_과제를_받는다() throws Exception {
        long owner = createUser("ux7p2", "BEGINNER");
        long other = createUser("ux7p3", "BEGINNER");
        long id = insertAnalysis(owner, "DONE", null, false, "todo");
        file(id, "src/main/java/TodoService.java", true, SERVICE);

        mockMvc.perform(get(TASKS, id).header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));

        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        mockMvc.perform(get(TASKS, id).header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks.length()").value(2))
                .andExpect(jsonPath("$.tasks[0].rule").value("FIELD_INJECTION"))
                .andExpect(jsonPath("$.tasks[1].rule").value("SYSTEM_OUT"));

        mockMvc.perform(get(TASKS, id)).andExpect(status().isUnauthorized());
    }

    @Test
    void AC89_고칠_곳이_없으면_빈_배열이다() throws Exception {
        long me = createUser("ux7p4", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "clean");
        file(id, "src/main/java/Clean.java", true, "public class Clean {}\n");

        mockMvc.perform(get(TASKS, id).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks.length()").value(0));
    }

    private void interviewWithAnswers(long analysisId, long userId) {
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "INSERT INTO analysis_interviews (analysis_id, status, regenerations, generated_at,"
                        + " created_at, updated_at) VALUES (?, 'DONE', 0, ?, ?, ?)",
                analysisId,
                now,
                now,
                now);
        long interview =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_interviews WHERE analysis_id = ?",
                        Long.class,
                        analysisId);
        long q1 = question(interview, 1, "왜 Service를 따로 뒀나요?", false);
        long q2 = question(interview, 2, "답하지 않은 질문", false);
        long old = question(interview, 9, "보관한 옛 질문", true);
        answer(q1, userId, "처음 답", null);
        long latest = answer(q1, userId, "트랜잭션을 한곳에서\n관리하려고요.", null);
        answer(q1, userId, "꼬리 질문 답", latest);
        answer(old, userId, "옛 답", null);
        assertThat(q2).isPositive();
    }

    private long question(long interviewId, int no, String text, boolean archived) {
        jdbc.update(
                "INSERT INTO interview_questions (interview_id, generation, no, category, question,"
                    + " key_points, evidence, concept_ids, archived_at) VALUES (?, ?, ?, 'FLOW', ?,"
                    + " '[\"p\"]', '[]', '[]', IF(?, NOW(), NULL))",
                interviewId,
                archived ? 0 : 1,
                no,
                text,
                archived);
        return jdbc.queryForObject(
                "SELECT id FROM interview_questions WHERE interview_id = ? AND no = ?",
                Long.class,
                interviewId,
                no);
    }

    private long answer(long questionId, long userId, String text, Long followUpOf) {
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "INSERT INTO interview_answers (question_id, user_id, answer, status, requested_at,"
                        + " created_at, updated_at, follow_up_of, follow_up_question) VALUES (?, ?,"
                        + " ?, 'PENDING', ?, ?, ?, ?, ?)",
                questionId,
                userId,
                text,
                now,
                now,
                now,
                followUpOf,
                followUpOf == null ? null : "꼬리");
        return jdbc.queryForObject("SELECT MAX(id) FROM interview_answers", Long.class);
    }

    private long concept(String name, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source,"
                        + " wish_count, avg_rating) VALUES (?, 'spring', 'BEGINNER', '요약', ?,"
                        + " 'SEED', 0, 0)",
                name,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void AC90_주인은_요약_스택_Mermaid_그림_역량_내가_답한_면접_질문을_담은_Markdown_첨부를_받는다() throws Exception {
        long me = createUser("ux7p5", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "쇼핑몰 API");
        jdbc.update(
                "UPDATE analyses SET overview = ? WHERE id = ?",
                "{\"summary\":\"주문을 받는 API 서버예요.\",\"techStack\":[\"Spring Boot\",\"MyBatis\"],"
                        + "\"layers\":[{\"layer\":\"controller\",\"role\":\"요청을 받아요\"},"
                        + "{\"layer\":\"service\",\"role\":\"규칙을 \\\"지켜요\\\"\"},"
                        + "{\"layer\":\"mapper\",\"role\":\"DB에 저장해요\"}],"
                        + "\"readingOrder\":[],\"apis\":[]}",
                id);
        long shown = concept("ux7p-트랜잭션", "PUBLISHED");
        long hidden = concept("ux7p-숨긴개념", "PUBLISHED");
        long draft = concept("ux7p-초안", "DRAFT");
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)", id, shown);
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, hidden_at) VALUES (?, ?,"
                        + " NOW())",
                id,
                hidden);
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)", id, draft);
        interviewWithAnswers(id, me);

        MockHttpServletResponse response =
                mockMvc.perform(get(PORTFOLIO, id).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse();

        assertThat(response.getContentType()).startsWith("text/markdown");
        assertThat(response.getContentType()).containsIgnoringCase("charset=UTF-8");
        assertThat(response.getHeader(HttpHeaders.CONTENT_DISPOSITION))
                .contains("attachment")
                .contains("filename*=UTF-8''");
        String md = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(md).startsWith("# 쇼핑몰 API");
        assertThat(md.indexOf("## 프로젝트 요약"))
                .isLessThan(md.indexOf("## 기술 스택"))
                .isLessThan(md.indexOf("## 한 장 그림"))
                .isLessThan(md.indexOf("## 증명된 역량"))
                .isLessThan(md.indexOf("## 내가 답한 면접 질문"));
        assertThat(md).contains("주문을 받는 API 서버예요.", "- Spring Boot", "- MyBatis");
        assertThat(md)
                .contains(
                        "```mermaid\nflowchart LR\n",
                        "L1[\"Controller<br/>요청을 받아요\"]",
                        "L2[\"Service<br/>규칙을 '지켜요'\"]",
                        "L1 --> L2 --> L3");
        assertThat(md).contains("- ux7p-트랜잭션").doesNotContain("ux7p-숨긴개념", "ux7p-초안");
        assertThat(md)
                .contains("### Q1. 왜 Service를 따로 뒀나요?", "> 트랜잭션을 한곳에서\n> 관리하려고요.")
                .doesNotContain("처음 답", "꼬리 질문 답", "답하지 않은 질문", "보관한 옛 질문", "옛 답");
    }

    @Test
    void AC90_남의_분석은_공개여도_404이고_끝나지_않은_분석은_409다() throws Exception {
        long owner = createUser("ux7p6", "BEGINNER");
        long other = createUser("ux7p7", "BEGINNER");
        long id = insertAnalysis(owner, "DONE", null, false, "todo");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);

        mockMvc.perform(get(PORTFOLIO, id).header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));

        long running = insertAnalysis(owner, "EXPLAINING", null, false, "running");
        mockMvc.perform(get(PORTFOLIO, running).header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_031"));
    }

    @Test
    void AC90_개요_개념_답이_없어도_빈_칸_안내로_내보낸다() throws Exception {
        long me = createUser("ux7p8", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "empty");

        mockMvc.perform(get(PORTFOLIO, id).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("(구조 정보 없음)")))
                .andExpect(content().string(containsString("(아직 답한 질문 없음)")))
                .andExpect(content().string(not(containsString("```mermaid"))));
    }
}
