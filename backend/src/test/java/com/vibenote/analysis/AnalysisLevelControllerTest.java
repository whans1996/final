package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.level.ExplanationTarget;
import com.vibenote.analysis.level.LevelContent;
import com.vibenote.analysis.level.LevelMapper;
import com.vibenote.analysis.level.LevelRun;
import com.vibenote.analysis.level.LevelRunJob;
import com.vibenote.analysis.level.LevelRunService;
import com.vibenote.common.Level;
import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * WP-6 F3 수준 전환 API: AC2(요청·한도), AC5(수준 목록), AC6(수준 설명), AC8(취소 접수), AC10(검증 순서), AC12(한도 세기). 작업
 * 실행({@link LevelRunJob})은 가짜로 두어 접수·상태만 본다 (실행은 {@code LevelRunJobTest}).
 */
class AnalysisLevelControllerTest extends AnalysisTestSupport {

    @MockitoBean LevelRunJob job;

    @Autowired AnalysisService analysisService;
    @Autowired LevelRunService levelRunService;
    @Autowired LevelMapper levelMapper;

    /** 원래 수준 JUNIOR인 DONE 분석. 개요 요약 "할 일 앱". */
    private long doneAnalysis(long userId, boolean isPublic) {
        long id = insertAnalysis(userId, "DONE", null, false, "todo-app");
        jdbc.update(
                "UPDATE analyses SET level = 'JUNIOR', progress = 100, is_public = ?, overview ="
                        + " '{\"summary\":\"할 일 앱\",\"techStack\":[\"Spring\"],\"layers\":"
                        + "[{\"layer\":\"service\",\"role\":\"규칙\"}],\"readingOrder\":[],"
                        + "\"apis\":[]}' WHERE id = ?",
                isPublic,
                id);
        return id;
    }

