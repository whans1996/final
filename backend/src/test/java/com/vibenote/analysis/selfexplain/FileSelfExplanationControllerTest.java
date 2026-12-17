package com.vibenote.analysis.selfexplain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * AX-1 C5 파일 단위 내 말로 설명 (AC35·AC37~AC39). 설명 글은 팀이 직접 쓴 것이다 (eval 데이터 금지, CLAUDE.md 규칙 11). 회원
 * ({@code @ax1se.test})을 지우면 분석·설명이 CASCADE로 지워진다.
 */
class FileSelfExplanationControllerTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final String PATH = "/api/analyses/{id}/files/{fileId}/self-explanations";

    /** 30자 이상 설명 (팀이 쓴 글). */
    private static final String TEXT =
            "TodoController는 /api/todos 요청을 받아 TodoService에 넘기고, 돌려받은 목록을 JSON으로 응답한다.";

    private static final String CODE =
            "@RestController\n"
                    + "public class TodoController {\n"
                    + "    List<Todo> list() {\n"
                    + "        return service.findAll();\n"
                    + "    }\n"
                    + "}\n";

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@ax1se.test'");
    }

    private long user(String name) {
        return userService.signup(
                new SignupRequest(name + "@ax1se.test", "vibe1234", name, "JUNIOR"));
    }

    private String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    private long analysis(long userId, String status, boolean isPublic) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, is_public, created_at) VALUES (?, ?, 'ZIP', 'todo-app',"
                        + " 'todo-app', 'JUNIOR', ?, ?, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                status,
                isPublic,
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    private long file(long analysisId) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                    + " VALUES (?, 'be/web/TodoController.java', 'controller', TRUE, SHA2(?, 256))",
                analysisId,
                TestBlobs.put(jdbc, CODE));
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    private static String body(String text, String cited) {
        return "{\"text\":\"" + text.replace("\"", "\\\"") + "\",\"citedLines\":" + cited + "}";
    }

    private Map<String, Object> awaitDone(long id) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline) {
            Map<String, Object> row =
                    jdbc.queryForMap("SELECT * FROM self_explanations WHERE id = ?", id);
            if (!"PENDING".equals(row.get("status"))) {
                return row;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("설명 " + id + "이 15초 안에 끝나지 않음");
    }

    private long accepted(long me, long id, long fileId, String body) throws Exception {
        String json =
                mockMvc.perform(
                                post(PATH, id, fileId)
                                        .header("Authorization", bearer(me))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body))
                        .andExpect(status().isAccepted())
                        .andExpect(jsonPath("$.status").value("PENDING"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    @Test
    void AC35_글과_근거_줄을_보내면_202로_받고_항목마다_판정_한_문장_근거_줄을_준다() throws Exception {
        long me = user("se35");
        long id = analysis(me, "DONE", false);
        long fileId = file(id);

        long seId = accepted(me, id, fileId, body(TEXT, "[{\"startLine\":2,\"endLine\":4}]"));
        Map<String, Object> row = awaitDone(seId);

        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("concept_id")).isNull();
        assertThat(((Number) row.get("analysis_file_id")).longValue()).isEqualTo(fileId);
        mockMvc.perform(get(PATH, id, fileId).header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(seId))
                .andExpect(jsonPath("$.items[0].fileId").value(fileId))
                .andExpect(jsonPath("$.items[0].status").value("DONE"))
                .andExpect(jsonPath("$.items[0].citedLines[0].startLine").value(2))
                .andExpect(jsonPath("$.items[0].citedLines[0].endLine").value(4))
                .andExpect(jsonPath("$.items[0].result.items[0].verdict").value("CORRECT"))
                // mock은 내 글 앞 15자를 구절로 준다 (내 글에 그대로 있는 구절만 남는다)
                .andExpect(jsonPath("$.items[0].result.items[0].quote").value("TodoController는"))
                .andExpect(jsonPath("$.items[0].result.items[0].startLine").value(1))
                .andExpect(jsonPath("$.items[0].result.items[1].verdict").value("MISSING"))
                .andExpect(
                        jsonPath("$.items[0].result.items[1].quote")
                                .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.items[0].result.feedback").isString());
    }

    @Test
    void AC35_근거_줄은_파일_안의_범위만_남기고_내_글에_없는_구절은_버린다() {
        tools.jackson.databind.ObjectMapper json = new tools.jackson.databind.ObjectMapper();
        FileSelfExplanationResult r =
                FileSelfExplanationParser.parse(
                        json.readTree(
                                "{\"items\":[{\"verdict\":\"wrong\",\"quote\":\"없는 구절\","
                                        + "\"comment\":\"틀림\",\"startLine\":3,\"endLine\":99},"
                                        + "{\"verdict\":\"BAD\",\"quote\":null,\"comment\":\"x\","
                                        + "\"startLine\":1,\"endLine\":1},"
                                        + "{\"verdict\":\"PARTIAL\",\"quote\":\"요청을 받아\","
                                        + "\"comment\":\"일부\",\"startLine\":2,\"endLine\":3}],"
                                        + "\"feedback\":\"더 써 보세요\"}"),
                        TEXT,
                        6);

        assertThat(r.items()).hasSize(2);
        assertThat(r.items().get(0).verdict()).isEqualTo("WRONG");
        assertThat(r.items().get(0).quote()).isNull();
        assertThat(r.items().get(0).startLine()).isNull();
        assertThat(r.items().get(1).quote()).isEqualTo("요청을 받아");
        assertThat(r.items().get(1).startLine()).isEqualTo(2);
        assertThat(r.items().get(1).endLine()).isEqualTo(3);
    }

    @Test
    void AC37_글_길이_근거_칩_개수_파일_밖_칩이면_400_COMMON_400() throws Exception {
        long me = user("se37");
        long id = analysis(me, "DONE", false);
        long fileId = file(id);
        String chip = "{\"startLine\":1,\"endLine\":1}";

        for (String[] c :
                List.of(
                        new String[] {body("짧은 글", "[]"), "$.details.text"},
                        new String[] {body("가".repeat(1001), "[]"), "$.details.text"},
                        new String[] {
                            body(
                                    TEXT,
                                    "["
                                            + String.join(
                                                    ",",
                                                    List.of(chip, chip, chip, chip, chip, chip))
                                            + "]"),
                            "$.details.citedLines"
                        },
                        new String[] {
                            body(TEXT, "[{\"startLine\":5,\"endLine\":7}]"), "$.details.citedLines"
                        },
                        new String[] {
                            body(TEXT, "[{\"startLine\":3,\"endLine\":2}]"), "$.details.citedLines"
                        })) {
            mockMvc.perform(
                            post(PATH, id, fileId)
                                    .header("Authorization", bearer(me))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(c[0]))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"))
                    .andExpect(jsonPath(c[1]).isString());
        }
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM self_explanations WHERE user_id = ?",
                                Integer.class,
                                me))
                .isZero();
    }

    @Test
    void AC38_비회원_401_남의_분석_404_DONE이_아니면_409() throws Exception {
        long me = user("se38a");
        long other = user("se38b");
        long othersPublic = analysis(other, "DONE", true);
        long othersFile = file(othersPublic);
        long running = analysis(me, "EXPLAINING", false);
        long runningFile = file(running);

        mockMvc.perform(
                        post(PATH, othersPublic, othersFile)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body(TEXT, "[]")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        mockMvc.perform(
                        post(PATH, othersPublic, othersFile)
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body(TEXT, "[]")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get(PATH, othersPublic, othersFile).header("Authorization", bearer(me)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(
                        post(PATH, running, runningFile)
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body(TEXT, "[]")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_033"));
        // 다른 분석의 파일 id
        mockMvc.perform(
                        post(PATH, analysis(me, "DONE", false), othersFile)
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body(TEXT, "[]")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
    }

    @Test
    void AC39_카드_파일_합산_오늘_20개면_429_CONCEPT_004이고_목록은_5개_지우기는_카드와_같다() throws Exception {
        long me = user("se39");
        long id = analysis(me, "DONE", false);
        long fileId = file(id);
        long conceptId = jdbc.queryForObject("SELECT MIN(id) FROM concepts", Long.class);
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        for (int i = 0; i < 13; i++) {
            jdbc.update(
                    "INSERT INTO self_explanations (user_id, concept_id, level, text, status,"
                            + " requested_at) VALUES (?, ?, 'JUNIOR', ?, 'DONE', ?)",
                    me,
                    conceptId,
                    TEXT,
                    now);
        }
        for (int i = 0; i < 6; i++) {
            jdbc.update(
                    "INSERT INTO self_explanations (user_id, analysis_id, analysis_file_id, level,"
                            + " text, status, requested_at) VALUES (?, ?, ?, 'JUNIOR', ?, 'DONE',"
                            + " ?)",
                    me,
                    id,
                    fileId,
                    TEXT,
                    now.minusSeconds(60 - i));
        }
        // 실패는 세지 않는다
        jdbc.update(
                "INSERT INTO self_explanations (user_id, analysis_id, analysis_file_id, level,"
                        + " text, status, requested_at) VALUES (?, ?, ?, 'JUNIOR', ?, 'FAILED', ?)",
                me,
                id,
                fileId,
                TEXT,
                now);

        long last = accepted(me, id, fileId, body(TEXT, "[]"));
        awaitDone(last);
        mockMvc.perform(
                        post(PATH, id, fileId)
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body(TEXT, "[]")))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("CONCEPT_004"));

        mockMvc.perform(get(PATH, id, fileId).header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.items[0].id").value(last));
        // 파일 단위 행은 카드 단위 단건 조회로 보이지 않는다
        mockMvc.perform(
                        get("/api/self-explanations/{id}", last)
                                .header("Authorization", bearer(me)))
                .andExpect(status().isNotFound());
        mockMvc.perform(
                        delete("/api/self-explanations/{id}", last)
                                .header("Authorization", bearer(me)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(PATH, id, fileId).header("Authorization", bearer(me)))
                .andExpect(jsonPath("$.items[0].id").value(org.hamcrest.Matchers.not((int) last)));
    }

    @Test
    void AC39_분석을_지워도_오늘_쓴_파일_설명은_한도에_남고_글은_지운다_PR_리뷰() throws Exception {
        long me = user("se39d");
        long gone = analysis(me, "DONE", false);
        long goneFile = file(gone);
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        for (int i = 0; i < 20; i++) {
            jdbc.update(
                    "INSERT INTO self_explanations (user_id, analysis_id, analysis_file_id, level,"
                            + " text, status, requested_at) VALUES (?, ?, ?, 'JUNIOR', ?, 'DONE',"
                            + " ?)",
                    me,
                    gone,
                    goneFile,
                    TEXT,
                    now.minusSeconds(60 - i));
        }

        mockMvc.perform(delete("/api/analyses/{id}", gone).header("Authorization", bearer(me)))
                .andExpect(status().isNoContent());

        // 행은 남아(지운 것 포함 세기) 다른 분석에서도 한도가 그대로고, 글·결과는 지운다
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM self_explanations WHERE user_id = ? AND"
                                        + " deleted_at IS NOT NULL AND text IS NULL",
                                Integer.class,
                                me))
                .isEqualTo(20);
        long id = analysis(me, "DONE", false);
        long fileId = file(id);
        mockMvc.perform(
                        post(PATH, id, fileId)
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body(TEXT, "[]")))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("CONCEPT_004"));
    }
}
