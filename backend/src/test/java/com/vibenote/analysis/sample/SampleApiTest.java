package com.vibenote.analysis.sample;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

/**
 * WP-4 AC14·AC15 비회원 샘플 체험 (docs/specs/WP-4-analysis-request.md). 설정 순서는 900003 → 900001 → 900002 →
 * 900004 → 900009(없음)이고, 분석 id를 직접 넣는다.
 */
@TestPropertySource(properties = "app.samples.analysis-ids=900003,900001,900002,900004,900009")
class SampleApiTest extends IntegrationTestBase {

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM analyses WHERE id BETWEEN 900000 AND 900099");
        jdbc.update("DELETE FROM users WHERE email LIKE '%@wp4sample.test'");
    }

    private long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp4sample.test", "vibe1234", name, "JUNIOR"));
    }

    private void analysis(long id, long userId, String title, boolean isPublic, String status) {
        jdbc.update(
                "INSERT INTO analyses (id, user_id, project_id, source_type, project_name, title,"
                    + " level, status, is_public, created_at, updated_at) VALUES (?, ?, ?, 'ZIP',"
                    + " ?, ?, 'BEGINNER', ?, ?, NOW(), NOW())",
                id,
                userId,
                TestProjects.zip(jdbc, userId),
                title + "-project",
                title,
                status,
                isPublic);
    }

    private long conceptId() {
        return jdbc.queryForObject("SELECT MIN(id) FROM concepts", Long.class);
    }

    /** 선별 파일 2개(+선별 밖 1개), 개념 1개, READY 퀴즈 2문항. */
    private void fill(long analysisId) {
        for (String[] f : new String[][] {{"A.java", "1"}, {"B.java", "1"}, {"C.java", "0"}}) {
            jdbc.update(
                    "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                            + " VALUES (?, ?, 'service', SHA2(?, 256), ?)",
                    analysisId,
                    f[0],
                    TestBlobs.put(jdbc, "class " + f[0] + " {}"),
                    "1".equals(f[1]));
        }
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)",
                analysisId,
                conceptId());
        jdbc.update("UPDATE analyses SET quiz_status = 'READY' WHERE id = ?", analysisId);
        jdbc.update("INSERT INTO quizzes (analysis_id) VALUES (?)", analysisId);
        long quizId =
                jdbc.queryForObject(
                        "SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, analysisId);
        for (int i = 0; i < 2; i++) {
            jdbc.update(
                    "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices,"
                            + " answer_index, explanation) VALUES (?, ?, ?, '[\"가\", \"나\", \"다\","
                            + " \"라\"]', ?, ?)",
                    quizId,
                    conceptId(),
                    "질문" + i,
                    i + 1,
                    "해설" + i);
        }
    }

    @Test
    void AC14_설정_순서대로_공개_DONE_미삭제_주인_활동_중인_샘플만_비회원에게_준다() throws Exception {
        long owner = createUser("wp4s1");
        long gone = createUser("wp4s2");
        analysis(900001, owner, "first", true, "DONE");
        analysis(900002, owner, "private", false, "DONE");
        analysis(900003, owner, "third", true, "DONE");
        analysis(900004, gone, "withdrawn", true, "DONE");
        analysis(900005, owner, "not-listed", true, "DONE");
        fill(900003);
        jdbc.update("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?", gone);

        mockMvc.perform(get("/api/samples"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].analysisId").value(contains(900003, 900001)))
                .andExpect(jsonPath("$[0].title").value("third"))
                .andExpect(jsonPath("$[0].projectName").value("third-project"))
                .andExpect(jsonPath("$[0].level").value("BEGINNER"))
                .andExpect(jsonPath("$[0].fileCount").value(2))
                .andExpect(jsonPath("$[0].conceptCount").value(1))
                .andExpect(jsonPath("$[0].quizQuestionCount").value(2))
                .andExpect(jsonPath("$[1].quizQuestionCount").value(0));

        // 삭제·진행 중이면 빠진다. 로그인한 회원도 같다
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = 900001");
        mockMvc.perform(
                        get("/api/samples")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + tokenProvider.createAccessToken(owner, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].analysisId").value(contains(900003)));
    }

    @Test
    void AC15_샘플_퀴즈는_정답_해설과_함께_주고_샘플이_아니거나_조건_미달이면_404() throws Exception {
        long owner = createUser("wp4s3");
        analysis(900001, owner, "sample", true, "DONE");
        fill(900001);
        analysis(900005, owner, "public-not-sample", true, "DONE");
        fill(900005);
        analysis(900002, owner, "private-sample", false, "DONE");
        fill(900002);
        analysis(900003, owner, "no-quiz", true, "DONE");
        long attemptsBefore = jdbc.queryForObject("SELECT COUNT(*) FROM quiz_attempts", Long.class);

        mockMvc.perform(get("/api/samples/900001/quiz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analysisId").value(900001))
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andExpect(jsonPath("$.questions[0].question").value("질문0"))
                .andExpect(jsonPath("$.questions[0].choices").value(contains("가", "나", "다", "라")))
                .andExpect(jsonPath("$.questions[0].answerIndex").value(1))
                .andExpect(jsonPath("$.questions[0].explanation").value("해설0"))
                .andExpect(jsonPath("$.questions[0].conceptId").value(conceptId()));

        for (long id : new long[] {900005, 900002, 900003, 900009}) {
            mockMvc.perform(get("/api/samples/" + id + "/quiz"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        }
        // 일반 공개 분석의 퀴즈 API는 지금처럼 로그인이 필요하다 (WP-1 AC5)
        mockMvc.perform(get("/api/analyses/900001/quiz")).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM quiz_attempts", Long.class))
                .isEqualTo(attemptsBefore);
    }

    @Test
    void 이슈415_숨긴_문항은_빼고_OX와_코드_빈칸은_유형과_코드를_준다() throws Exception {
        long owner = createUser("wp4s4");
        analysis(900001, owner, "sample", true, "DONE");
        fill(900001);
        long quizId =
                jdbc.queryForObject(
                        "SELECT id FROM quizzes WHERE analysis_id = 900001", Long.class);
        jdbc.update("UPDATE quiz_questions SET hidden_at = NOW() WHERE question = '질문1'");
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index, type)"
                        + " VALUES (?, 'OX 질문', '[\"맞다\", \"아니다\"]', 0, 'OX')",
                quizId);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index, type, code)"
                        + " VALUES (?, '빈칸 질문', '[\"a\", \"b\", \"c\", \"d\"]', 2,"
                        + " 'CODE_BLANK', 'int x = ____;')",
                quizId);

        // 샘플 퀴즈가 주지 않는 흐름 문항은 문항 수에도 넣지 않는다
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index, type,"
                        + " origin) VALUES (?, '흐름 질문', '[\"맞다\", \"아니다\"]', 0, 'OX', 'FLOW')",
                quizId);

        mockMvc.perform(get("/api/samples"))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$[?(@.analysisId == 900001)].quizQuestionCount")
                                .value(contains(3)));
        mockMvc.perform(get("/api/samples/900001/quiz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(3))
                .andExpect(jsonPath("$.questions[0].question").value("질문0"))
                .andExpect(jsonPath("$.questions[0].type").value("MCQ"))
                .andExpect(jsonPath("$.questions[0].code").value(nullValue()))
                .andExpect(jsonPath("$.questions[1].type").value("OX"))
                .andExpect(jsonPath("$.questions[1].choices").value(contains("맞다", "아니다")))
                .andExpect(jsonPath("$.questions[2].type").value("CODE_BLANK"))
                .andExpect(jsonPath("$.questions[2].code").value("int x = ____;"));
    }

    @Test
    void AC14_설정이_비었으면_빈_배열이다() {
        assertThat(new SampleService(null, null, new SampleProperties(java.util.List.of())).list())
                .isEmpty();
    }

    private long unit(long analysisId, int no, String... paths) {
        String steps =
                java.util.Arrays.stream(paths)
                        .map(
                                p ->
                                        "{\"order\": 1, \"fileId\": "
                                                + jdbc.queryForObject(
                                                        "SELECT id FROM analysis_files WHERE"
                                                                + " analysis_id = ? AND path = ?",
                                                        Long.class,
                                                        analysisId,
                                                        p)
                                                + "}")
                        .collect(java.util.stream.Collectors.joining(",", "[", "]"));
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, one_line,"
                        + " steps, grounded, created_at) VALUES (?, ?, 'GET', CONCAT('/', ?), '흐름',"
                        + " '한 줄', ?, TRUE, NOW())",
                analysisId,
                no,
                no,
                steps);
        return jdbc.queryForObject(
                "SELECT id FROM analysis_flow_units WHERE analysis_id = ? AND no = ?",
                Long.class,
                analysisId,
                no);
    }

    private void flowQuestion(long analysisId, long unitId, String question, String explanation) {
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index, explanation,"
                        + " type, origin, flow_unit_id, step_order) SELECT id, ?, '[\"맞다\","
                        + " \"아니다\"]', 0, ?, 'OX', 'FLOW', ?, 1 FROM quizzes WHERE analysis_id = ?",
                question,
                explanation,
                unitId,
                analysisId);
    }

    @Test
    void UX17_AC41_흐름을_고르면_그_흐름의_확인_문항을_주고_선별_밖_파일은_드러내지_않는다() throws Exception {
        long owner = createUser("wp4s7");
        analysis(900001, owner, "sample", true, "DONE");
        fill(900001);
        long login = unit(900001, 1, "A.java", "B.java");
        long hidden = unit(900001, 2, "A.java", "C.java");
        // 주인이 고른 단원은 선별 밖 파일을 열지 않는다 (AC42)
        jdbc.update("UPDATE analysis_flow_units SET source = 'CUSTOM' WHERE id = ?", hidden);
        flowQuestion(900001, login, "로그인 흐름 질문", "A.java를 보세요");
        flowQuestion(900001, login, "선별 밖을 말하는 질문", "C.java가 처리해요");
        flowQuestion(900001, hidden, "선별 밖 단계 흐름 질문", "해설");

        mockMvc.perform(get("/api/samples/900001/quiz").param("unitId", "" + login))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[*].question").value(contains("로그인 흐름 질문")));
        // 보여 줄 흐름 문항이 없으면(선별 밖 단계가 있는 흐름, 다른 분석의 흐름) 분석 전체 문항
        for (long id : new long[] {hidden, 999_999_999L}) {
            mockMvc.perform(get("/api/samples/900001/quiz").param("unitId", "" + id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.questions[*].question").value(contains("질문0", "질문1")));
        }
        // 샘플이 아니면 흐름을 골라도 404
        analysis(900005, owner, "public-not-sample", true, "DONE");
        fill(900005);
        mockMvc.perform(get("/api/samples/900005/quiz").param("unitId", "" + login))
                .andExpect(status().isNotFound());
    }

    @Test
    void UX17_AC41_끝에_붙은_엔티티만_선별_밖이면_보이는_단계의_문항을_주고_비슷한_이름은_막지_않는다() throws Exception {
        long owner = createUser("wp4s8");
        analysis(900001, owner, "sample", true, "DONE");
        fill(900001);
        for (String[] f :
                new String[][] {
                    {"api/index.js", "1"}, {"router/index.js", "0"},
                    {"OrderServiceImpl.java", "1"}, {"OrderService.java", "0"}
                }) {
            jdbc.update(
                    "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                            + " VALUES (900001, ?, 'service', SHA2(?, 256), ?)",
                    f[0],
                    TestBlobs.put(jdbc, "x " + f[0]),
                    "1".equals(f[1]));
        }
        long unit = unit(900001, 1, "A.java");
        jdbc.update(
                "UPDATE analysis_flow_units SET steps = JSON_ARRAY_APPEND(steps, '$',"
                    + " JSON_OBJECT('order', 2, 'layer', 'domain', 'fileId', (SELECT id FROM"
                    + " analysis_files WHERE analysis_id = 900001 AND path = 'C.java'), 'table',"
                    + " JSON_OBJECT('name', 'users'))) WHERE id = ?",
                unit);
        jdbc.update("UPDATE analysis_flow_units SET source = 'CUSTOM' WHERE id = ?", unit);
        flowQuestion(900001, unit, "index.js를 부르나요", "해설");
        flowQuestion(900001, unit, "OrderServiceImpl이 처리하나요", "해설");
        flowQuestion(900001, unit, "OrderService가 처리하나요", "해설");
        flowQuestion(900001, unit, "끝 단계 질문", "해설");
        jdbc.update("UPDATE quiz_questions SET step_order = 2 WHERE question = '끝 단계 질문'");

        mockMvc.perform(get("/api/samples/900001/quiz").param("unitId", "" + unit))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.questions[*].question")
                                .value(contains("index.js를 부르나요", "OrderServiceImpl이 처리하나요")));
    }

    private long fileId(long analysisId, String path) {
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ? AND path = ?",
                Long.class,
                analysisId,
                path);
    }

    /** 선별 밖 C.java를 지나는 흐름과, 어느 흐름도 지나지 않는 선별 밖 Deep.java가 있는 분석. */
    private long flowThroughUnselected(long analysisId) {
        fill(analysisId);
        jdbc.update("UPDATE analyses SET full_analysis = TRUE WHERE id = ?", analysisId);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, 'Deep.java', 'service', SHA2(?, 256), FALSE)",
                analysisId,
                TestBlobs.put(jdbc, "class Deep {}"));
        long unit = unit(analysisId, 1, "A.java", "C.java");
        flowQuestion(analysisId, unit, "C.java가 저장하나요", "해설");
        flowQuestion(analysisId, unit, "Deep.java가 저장하나요", "해설");
        return unit;
    }

    @Test
    void UX17_AC42_공식_샘플은_흐름이_지나는_선별_밖_파일까지_비회원에게_보인다() throws Exception {
        long owner = createUser("ux17s1");
        analysis(900001, owner, "sample", true, "DONE");
        long unit = flowThroughUnselected(900001);

        mockMvc.perform(get("/api/analyses/900001/flow-units"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.units.length()").value(1))
                .andExpect(jsonPath("$.units[0].stepCount").value(2));
        mockMvc.perform(get("/api/analyses/900001/flow-units/" + unit))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(2));
        mockMvc.perform(get("/api/analyses/900001/files/" + fileId(900001, "C.java")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.path").value("C.java"));
        mockMvc.perform(get("/api/samples/900001/quiz").param("unitId", "" + unit))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[*].question").value(contains("C.java가 저장하나요")));

        // 흐름이 지나지 않는 선별 밖 파일은 샘플에서도 가린다
        mockMvc.perform(get("/api/analyses/900001/files/" + fileId(900001, "Deep.java")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
    }

    @Test
    void UX17_AC42_샘플이_아닌_공개_분석과_주인이_고른_단원은_선별_밖_파일을_열지_않는다() throws Exception {
        long owner = createUser("ux17s2");
        analysis(900005, owner, "public-not-sample", true, "DONE");
        analysis(900001, owner, "sample-custom", true, "DONE");
        for (long id : new long[] {900005, 900001}) {
            long unit = flowThroughUnselected(id);
            if (id == 900001) {
                jdbc.update("UPDATE analysis_flow_units SET source = 'CUSTOM' WHERE id = ?", unit);
            }
            mockMvc.perform(get("/api/analyses/" + id + "/flow-units"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.units.length()").value(0));
            mockMvc.perform(get("/api/analyses/" + id + "/flow-units/" + unit))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_037"));
            mockMvc.perform(get("/api/analyses/" + id + "/files/" + fileId(id, "C.java")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
        }
    }

    @Test
    void UX17_AC42_비공개로_되돌린_샘플은_통째로_404다() throws Exception {
        long owner = createUser("ux17s3");
        analysis(900001, owner, "sample", false, "DONE");
        flowThroughUnselected(900001);
        mockMvc.perform(get("/api/analyses/900001/files/" + fileId(900001, "C.java")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    @Test
    void UX17_AC42_대표_흐름과_같은_파일을_지나도_주인이_고른_단원은_가린다() throws Exception {
        long owner = createUser("ux17s4");
        analysis(900001, owner, "sample", true, "DONE");
        long route = flowThroughUnselected(900001);
        long custom = unit(900001, 2, "A.java", "C.java");
        jdbc.update("UPDATE analysis_flow_units SET source = 'CUSTOM' WHERE id = ?", custom);
        flowQuestion(900001, custom, "주인이 고른 단원의 질문", "해설");

        mockMvc.perform(get("/api/analyses/900001/flow-units"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.units[*].id").value(contains((int) route)));
        mockMvc.perform(get("/api/analyses/900001/flow-units/" + custom))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_037"));
        mockMvc.perform(get("/api/samples/900001/quiz").param("unitId", "" + custom))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.questions[*].question").value(not(hasItem("주인이 고른 단원의 질문"))));
    }

    @Test
    void UX17_AC42_흐름이_연_파일과_이름이_같은_숨은_파일이_있어도_문항을_준다() throws Exception {
        long owner = createUser("ux17s5");
        analysis(900001, owner, "sample", true, "DONE");
        long unit = flowThroughUnselected(900001);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (900001, 'other/C.java', 'service', SHA2(?, 256), FALSE)",
                TestBlobs.put(jdbc, "class Other {}"));

        mockMvc.perform(get("/api/samples/900001/quiz").param("unitId", "" + unit))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[*].question").value(contains("C.java가 저장하나요")));
    }
}