    private long insertFile(long analysisId, String path, boolean selected, String summary) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                    + " summary, role, why_this_way) VALUES (?, ?, 'service', ?, SHA2(?, 256), ?,"
                    + " ?, ?)",
                analysisId,
                path,
                selected,
                TestBlobs.put(jdbc, "class X {}"),
                summary,
                summary == null ? null : "역할 " + path,
                summary == null ? null : "왜 " + path);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    private long insertFlow(long analysisId, String endpoint, String status) {
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, summary, steps,"
                        + " created_at, updated_at) VALUES (?, ?, ?, ?, ?, NOW(), NOW())",
                analysisId,
                endpoint,
                status,
                "DONE".equals(status) ? "흐름 요약" : null,
                "DONE".equals(status)
                        ? "[{\"no\":1,\"layer\":\"controller\",\"fileId\":null,\"path\":\"A.java\","
                                + "\"symbol\":\"A.create\",\"title\":\"요청 받기\","
                                + "\"description\":\"원래 설명\"}]"
                        : null);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_flows WHERE analysis_id = ?", Long.class, analysisId);
    }

    /**
     * 이 분석의 수준 전환 작업이 시작되지 않았는지 본다. 앞 테스트가 접수한 비동기 작업이 늦게 같은 목에 닿을 수 있어 anyLong()이 아니라 이 분석의 run
     * id로만 본다 (#404).
     */
    private void verifyNoRunFor(long analysisId) {
        java.util.List<Long> runIds =
                jdbc.queryForList(
                        "SELECT id FROM analysis_level_runs WHERE analysis_id = ?",
                        Long.class,
                        analysisId);
        verify(job, never()).run(org.mockito.ArgumentMatchers.longThat(runIds::contains));
    }

    private void insertRun(long analysisId, long userId, String level, String status, int done) {
        jdbc.update(
                "INSERT INTO analysis_level_runs (analysis_id, level, status, total_units,"
                        + " done_units, made_units, requested_by, requested_at) VALUES (?, ?, ?, 3,"
                        + " ?, ?, ?, ?)",
                analysisId,
                level,
                status,
                done,
                done,
                userId,
                LocalDateTime.now(KST).withNano(0));
    }

    private void insertExplanation(
            long analysisId, String level, String type, long targetId, String content) {
        jdbc.update(
                "INSERT INTO analysis_level_explanations (analysis_id, level, target_type,"
                        + " target_id, content, created_at) VALUES (?, ?, ?, ?, ?, NOW())",
                analysisId,
                level,
                type,
                targetId,
                content);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, Long userId)
            throws Exception {
        if (userId != null) {
            request.header(HttpHeaders.AUTHORIZATION, bearer(userId));
        }
        return mockMvc.perform(request);
    }

    private ResultActions requestLevel(long id, String level, Long userId, String body)
            throws Exception {
        MockHttpServletRequestBuilder request =
                post("/api/analyses/{id}/levels/{level}", id, level);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return perform(request, userId);
    }

    private Map<String, Object> runRow(long analysisId, String level) {
        return jdbc.queryForMap(
                "SELECT * FROM analysis_level_runs WHERE analysis_id = ? AND level = ?",
                analysisId,
                level);
    }

    private static final String SHARE_HEADER = "X-Share-Token";

    private String shareToken(long analysisId, long ownerId) throws Exception {
        String json =
                perform(
                                post("/api/analyses/{id}/share-links", analysisId)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"expiresInDays\":7}"),
                                ownerId)
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(json).path("token").asString();
    }

    private long analysisUsed(long userId) throws Exception {
        String body =
                perform(get("/api/users/me/ai-usage"), userId)
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(body).path("items").get(0).path("used").asLong();
    }

    // ───────────── AC2 ─────────────

    @Test
    void AC2_주인이_다른_수준을_요청하면_202이고_단위_수와_한도_1회() throws Exception {
        long userId = createUser("wp6ac2", "JUNIOR");
        long id = doneAnalysis(userId, false);
        long focus = insertFile(id, "src/A.java", true, "A 설명");
        insertFile(id, "src/B.java", true, "B 설명");
        insertFile(id, "src/C.java", true, null); // 설명 없는 파일은 단위가 아니다
        insertFile(id, "src/util/D.java", false, "요청 시 설명"); // F-28b로 설명한 선별 밖 파일
        insertFlow(id, "POST /api/todos", "DONE");
        insertFlow(id, "GET /api/todos", "FAILED");
        long before = analysisUsed(userId);

        requestLevel(id, "SENIOR", userId, "{\"focusFileId\":" + focus + "}")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.level").value("SENIOR"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.doneUnits").value(0))
                .andExpect(jsonPath("$.failedUnits").value(0))
                .andExpect(jsonPath("$.totalUnits").value(1 + 3 + 1))
                .andExpect(jsonPath("$.errorCode").value(nullValue()))
                .andExpect(jsonPath("$.requestedAt").isNotEmpty())
                .andExpect(jsonPath("$.finishedAt").value(nullValue()));

        Map<String, Object> row = runRow(id, "SENIOR");
        assertThat(row.get("status")).isEqualTo("PENDING");
        assertThat(row.get("focus_file_id")).isEqualTo(focus);
        assertThat(row.get("requested_by")).isEqualTo(userId);
        verify(job, timeout(2000).times(1)).run((Long) row.get("id"));
        assertThat(analysisUsed(userId)).isEqualTo(before + 1);
    }

    @Test
    void AC2_본문_없이도_요청할_수_있다() throws Exception {
        long userId = createUser("wp6ac2b", "JUNIOR");
        long id = doneAnalysis(userId, false);

        requestLevel(id, "BEGINNER", userId, null)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.totalUnits").value(1));
        assertThat(runRow(id, "BEGINNER").get("focus_file_id")).isNull();
    }

    // ───────────── AC5 ─────────────

    @Test
    void AC5_수준_3개를_순서대로_주고_주인만_canRequest() throws Exception {
        long userId = createUser("wp6ac5", "JUNIOR");
        long other = createUser("wp6ac5o", "JUNIOR");
        long id = doneAnalysis(userId, true);
        insertRun(id, userId, "BEGINNER", "DONE", 3);
        // #465: DONE은 지금 단위 수로 답하므로 개요 1 + 설명 있는 파일 2개를 모두 만든 상태로 둔다
        long a = insertFile(id, "src/A.java", true, "A 설명");
        long b = insertFile(id, "src/B.java", true, "B 설명");
        insertExplanation(id, "BEGINNER", "OVERVIEW", id, "{\"summary\":\"입문 개요\"}");
        insertExplanation(id, "BEGINNER", "FILE", a, "{\"summary\":\"입문 A\"}");
        insertExplanation(id, "BEGINNER", "FILE", b, "{\"summary\":\"입문 B\"}");

        perform(get("/api/analyses/{id}/levels", id), userId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalLevel").value("JUNIOR"))
                .andExpect(jsonPath("$.canRequest").value(true))
                .andExpect(jsonPath("$.levels.length()").value(3))
                .andExpect(jsonPath("$.levels[0].level").value("BEGINNER"))
                .andExpect(jsonPath("$.levels[0].status").value("DONE"))
                .andExpect(jsonPath("$.levels[0].doneUnits").value(3))
                .andExpect(jsonPath("$.levels[0].totalUnits").value(3))
                .andExpect(jsonPath("$.levels[1].level").value("JUNIOR"))
                .andExpect(jsonPath("$.levels[1].status").value("ORIGINAL"))
                .andExpect(jsonPath("$.levels[1].requestedAt").value(nullValue()))
                .andExpect(jsonPath("$.levels[2].level").value("SENIOR"))
                .andExpect(jsonPath("$.levels[2].status").value("NONE"));

        perform(get("/api/analyses/{id}/levels", id), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canRequest").value(false));
        perform(get("/api/analyses/{id}/levels", id), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canRequest").value(false))
                .andExpect(jsonPath("$.levels[0].status").value("DONE"));
    }

    @Test
    void AC5_한도가_없으면_canRequest_false_비공개_남의_분석은_404() throws Exception {
        long userId = createUser("wp6ac5l", "JUNIOR");
        long other = createUser("wp6ac5lo", "JUNIOR");
        long id = doneAnalysis(userId, false);
        for (int i = 0; i < 4; i++) {
            insertAnalysis(userId, "DONE", null, false, "used" + i);
        }

        perform(get("/api/analyses/{id}/levels", id), userId)
                .andExpect(jsonPath("$.canRequest").value(false));
        perform(get("/api/analyses/{id}/levels", id), other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        perform(get("/api/analyses/{id}/levels", id), null).andExpect(status().isNotFound());
    }

    // ───────────── AC6 ─────────────

    @Test
    void AC6_만든_수준은_만든_단위만_주고_남에게는_선별_파일만() throws Exception {
        long userId = createUser("wp6ac6", "JUNIOR");
        long other = createUser("wp6ac6o", "JUNIOR");
        long id = doneAnalysis(userId, true);
        long a = insertFile(id, "src/A.java", true, "A 설명");
        insertFile(id, "src/B.java", true, "B 설명");
        long d = insertFile(id, "src/util/D.java", false, "D 설명");
        long flow = insertFlow(id, "POST /api/todos", "DONE");
        insertRun(id, userId, "SENIOR", "RUNNING", 4);
        insertExplanation(
                id,
                "SENIOR",
                "OVERVIEW",
                id,
                "{\"summary\":\"숙련 개요\",\"layers\":[{\"layer\":\"service\",\"role\":\"경계\"}],"
                        + "\"readingOrder\":[]}");
        insertExplanation(
                id,
                "SENIOR",
                "FILE",
                a,
                "{\"role\":\"숙련 역할\",\"summary\":\"숙련 A\",\"whyThisWay\":\"숙련 왜\","
                        + "\"commonMisconception\":null}");
        insertExplanation(
                id,
                "SENIOR",
                "FILE",
                d,
                "{\"role\":\"숙련 역할 D\",\"summary\":\"숙련 D\",\"whyThisWay\":null,"
                        + "\"commonMisconception\":null}");
        insertExplanation(
                id,
                "SENIOR",
                "FLOW",
                flow,
                "{\"summary\":\"숙련 흐름\",\"steps\":[{\"title\":\"입구\",\"description\":\"숙련 단계\"}]}");

        perform(get("/api/analyses/{id}/explanations", id).param("level", "SENIOR"), userId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value("SENIOR"))
                .andExpect(jsonPath("$.status").value("RUNNING"))
                .andExpect(jsonPath("$.overview.summary.text").value("숙련 개요"))
                .andExpect(jsonPath("$.overview.layers[0].role").value("경계"))
                .andExpect(jsonPath("$.files.length()").value(2))
                .andExpect(jsonPath("$.files[0].fileId").value(a))
                .andExpect(jsonPath("$.files[0].path").value("src/A.java"))
                .andExpect(jsonPath("$.files[0].role").value("숙련 역할"))
                .andExpect(jsonPath("$.files[0].summary.text").value("숙련 A"))
                .andExpect(jsonPath("$.files[0].whyThisWay.text").value("숙련 왜"))
                .andExpect(jsonPath("$.files[0].commonMisconception").value(nullValue()))
                .andExpect(jsonPath("$.files[1].fileId").value(d))
                .andExpect(jsonPath("$.flows.length()").value(1))
                .andExpect(jsonPath("$.flows[0].flowId").value(flow))
                .andExpect(jsonPath("$.flows[0].endpoint").value("POST /api/todos"))
                .andExpect(jsonPath("$.flows[0].summary.text").value("숙련 흐름"))
                .andExpect(jsonPath("$.flows[0].steps[0].layer").value("controller"))
                .andExpect(jsonPath("$.flows[0].steps[0].path").value("A.java"))
                .andExpect(jsonPath("$.flows[0].steps[0].symbol").value("A.create"))
                .andExpect(jsonPath("$.flows[0].steps[0].title").value("입구"))
                .andExpect(jsonPath("$.flows[0].steps[0].description.text").value("숙련 단계"));

        // 남·비회원에게는 선별 밖 파일 D가 빠진다 (WP-1 V2)
        perform(get("/api/analyses/{id}/explanations", id).param("level", "SENIOR"), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files.length()").value(1))
                .andExpect(jsonPath("$.files[0].fileId").value(a));
        perform(get("/api/analyses/{id}/explanations", id).param("level", "SENIOR"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files.length()").value(1));
    }

    @Test
    void AC6_level을_빼거나_원래_수준이면_기존_설명을_같은_모양으로() throws Exception {
        long userId = createUser("wp6ac6r", "JUNIOR");
        long id = doneAnalysis(userId, false);
        long a = insertFile(id, "src/A.java", true, "A 설명");
        insertFile(id, "src/B.java", true, null);
        insertFile(id, "src/util/D.java", false, "D 설명");
        insertFlow(id, "POST /api/todos", "DONE");
        insertFlow(id, "GET /api/todos", "FAILED");

        for (String level : new String[] {null, "JUNIOR"}) {
            MockHttpServletRequestBuilder request = get("/api/analyses/{id}/explanations", id);
            if (level != null) {
                request.param("level", level);
            }
            perform(request, userId)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.level").value("JUNIOR"))
                    .andExpect(jsonPath("$.status").value("ORIGINAL"))
                    .andExpect(jsonPath("$.overview.summary.text").value("할 일 앱"))
                    .andExpect(jsonPath("$.overview.layers[0].role").value("규칙"))
                    .andExpect(jsonPath("$.files.length()").value(2))
                    .andExpect(jsonPath("$.files[0].fileId").value(a))
                    .andExpect(jsonPath("$.files[0].role").value("역할 src/A.java"))
                    .andExpect(jsonPath("$.files[0].summary.text").value("A 설명"))
                    .andExpect(jsonPath("$.files[0].whyThisWay.text").value("왜 src/A.java"))
                    .andExpect(jsonPath("$.flows.length()").value(1))
                    .andExpect(jsonPath("$.flows[0].summary.text").value("흐름 요약"))
                    .andExpect(jsonPath("$.flows[0].steps[0].title").value("요청 받기"))
                    .andExpect(jsonPath("$.flows[0].steps[0].description.text").value("원래 설명"));
        }
    }

    @Test
    void AC6_작업이_없는_수준은_NONE과_빈_목록_level_형식이_틀리면_400() throws Exception {
        long userId = createUser("wp6ac6n", "JUNIOR");
        long id = doneAnalysis(userId, false);
        insertFile(id, "src/A.java", true, "A 설명");

        perform(get("/api/analyses/{id}/explanations", id).param("level", "BEGINNER"), userId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NONE"))
                .andExpect(jsonPath("$.overview").value(nullValue()))
                .andExpect(jsonPath("$.files.length()").value(0))
                .andExpect(jsonPath("$.flows.length()").value(0));
        perform(get("/api/analyses/{id}/explanations", id).param("level", "EXPERT"), userId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
    }

    @Test
    void AC5_AC6_비밀_링크_열람자는_비공개_분석의_수준과_선별_파일만_본다() throws Exception {
        long userId = createUser("wp6link", "JUNIOR");
        long id = doneAnalysis(userId, false);
        long shown = insertFile(id, "src/A.java", true, "A 설명");
        long hidden = insertFile(id, "src/B.java", false, "B 설명");
        insertRun(id, userId, "SENIOR", "DONE", 3);
        insertExplanation(id, "SENIOR", "FILE", shown, "{\"summary\":\"숙련 A\"}");
        insertExplanation(id, "SENIOR", "FILE", hidden, "{\"summary\":\"숙련 B\"}");
        String token = shareToken(id, userId);

        mockMvc.perform(get("/api/analyses/{id}/levels", id).header(SHARE_HEADER, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canRequest").value(false))
                .andExpect(jsonPath("$.levels[2].status").value("DONE"));
        mockMvc.perform(
                        get("/api/analyses/{id}/explanations", id)
                                .param("level", "SENIOR")
                                .header(SHARE_HEADER, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files.length()").value(1))
                .andExpect(jsonPath("$.files[0].fileId").value(shown));
        perform(get("/api/analyses/{id}/levels", id), null).andExpect(status().isNotFound());
        perform(get("/api/analyses/{id}/explanations", id).param("level", "SENIOR"), null)
                .andExpect(status().isNotFound());
    }

    // ───────────── AC8 ─────────────

    @Test
    void AC8_진행_중인_작업을_취소하면_204_CANCELED() throws Exception {
        long userId = createUser("wp6ac8", "JUNIOR");
        long id = doneAnalysis(userId, false);
        insertRun(id, userId, "SENIOR", "RUNNING", 0);

        perform(delete("/api/analyses/{id}/levels/{level}", id, "SENIOR"), userId)
                .andExpect(status().isNoContent());

        Map<String, Object> row = runRow(id, "SENIOR");
        assertThat(row.get("status")).isEqualTo("CANCELED");
        assertThat(row.get("finished_at")).isNotNull();
    }

    // ───────────── AC9 ─────────────

    @Test
    void AC9_FAILED_수준을_다시_요청하면_같은_행을_쓰고_만든_수부터() throws Exception {
        long userId = createUser("wp6ac9", "JUNIOR");
        long id = doneAnalysis(userId, false);
        long a = insertFile(id, "src/A.java", true, "A 설명");
        insertFile(id, "src/B.java", true, "B 설명");
        insertRun(id, userId, "SENIOR", "FAILED", 0);
        jdbc.update(
                "UPDATE analysis_level_runs SET error_code = 'LLM_502', requested_at = ? WHERE"
                        + " analysis_id = ?",
                LocalDateTime.now(KST).minusDays(1),
                id);
        long runId = (Long) runRow(id, "SENIOR").get("id");
        insertExplanation(id, "SENIOR", "OVERVIEW", id, "{\"summary\":\"숙련 개요\"}");
        insertExplanation(id, "SENIOR", "FILE", a, "{\"summary\":\"숙련 A\"}");
        long before = analysisUsed(userId);

        requestLevel(id, "SENIOR", userId, null)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalUnits").value(3))
                .andExpect(jsonPath("$.doneUnits").value(2))
                .andExpect(jsonPath("$.errorCode").value(nullValue()));

        Map<String, Object> row = runRow(id, "SENIOR");
        assertThat(row.get("id")).isEqualTo(runId);
        assertThat(row.get("made_units")).isEqualTo(0);
        assertThat(((LocalDateTime) row.get("requested_at")).toLocalDate())
                .isEqualTo(LocalDateTime.now(KST).toLocalDate());
        assertThat(analysisUsed(userId)).isEqualTo(before + 1);
    }

    @Test
    void AC8_분석을_삭제하면_진행_중인_수준_작업은_CANCELED() throws Exception {
        long userId = createUser("wp6ac8d", "JUNIOR");
        long id = doneAnalysis(userId, false);
        insertRun(id, userId, "SENIOR", "RUNNING", 0);

        perform(delete("/api/analyses/{id}", id), userId).andExpect(status().isNoContent());

        Map<String, Object> row = runRow(id, "SENIOR");
        assertThat(row.get("status")).isEqualTo("CANCELED");
        assertThat(row.get("finished_at")).isNotNull();
        assertThat(analysisUsed(userId)).isEqualTo(1);
    }

    @Test
    void AC9_같은_날_만든_단위가_있는_취소를_다시_요청하면_차감을_이어_가_바로_취소해도_남는다() throws Exception {
        long userId = createUser("wp6ac9c", "JUNIOR");
        long id = doneAnalysis(userId, false);
        insertFile(id, "src/A.java", true, "A 설명");
        insertFile(id, "src/B.java", true, "B 설명");
        insertRun(id, userId, "SENIOR", "CANCELED", 1);
        long attempt = ((Number) runRow(id, "SENIOR").get("attempt")).longValue();
        insertExplanation(id, "SENIOR", "OVERVIEW", id, "{\"summary\":\"숙련 개요\"}");
        long before = analysisUsed(userId);

        requestLevel(id, "SENIOR", userId, null)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.doneUnits").value(1));
        Map<String, Object> row = runRow(id, "SENIOR");
        assertThat(row.get("made_units")).isEqualTo(1);
        assertThat(((Number) row.get("attempt")).longValue()).isEqualTo(attempt + 1);
        assertThat(analysisUsed(userId)).isEqualTo(before);

        perform(delete("/api/analyses/{id}/levels/{level}", id, "SENIOR"), userId)
                .andExpect(status().isNoContent());
        assertThat(analysisUsed(userId)).isEqualTo(before);
    }

    @Test
    void AC9_빠진_단위가_없으면_한도를_쓰지_않고_DONE() throws Exception {
        long userId = createUser("wp6ac9d", "JUNIOR");
        long id = doneAnalysis(userId, false);
        long a = insertFile(id, "src/A.java", true, "A 설명");
        insertRun(id, userId, "SENIOR", "FAILED", 0);
        insertExplanation(id, "SENIOR", "OVERVIEW", id, "{\"summary\":\"숙련 개요\"}");
        insertExplanation(id, "SENIOR", "FILE", a, "{\"summary\":\"숙련 A\"}");
        long before = analysisUsed(userId);

        requestLevel(id, "SENIOR", userId, null)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.doneUnits").value(2));

        assertThat(analysisUsed(userId)).isEqualTo(before);
        verifyNoRunFor(id);
    }

    // ───────────── AC10 ─────────────

    @Test
    void AC10_검증_순서() throws Exception {
        long userId = createUser("wp6ac10", "JUNIOR");
        long other = createUser("wp6ac10o", "JUNIOR");
        long id = doneAnalysis(userId, true);
        long noSummary = insertFile(id, "src/C.java", true, null);

        requestLevel(id, "SENIOR", null, null).andExpect(status().isUnauthorized());
        requestLevel(id, "SENIOR", other, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        requestLevel(999_999_999L, "SENIOR", userId, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        requestLevel(id, "EXPERT", other, null).andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        requestLevel(id, "EXPERT", userId, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        requestLevel(id, "JUNIOR", userId, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_015"));
        requestLevel(id, "SENIOR", userId, "{\"focusFileId\":" + noSummary + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));

        insertRun(id, userId, "BEGINNER", "RUNNING", 0);
        requestLevel(id, "BEGINNER", userId, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_015"));
        requestLevel(id, "SENIOR", userId, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_016"));
        jdbc.update(
                "UPDATE analysis_level_runs SET status = 'DONE' WHERE analysis_id = ? AND level ="
                        + " 'BEGINNER'",
                id);
        // #465: 빠진 단위가 없는 DONE만 015 (단위는 개요 1개)
        insertExplanation(id, "BEGINNER", "OVERVIEW", id, "{\"summary\":\"입문 개요\"}");
        requestLevel(id, "BEGINNER", userId, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_015"));
        verifyNoRunFor(id);
    }

    @Test
    void AC10_진행_중_분석은_409_014_삭제한_분석은_404_한도는_429() throws Exception {
        long userId = createUser("wp6ac10b", "JUNIOR");
        long running = insertAnalysis(userId, "EXPLAINING", null, false, "running");
        requestLevel(running, "SENIOR", userId, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_014"));
        long deleted = insertAnalysis(userId, "DONE", null, true, "deleted");
        requestLevel(deleted, "SENIOR", userId, null)
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));

        long id = doneAnalysis(userId, false);
        for (int i = 0; i < 2; i++) {
            insertAnalysis(userId, "DONE", null, false, "used" + i);
        }
        requestLevel(id, "SENIOR", userId, null)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_429"));
    }

    @Test
    void AC10_취소할_작업이_없으면_409_017() throws Exception {
        long userId = createUser("wp6ac10c", "JUNIOR");
        long other = createUser("wp6ac10co", "JUNIOR");
        long id = doneAnalysis(userId, true);
        insertRun(id, userId, "BEGINNER", "DONE", 3);

        for (String level : new String[] {"BEGINNER", "JUNIOR", "SENIOR"}) {
            perform(delete("/api/analyses/{id}/levels/{level}", id, level), userId)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_017"));
        }
        perform(delete("/api/analyses/{id}/levels/{level}", id, "SENIOR"), null)
                .andExpect(status().isUnauthorized());
        perform(delete("/api/analyses/{id}/levels/{level}", id, "SENIOR"), other)
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        perform(delete("/api/analyses/{id}/levels/{level}", id, "EXPERT"), userId)
                .andExpect(jsonPath("$.code").value("COMMON_400"));
    }

    // ───────────── AC12 ─────────────

    @Test
    void AC12_한도는_분석_수와_만든_단위가_있는_수준_전환을_더한다() throws Exception {
        long userId = createUser("wp6ac12", "JUNIOR");
        long a = doneAnalysis(userId, false);
        long b = doneAnalysis(userId, false);
        insertRun(a, userId, "BEGINNER", "DONE", 3); // 셈
        insertRun(a, userId, "SENIOR", "FAILED", 2); // 안 셈 (made_units와 무관하게 FAILED)
        insertRun(b, userId, "BEGINNER", "CANCELED", 1); // 만든 단위 1 → 셈
        insertRun(b, userId, "SENIOR", "CANCELED", 0); // 만든 단위 0 → 안 셈
        long c = doneAnalysis(userId, false);
        insertRun(c, userId, "SENIOR", "RUNNING", 0); // 셈
        jdbc.update(
                "UPDATE analysis_level_runs SET requested_at = ? WHERE analysis_id = ? AND level ="
                        + " 'BEGINNER'",
                LocalDateTime.now(KST).minusDays(1),
                a); // 어제 요청은 안 셈

        assertThat(analysisUsed(userId)).isEqualTo(3 + 1 + 1);
    }

    // ───────────── #457 분석 삭제 때 수준 설명·고친 글·메모 정리 ─────────────

    private void insertNote(long analysisId, String level, String type, long targetId) {
        jdbc.update(
                "INSERT INTO explanation_notes (analysis_id, level, target_type, target_id, field,"
                        + " edited_text, memo, updated_at) VALUES (?, ?, ?, ?, 'summary', '고친 글',"
                        + " '메모', NOW())",
                analysisId,
                level,
                type,
                targetId);
    }

    private static java.util.List<String> v60Statements() {
        try (var in =
                AnalysisLevelControllerTest.class.getResourceAsStream(
                        "/db/migration/V60__cleanup_deleted_analysis_level_texts.sql")) {
            String text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            return java.util.Arrays.stream(text.replaceAll("(?m)^--.*$", "").split(";"))
                    .map(String::strip)
                    .filter(sql -> !sql.isEmpty())
                    .toList();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private long countOf(String table, long analysisId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE analysis_id = ?", Long.class, analysisId);
    }

    @Test
    void 이슈457_AC1_분석을_삭제하면_수준_설명과_고친_글_메모를_지우고_작업_행은_한도용으로_남긴다() throws Exception {
        long userId = createUser("i457a", "JUNIOR");
        long id = doneAnalysis(userId, false);
        long a = insertFile(id, "src/A.java", true, "A 설명");
        insertRun(id, userId, "SENIOR", "DONE", 2);
        insertExplanation(id, "SENIOR", "OVERVIEW", id, "{\"summary\":\"숙련 개요\"}");
        insertExplanation(id, "SENIOR", "FILE", a, "{\"summary\":\"숙련 A\"}");
        insertNote(id, "SENIOR", "FILE", a);
        insertNote(id, "JUNIOR", "OVERVIEW", id);
        long other = doneAnalysis(userId, false);
        insertExplanation(other, "SENIOR", "OVERVIEW", other, "{\"summary\":\"남는 개요\"}");
        insertNote(other, "JUNIOR", "OVERVIEW", other);

        perform(delete("/api/analyses/{id}", id), userId).andExpect(status().isNoContent());

        assertThat(countOf("analysis_level_explanations", id)).isZero();
        assertThat(countOf("explanation_notes", id)).isZero();
        // 작업 행에는 코드·글이 없고 하루 한도(countChargedSince)를 센다: 지우면 삭제로 한도를 되돌릴 수 있다
        assertThat(countOf("analysis_level_runs", id)).isEqualTo(1);
        assertThat(countOf("analysis_level_explanations", other)).isEqualTo(1);
        assertThat(countOf("explanation_notes", other)).isEqualTo(1);
    }

    @Test
    void 이슈457_AC2_회원_탈퇴_경로도_수준_설명과_메모를_지운다() {
        long userId = createUser("i457b", "JUNIOR");
        long id = doneAnalysis(userId, false);
        insertExplanation(id, "SENIOR", "OVERVIEW", id, "{\"summary\":\"숙련 개요\"}");
        insertNote(id, "SENIOR", "OVERVIEW", id);

        analysisService.deleteAllOf(userId);

        assertThat(countOf("analysis_level_explanations", id)).isZero();
        assertThat(countOf("explanation_notes", id)).isZero();
    }

    @Test
    void 이슈457_AC4_삭제_뒤_진행_중이던_수준_작업의_늦은_저장은_0행() throws Exception {
        long userId = createUser("i457c", "JUNIOR");
        long id = doneAnalysis(userId, false);
        insertRun(id, userId, "SENIOR", "RUNNING", 0);
        LevelRun run = levelMapper.findRun(id, Level.SENIOR).orElseThrow();

        perform(delete("/api/analyses/{id}", id), userId).andExpect(status().isNoContent());
        boolean saved =
                levelRunService.saveUnit(
                        run,
                        ExplanationTarget.OVERVIEW,
                        id,
                        new LevelContent("늦은 개요", null, null, null, null, null, null, null));

        assertThat(saved).isFalse();
        assertThat(countOf("analysis_level_explanations", id)).isZero();
    }

    // ───────────── #465 DONE 뒤 생긴 단위 마저 만들기 ─────────────

    @Test
    void 이슈465_AC1_DONE_뒤_파일_설명이_늘면_목록은_빠진_수를_주고_요청은_그_단위만_만든다() throws Exception {
        long userId = createUser("i465a", "JUNIOR");
        long id = doneAnalysis(userId, false);
        long a = insertFile(id, "src/A.java", true, "A 설명");
        insertRun(id, userId, "SENIOR", "DONE", 2);
        jdbc.update(
                "UPDATE analysis_level_runs SET total_units = 2, requested_at = ? WHERE analysis_id"
                        + " = ?",
                LocalDateTime.now(KST).minusDays(1),
                id);
        insertExplanation(id, "SENIOR", "OVERVIEW", id, "{\"summary\":\"숙련 개요\"}");
        insertExplanation(id, "SENIOR", "FILE", a, "{\"summary\":\"숙련 A\"}");
        long runId = (Long) runRow(id, "SENIOR").get("id");
        // DONE 뒤 F-28b로 선별 밖 파일 설명이 하나 생겼다
        insertFile(id, "src/util/B.java", false, "요청 시 설명");
        long before = analysisUsed(userId);

        perform(get("/api/analyses/{id}/levels", id), userId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.levels[2].status").value("DONE"))
                .andExpect(jsonPath("$.levels[2].doneUnits").value(2))
                .andExpect(jsonPath("$.levels[2].totalUnits").value(3));

        requestLevel(id, "SENIOR", userId, null)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.doneUnits").value(2))
                .andExpect(jsonPath("$.totalUnits").value(3));

        Map<String, Object> row = runRow(id, "SENIOR");
        assertThat(row.get("id")).isEqualTo(runId);
        verify(job, timeout(2000).times(1)).run(runId);
        assertThat(analysisUsed(userId)).isEqualTo(before + 1);
    }

    @Test
    void 이슈465_AC3_AC4_다른_수준이_진행_중이면_016_한도를_넘으면_429() throws Exception {
        long userId = createUser("i465b", "JUNIOR");
        long id = doneAnalysis(userId, false);
        insertRun(id, userId, "SENIOR", "DONE", 0);
        insertRun(id, userId, "BEGINNER", "RUNNING", 0);

        requestLevel(id, "SENIOR", userId, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_016"));

        jdbc.update(
                "DELETE FROM analysis_level_runs WHERE analysis_id = ? AND level = 'BEGINNER'", id);
        for (int i = 0; i < 5; i++) {
            insertAnalysis(userId, "DONE", null, false, "used" + i);
        }
        requestLevel(id, "SENIOR", userId, null)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_429"));
    }

    @Test
    void 이슈465_같은_날_DONE을_다시_열면_차감을_이어_가_한도가_더_줄지_않는다() throws Exception {
        long userId = createUser("i465c", "JUNIOR");
        long id = doneAnalysis(userId, false);
        long a = insertFile(id, "src/A.java", true, "A 설명");
        insertRun(id, userId, "SENIOR", "DONE", 2);
        insertExplanation(id, "SENIOR", "OVERVIEW", id, "{\"summary\":\"숙련 개요\"}");
        insertExplanation(id, "SENIOR", "FILE", a, "{\"summary\":\"숙련 A\"}");
        insertFile(id, "src/util/B.java", false, "요청 시 설명");
        long before = analysisUsed(userId);

        requestLevel(id, "SENIOR", userId, null).andExpect(status().isAccepted());

        assertThat(runRow(id, "SENIOR").get("made_units")).isEqualTo(2);
        assertThat(analysisUsed(userId)).isEqualTo(before);
    }

    @Test
    void 이슈457_V60이_지운_분석에_남은_수준_설명과_메모를_정리했다() {
        // V60은 기동 때 이미 돌았다. 그 파일을 다시 돌려 지운 분석만 정리하는지 본다
        long userId = createUser("i457v", "JUNIOR");
        long deleted = doneAnalysis(userId, false);
        long alive = doneAnalysis(userId, false);
        insertExplanation(deleted, "SENIOR", "OVERVIEW", deleted, "{\"summary\":\"남은 개요\"}");
        insertNote(deleted, "JUNIOR", "OVERVIEW", deleted);
        insertExplanation(alive, "SENIOR", "OVERVIEW", alive, "{\"summary\":\"살아 있는 개요\"}");
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);

        for (String sql : v60Statements()) {
            jdbc.update(sql);
        }

        assertThat(countOf("analysis_level_explanations", deleted)).isZero();
        assertThat(countOf("explanation_notes", deleted)).isZero();
        assertThat(countOf("analysis_level_explanations", alive)).isEqualTo(1);
    }
}
