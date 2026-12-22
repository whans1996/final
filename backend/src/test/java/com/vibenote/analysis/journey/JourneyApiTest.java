package com.vibenote.analysis.journey;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

/** UX-7 AC49~AC51 학습 길 진행 API. 회원({@code @ux7j.test})을 지우면 분석·진행이 CASCADE로 지워진다. */
class JourneyApiTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final String PATH = "/api/analyses/{id}/journey";

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@ux7j.test'");
    }

    private long user(String name) {
        return userService.signup(
                new SignupRequest(name + "@ux7j.test", "vibe1234", name, "BEGINNER"));
    }

    private String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    private long analysis(long userId, boolean isPublic) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, is_public, created_at) VALUES (?, ?, 'ZIP', 'todo-app',"
                        + " 'todo-app', 'BEGINNER', 'DONE', ?, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                isPublic,
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    private long file(long analysisId, String path) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, ?, 'controller', TRUE, SHA2(?, 256))",
                analysisId,
                path,
                TestBlobs.put(jdbc, "class A {}\n// " + path));
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ? AND path = ?",
                Long.class,
                analysisId,
                path);
    }

    /** 읽는 순서 파일 4개와 개념 2개를 가진 분석 */
    private long[] setup(long owner, boolean isPublic) {
        long id = analysis(owner, isPublic);
        long f1 = file(id, "a/A.java");
        long f2 = file(id, "a/B.java");
        long f3 = file(id, "a/C.java");
        long f4 = file(id, "a/D.java");
        StringBuilder order = new StringBuilder();
        for (long f : new long[] {f1, f2, f3, f4}) {
            if (order.length() > 0) order.append(',');
            order.append("{\"fileId\":")
                    .append(f)
                    .append(",\"path\":\"p")
                    .append(f)
                    .append("\",\"reason\":\"r\"}");
        }
        jdbc.update(
                "UPDATE analyses SET overview = ? WHERE id = ?",
                "{\"summary\":\"s\",\"techStack\":[],\"layers\":[],\"readingOrder\":["
                        + order
                        + "],\"apis\":[]}",
                id);
        List<Long> concepts =
                jdbc.queryForList(
                        "SELECT id FROM concepts WHERE status = 'PUBLISHED' ORDER BY id LIMIT 2",
                        Long.class);
        for (long c : concepts) {
            jdbc.update(
                    "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id) VALUES (?, ?,"
                            + " ?)",
                    id,
                    c,
                    f1);
        }
        return new long[] {id, f1, f2, f3, f4, concepts.get(0), concepts.get(1)};
    }

    @Test
    void UX7_AC49_처음에는_투어부터이고_단계별_진행과_다음_할_일을_준다() throws Exception {
        long me = user("j49");
        long[] s = setup(me, false);

        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read.tourDone").value(false))
                .andExpect(jsonPath("$.read.totalFiles").value(4))
                .andExpect(jsonPath("$.read.goal").value(3))
                .andExpect(jsonPath("$.organize.linked").value(2))
                .andExpect(jsonPath("$.organize.goal").value(2))
                .andExpect(jsonPath("$.solve.total").value(0))
                .andExpect(jsonPath("$.solve.done").value(true))
                .andExpect(jsonPath("$.speak.available").value(true))
                .andExpect(jsonPath("$.next.kind").value("TOUR"));
    }

    @Test
    void UX7_AC49_AC50_투어와_파일_읽음을_남기면_다음_할_일이_파일_개념_면접_순으로_바뀐다() throws Exception {
        long me = user("j50");
        long[] s = setup(me, false);

        // 투어 완료 (두 번 불러도 같음)
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(put(PATH + "/tour", s[0]).header("Authorization", bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.read.tourDone").value(true))
                    .andExpect(jsonPath("$.next.kind").value("FILE"))
                    .andExpect(jsonPath("$.next.targetId").value(s[1]));
        }
        // 파일 3개 읽음 (같은 파일 두 번은 한 번)
        for (long f : new long[] {s[1], s[1], s[2], s[3]}) {
            mockMvc.perform(
                            put(PATH + "/files/{fileId}", s[0], f)
                                    .header("Authorization", bearer(me))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"read\":true}"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.read.readFiles").value(3))
                .andExpect(jsonPath("$.read.done").value(true))
                .andExpect(jsonPath("$.next.kind").value("CONCEPT"))
                .andExpect(jsonPath("$.next.targetId").value(s[5]));

        // 개념 카드 두 장을 읽으면 정리 끝 → 면접 질문(없음)으로
        for (long c : new long[] {s[5], s[6]}) {
            jdbc.update(
                    "INSERT INTO learning_reads (user_id, concept_id, day) VALUES (?, ?, ?)",
                    me,
                    c,
                    LocalDate.now(KST));
        }
        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.organize.checked").value(2))
                .andExpect(jsonPath("$.organize.done").value(true))
                .andExpect(jsonPath("$.next.kind").value("INTERVIEW"));

        // 읽음 취소
        mockMvc.perform(
                        put(PATH + "/files/{fileId}", s[0], s[3])
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"read\":false}"))
                .andExpect(jsonPath("$.read.readFiles").value(2))
                .andExpect(jsonPath("$.next.kind").value("FILE"))
                .andExpect(jsonPath("$.next.targetId").value(s[3]));
    }

    @Test
    void UX7_AC49_읽기_완료는_읽는_순서_앞_3개로만_보고_다음_파일도_그_안에서_고른다() throws Exception {
        long me = user("j49f");
        long[] s = setup(me, false);
        mockMvc.perform(put(PATH + "/tour", s[0]).header("Authorization", bearer(me)))
                .andExpect(status().isOk());
        // 순서 A·B·C·D 중 뒤 셋(B·C·D)만 읽어도 앞 3개(A·B·C) 중 A가 남아 읽기는 끝나지 않는다 (PR #561 Codex)
        for (long f : new long[] {s[2], s[3], s[4]}) {
            mockMvc.perform(
                            put(PATH + "/files/{fileId}", s[0], f)
                                    .header("Authorization", bearer(me))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"read\":true}"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.read.readFiles").value(2))
                .andExpect(jsonPath("$.read.goal").value(3))
                .andExpect(jsonPath("$.read.done").value(false))
                .andExpect(jsonPath("$.next.kind").value("FILE"))
                .andExpect(jsonPath("$.next.targetId").value(s[1]));
    }

    @Test
    void UX7_AC51_비밀_링크로_연_남의_비공개_분석도_토큰을_보내면_진행을_보고_남긴다() throws Exception {
        long owner = user("j51so");
        long other = user("j51sx");
        long[] s = setup(owner, false);
        String json =
                mockMvc.perform(
                                post("/api/analyses/{id}/share-links", s[0])
                                        .header("Authorization", bearer(owner))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"expiresInDays\":7}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String token = JsonPath.read(json, "$.token");

        // 토큰 없이는 볼 수 없다
        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        mockMvc.perform(
                        get(PATH, s[0])
                                .header("Authorization", bearer(other))
                                .header("X-Share-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read.tourDone").value(false));
        mockMvc.perform(
                        put(PATH + "/tour", s[0])
                                .header("Authorization", bearer(other))
                                .header("X-Share-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read.tourDone").value(true));
        mockMvc.perform(
                        put(PATH + "/files/{fileId}", s[0], s[1])
                                .header("Authorization", bearer(other))
                                .header("X-Share-Token", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"read\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read.readFileIds[0]").value(s[1]));
        // 주인 진행에는 섞이지 않는다
        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(owner)))
                .andExpect(jsonPath("$.read.tourDone").value(false))
                .andExpect(jsonPath("$.read.readFileIds.length()").value(0));
    }

    @Test
    void UX7_AC49_분석에서_뺀_파일은_읽기_목표와_다음_파일에서_빠진다() throws Exception {
        long me = user("j49s");
        long[] s = setup(me, false);
        mockMvc.perform(put(PATH + "/tour", s[0]).header("Authorization", bearer(me)))
                .andExpect(status().isOk());
        // 읽는 순서 4개 중 첫 두 파일을 분석에서 뺀다 (개요는 그대로)
        jdbc.update("UPDATE analysis_files SET selected = FALSE WHERE id IN (?, ?)", s[1], s[2]);

        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.read.totalFiles").value(2))
                .andExpect(jsonPath("$.read.goal").value(2))
                .andExpect(jsonPath("$.next.kind").value("FILE"))
                .andExpect(jsonPath("$.next.targetId").value(s[3]));
        for (long f : new long[] {s[3], s[4]}) {
            mockMvc.perform(
                            put(PATH + "/files/{fileId}", s[0], f)
                                    .header("Authorization", bearer(me))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"read\":true}"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.read.readFiles").value(2))
                .andExpect(jsonPath("$.read.done").value(true));
    }

    @Test
    void UX7_AC49_퀴즈가_있으면_전체_제출_전까지_풀기가_남는다() throws Exception {
        long me = user("j49q");
        long[] s = setup(me, false);
        jdbc.update("INSERT INTO quizzes (analysis_id) VALUES (?)", s[0]);
        long quiz =
                jdbc.queryForObject(
                        "SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, s[0]);
        for (int i = 0; i < 2; i++) {
            jdbc.update(
                    "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices,"
                            + " answer_index) VALUES (?, ?, 'Q', '[\"a\",\"b\",\"c\",\"d\"]', 0)",
                    quiz,
                    s[5]);
        }
        long question =
                jdbc.queryForObject(
                        "SELECT MIN(id) FROM quiz_questions WHERE quiz_id = ?", Long.class, quiz);
        jdbc.update(
                "INSERT INTO quiz_attempts (quiz_id, user_id, score, total, partial) VALUES (?, ?,"
                        + " 1, 1, TRUE)",
                quiz,
                me);
        long attempt =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM quiz_attempts WHERE quiz_id = ?", Long.class, quiz);
        jdbc.update(
                "INSERT INTO quiz_answers (attempt_id, question_id, selected_index, is_correct)"
                        + " VALUES (?, ?, 0, TRUE)",
                attempt,
                question);

        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.solve.total").value(2))
                .andExpect(jsonPath("$.solve.answered").value(1))
                .andExpect(jsonPath("$.solve.submitted").value(false))
                .andExpect(jsonPath("$.solve.done").value(false));
    }

    // ── TR-1 AC5 (#559): 퀴즈 생성이 실패해 문항이 0개면 풀기를 끝난 것으로 보이지 않는다 ──

    @Test
    void TR1_AC5_퀴즈_생성_실패면_풀기가_끝나지_않고_실패와_남은_다시_만들기를_준다() throws Exception {
        long me = user("j559a");
        long[] s = setup(me, false);
        jdbc.update("UPDATE analyses SET quiz_status = 'FAILED' WHERE id = ?", s[0]);

        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.solve.total").value(0))
                .andExpect(jsonPath("$.solve.failed").value(true))
                .andExpect(jsonPath("$.solve.retryLeft").value(3))
                .andExpect(jsonPath("$.solve.done").value(false));
    }

    @Test
    void TR1_AC5_읽기_정리를_마치면_다음_할_일이_퀴즈_다시_만들기다() throws Exception {
        long me = user("j559b");
        long[] s = setup(me, false);
        finishReadAndOrganize(me, s);
        jdbc.update("UPDATE analyses SET quiz_status = 'FAILED' WHERE id = ?", s[0]);

        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.next.kind").value("QUIZ_FAILED"));
    }

    @Test
    void TR1_AC5_다시_만들기를_다_썼으면_실패로_남기되_여정을_막지_않는다() throws Exception {
        long me = user("j559c");
        long[] s = setup(me, false);
        finishReadAndOrganize(me, s);
        jdbc.update(
                "UPDATE analyses SET quiz_status = 'FAILED', quiz_regenerations = 3 WHERE id = ?",
                s[0]);

        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.solve.failed").value(true))
                .andExpect(jsonPath("$.solve.retryLeft").value(0))
                .andExpect(jsonPath("$.solve.done").value(false))
                .andExpect(jsonPath("$.next.kind").value("INTERVIEW"));
    }

    @Test
    void TR1_AC5_퀴즈가_아직_없고_실패도_아니면_지금처럼_풀기를_넘긴다() throws Exception {
        long me = user("j559d");
        long[] s = setup(me, false);

        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.solve.failed").value(false))
                .andExpect(jsonPath("$.solve.done").value(true));
    }

    @Test
    void UX7_AC51_남의_공개_분석은_내_진행이고_주인_진행과_섞이지_않으며_말하기는_없다() throws Exception {
        long owner = user("j51o");
        long other = user("j51x");
        long[] s = setup(owner, true);
        mockMvc.perform(put(PATH + "/tour", s[0]).header("Authorization", bearer(owner)))
                .andExpect(status().isOk());

        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read.tourDone").value(false))
                .andExpect(jsonPath("$.speak.available").value(false))
                .andExpect(jsonPath("$.speak.done").value(true));
        mockMvc.perform(
                        put(PATH + "/files/{fileId}", s[0], s[1])
                                .header("Authorization", bearer(other))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"read\":true}"))
                .andExpect(jsonPath("$.read.readFiles").value(1));
        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(owner)))
                .andExpect(jsonPath("$.read.tourDone").value(true))
                .andExpect(jsonPath("$.read.readFiles").value(0));
    }

    @Test
    void UX7_AC51_남의_공개_분석에_퀴즈가_있어도_방문자는_풀기가_없고_다음_할_일이_퀴즈가_아니다() throws Exception {
        long owner = user("j51qo");
        long other = user("j51qx");
        long[] s = setup(owner, true);
        jdbc.update("INSERT INTO quizzes (analysis_id) VALUES (?)", s[0]);
        long quiz =
                jdbc.queryForObject(
                        "SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, s[0]);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices,"
                        + " answer_index) VALUES (?, ?, 'Q', '[\"a\",\"b\",\"c\",\"d\"]', 0)",
                quiz,
                s[5]);

        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solve.available").value(false))
                .andExpect(jsonPath("$.solve.total").value(0))
                .andExpect(jsonPath("$.solve.done").value(true))
                .andExpect(jsonPath("$.next.kind").value(org.hamcrest.Matchers.not("QUIZ")));
        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(owner)))
                .andExpect(jsonPath("$.solve.available").value(true))
                .andExpect(jsonPath("$.solve.total").value(1));
    }

    @Test
    void UX7_AC51_볼_수_없는_분석은_404이고_로그인이_필요하다() throws Exception {
        long owner = user("j51p");
        long other = user("j51q");
        long[] s = setup(owner, false);
        mockMvc.perform(get(PATH, s[0]).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(put(PATH + "/tour", s[0]).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(PATH, s[0])).andExpect(status().isUnauthorized());
        mockMvc.perform(
                        put(PATH + "/files/{fileId}", s[0], s[1])
                                .header("Authorization", bearer(owner))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    /** 투어·앞 파일 3개 읽음·개념 2장 읽음으로 읽기·정리를 끝낸다 (TR-1 AC5) */
    private void finishReadAndOrganize(long me, long[] s) throws Exception {
        mockMvc.perform(put(PATH + "/tour", s[0]).header("Authorization", bearer(me)))
                .andExpect(status().isOk());
        for (long f : new long[] {s[1], s[2], s[3]}) {
            mockMvc.perform(
                            put(PATH + "/files/{fileId}", s[0], f)
                                    .header("Authorization", bearer(me))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"read\":true}"))
                    .andExpect(status().isOk());
        }
        for (long c : new long[] {s[5], s[6]}) {
            jdbc.update(
                    "INSERT INTO learning_reads (user_id, concept_id, day) VALUES (?, ?, ?)",
                    me,
                    c,
                    LocalDate.now(KST));
        }
    }
}
