package com.vibenote.analysis;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

/** UC-8 L2 분석별 학습 경로 API (docs/specs/UC-8-learning-path.md AC1~AC5). */
class LearningPathApiTest extends AnalysisTestSupport {

    @AfterEach
    void cleanUpConcepts() {
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'uc8-test-%'");
    }

    private long concept(String name, String difficulty, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source,"
                        + " wish_count, avg_rating) VALUES (?, 'spring', ?, '요약', ?, 'SEED', 0, 0)",
                "uc8-test-" + name,
                difficulty,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long concept(String name, String difficulty) {
        return concept(name, difficulty, "PUBLISHED");
    }

    private void prereq(long conceptId, long prereqId) {
        jdbc.update(
                "INSERT INTO concept_prerequisites (concept_id, prereq_id) VALUES (?, ?)",
                conceptId,
                prereqId);
    }

    private long file(long analysisId, String path) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash) VALUES (?, ?,"
                        + " 'service', SHA2(?, 256))",
                analysisId,
                path,
                TestBlobs.put(jdbc, "x\n".repeat(40)));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void link(long analysisId, long conceptId, Long fileId, String hint) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint)"
                        + " VALUES (?, ?, ?, ?)",
                analysisId,
                conceptId,
                fileId,
                hint);
    }

    private void learned(long userId, long conceptId) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, '2026-12-01', 'DONE', 'MANUAL', ?, 'CHECK')",
                userId,
                conceptId,
                LocalDateTime.of(2026, 12, 1, 9, 0));
    }

    @Test
    void UC8_AC1_내_코드_개념과_선수_개념을_선수_관계와_난이도로_정렬한다() throws Exception {
        long me = createUser("uc8ac1", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        long svc = file(id, "src/main/java/a/TodoService.java");
        long a = concept("A", "JUNIOR");
        long b = concept("B", "BEGINNER");
        long c = concept("C", "BEGINNER");
        prereq(a, c);
        link(id, a, svc, "L3-L9");
        link(id, b, null, null);

        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.steps[*].concept.id")
                                .value(contains((int) c, (int) b, (int) a)))
                .andExpect(jsonPath("$.steps[*].stage").value(contains(1, 1, 2)))
                .andExpect(jsonPath("$.steps[0].origin").value("PREREQ"))
                .andExpect(jsonPath("$.steps[0].filePath").isEmpty())
                .andExpect(jsonPath("$.steps[2].origin").value("CODE"))
                .andExpect(jsonPath("$.steps[2].fileId").value(svc))
                .andExpect(
                        jsonPath("$.steps[2].filePath").value("src/main/java/a/TodoService.java"))
                .andExpect(jsonPath("$.steps[2].lineHint").value("L3-L9"))
                .andExpect(jsonPath("$.steps[2].startLine").value(3))
                .andExpect(jsonPath("$.steps[2].prerequisiteIds").value(contains((int) c)))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.nextConceptId").value(c));
    }

    @Test
    void UC8_AC2_선수는_깊이_3_공개_카드만이고_학습함_선수와_숨긴_연결은_빠진다() throws Exception {
        long me = createUser("uc8ac2", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        long top = concept("top", "SENIOR");
        long d1 = concept("d1", "JUNIOR");
        long d2 = concept("d2", "JUNIOR");
        long d3 = concept("d3", "BEGINNER");
        long d4 = concept("d4", "BEGINNER");
        long draft = concept("draft", "BEGINNER", "DRAFT");
        long done = concept("done", "BEGINNER");
        long hidden = concept("hidden", "BEGINNER");
        prereq(top, d1);
        prereq(d1, d2);
        prereq(d2, d3);
        prereq(d3, d4); // 깊이 4: 넣지 않는다
        prereq(top, draft);
        prereq(top, done);
        learned(me, done);
        link(id, top, null, null);
        link(id, hidden, null, null);
        jdbc.update(
                "UPDATE analysis_concepts SET hidden_at = NOW() WHERE analysis_id = ? AND"
                        + " concept_id = ?",
                id,
                hidden);

        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.steps[*].concept.id")
                                .value(contains((int) d3, (int) d2, (int) d1, (int) top)))
                .andExpect(jsonPath("$.steps[*].stage").value(contains(1, 2, 3, 4)));
    }

    @Test
    void UC8_AC3_상태는_보는_회원_기준이고_모두_학습함이면_다음이_없다() throws Exception {
        long me = createUser("uc8ac3", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        long x = concept("x", "BEGINNER");
        long y = concept("y", "JUNIOR");
        link(id, x, null, null);
        link(id, y, null, null);
        learned(me, x);

        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps[*].status").value(contains("LEARNED", "TODO")))
                .andExpect(jsonPath("$.nextConceptId").value(y))
                .andExpect(jsonPath("$.learned").value(1));

        // 비회원은 모두 TODO
        mockMvc.perform(get("/api/analyses/{id}/learning-path", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps[*].status").value(contains("TODO", "TODO")))
                .andExpect(jsonPath("$.nextConceptId").value(x));

        learned(me, y);
        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextConceptId").isEmpty())
                .andExpect(jsonPath("$.learned").value(2));
    }

    private void completedAt(long analysisId, String at) {
        jdbc.update("UPDATE analyses SET completed_at = ? WHERE id = ?", at, analysisId);
    }

    @Test
    void UC8_AC7_학습_요약의_다음_개념은_최근_완료_분석_중_다음이_있는_첫_분석의_단계다() throws Exception {
        long me = createUser("uc8ac7", "JUNIOR");
        mockMvc.perform(
                        get("/api/users/me/learning-summary")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextConcept").isEmpty());

        long older = insertAnalysis(me, "DONE", null, false, "older");
        long newest = insertAnalysis(me, "DONE", null, false, "newest");
        long failed = insertAnalysis(me, "FAILED", null, false, "failed");
        long deleted = insertAnalysis(me, "DONE", null, true, "deleted");
        completedAt(older, "2026-12-01 09:00:00");
        completedAt(newest, "2026-12-03 09:00:00");
        completedAt(deleted, "2026-12-05 09:00:00");
        long svc = file(older, "src/main/java/a/OrderService.java");
        long done = concept("done", "BEGINNER");
        long base = concept("base", "BEGINNER");
        long top = concept("top", "JUNIOR");
        long other = concept("other", "BEGINNER");
        prereq(top, base);
        learned(me, done);
        link(newest, done, null, null); // 가장 최근 분석은 모두 학습함 → 건너뜀
        link(older, top, svc, "L5-L9");
        link(failed, other, null, null);
        link(deleted, other, null, null);

        mockMvc.perform(
                        get("/api/users/me/learning-summary")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextConcept.analysisId").value(older))
                .andExpect(jsonPath("$.nextConcept.analysisTitle").value("older"))
                .andExpect(jsonPath("$.nextConcept.stage").value(1))
                .andExpect(jsonPath("$.nextConcept.concept.id").value(base))
                .andExpect(jsonPath("$.nextConcept.origin").value("PREREQ"))
                .andExpect(jsonPath("$.nextConcept.filePath").isEmpty());

        learned(me, base);
        mockMvc.perform(
                        get("/api/users/me/learning-summary")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextConcept.concept.id").value(top))
                .andExpect(jsonPath("$.nextConcept.origin").value("CODE"))
                .andExpect(
                        jsonPath("$.nextConcept.filePath")
                                .value("src/main/java/a/OrderService.java"))
                .andExpect(jsonPath("$.nextConcept.lineHint").value("L5-L9"));

        learned(me, top);
        mockMvc.perform(
                        get("/api/users/me/learning-summary")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextConcept").isEmpty());
    }

    @Test
    void UC8_AC2_선수는_가까운_것부터_10장까지이고_숨긴_연결의_개념도_다른_개념의_선수로는_들어온다() throws Exception {
        long me = createUser("uc8ac2b", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        long top = concept("cap-top", "SENIOR");
        link(id, top, null, null);
        for (int i = 0; i < 11; i++) {
            prereq(top, concept("cap-p" + i, "BEGINNER"));
        }

        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps[?(@.origin == 'PREREQ')]", hasSize(10)))
                .andExpect(jsonPath("$.steps[?(@.origin == 'CODE')]", hasSize(1)));

        // 숨긴 연결: 이 코드에는 없다고 했지만 카드는 공개 카드라 다른 개념의 선수로는 보인다
        long other = insertAnalysis(me, "DONE", null, false, "other");
        long hidden = concept("cap-hidden", "BEGINNER");
        long shown = concept("cap-shown", "JUNIOR");
        prereq(shown, hidden);
        link(other, hidden, null, null);
        link(other, shown, null, null);
        jdbc.update(
                "UPDATE analysis_concepts SET hidden_at = NOW() WHERE analysis_id = ? AND"
                        + " concept_id = ?",
                other,
                hidden);

        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", other)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.steps[*].concept.id")
                                .value(contains((int) hidden, (int) shown)))
                .andExpect(jsonPath("$.steps[*].origin").value(contains("PREREQ", "CODE")));
    }

    @Test
    void UC8_AC3_퀴즈가_필요한데_복습_체크만_했으면_읽음이다() throws Exception {
        long me = createUser("uc8ac3r", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        long r = concept("read", "BEGINNER");
        link(id, r, null, null);
        jdbc.update("INSERT INTO quizzes (analysis_id, created_at) VALUES (?, NOW())", id);
        long quiz = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation) VALUES (?, ?, '질문', '[\"a\", \"b\", \"c\", \"d\"]', 0,"
                        + " '해설')",
                quiz,
                r);
        learned(me, r); // 복습 체크 (퀴즈 문항은 아직 안 풂)

        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps[0].status").value("READ"))
                .andExpect(jsonPath("$.nextConceptId").value(r))
                .andExpect(jsonPath("$.learned").value(0));
    }

    @Test
    void UC8_AC4_순환이_있어도_카드는_한_번씩이고_개념이_없으면_빈_경로다() throws Exception {
        long me = createUser("uc8ac4", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        long empty = insertAnalysis(me, "DONE", null, false, "empty");
        long c = concept("c", "BEGINNER");
        long d = concept("d", "BEGINNER");
        prereq(c, d);
        prereq(d, c);
        link(id, c, null, null);

        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps", hasSize(2)))
                .andExpect(jsonPath("$.total").value(2));
        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", empty)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps", hasSize(0)))
                .andExpect(jsonPath("$.nextConceptId").isEmpty());
    }

    @Test
    void UC8_AC5_남의_비공개_분석은_404이고_비밀_링크_토큰과_공개_완료_분석은_비회원도_본다() throws Exception {
        long owner = createUser("uc8ac5a", "JUNIOR");
        long other = createUser("uc8ac5b", "JUNIOR");
        long id = insertAnalysis(owner, "DONE", null, false, "todo");
        link(id, concept("p", "BEGINNER"), null, null);

        mockMvc.perform(
                        get("/api/analyses/{id}/learning-path", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get("/api/analyses/{id}/learning-path", id))
                .andExpect(status().isNotFound());

        String json =
                mockMvc.perform(
                                post("/api/analyses/{id}/share-links", id)
                                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"expiresInDays\":7}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String token = objectMapper.readTree(json).path("token").asString();
        mockMvc.perform(get("/api/analyses/{id}/learning-path", id).header("X-Share-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps", hasSize(1)));

        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        mockMvc.perform(get("/api/analyses/{id}/learning-path", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps", hasSize(1)));
    }
}
