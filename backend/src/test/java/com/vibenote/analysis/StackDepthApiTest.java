package com.vibenote.analysis;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** AS-1 AC1: 스택마다 "흐름까지 / 라우트까지 / 구조만 / 읽지 않음" 중 어디까지 읽었는지 실제 결과로 알린다. */
class StackDepthApiTest extends AnalysisTestSupport {

    private long file(long analysisId, String path, String layer) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, ?, ?, TRUE, SHA2(?, 256))",
                analysisId,
                path,
                layer,
                TestBlobs.put(jdbc, path));
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ? AND path = ?",
                Long.class,
                analysisId,
                path);
    }

    private void overview(long id, long... apiFiles) {
        StringBuilder apis = new StringBuilder();
        for (long f : apiFiles) {
            apis.append(apis.isEmpty() ? "" : ",")
                    .append("{\"method\":\"GET\",\"path\":\"/api/x\",\"fileId\":")
                    .append(f)
                    .append("}");
        }
        jdbc.update(
                "UPDATE analyses SET overview = ? WHERE id = ?",
                "{\"summary\":\"s\",\"techStack\":[],\"layers\":[],\"readingOrder\":[],\"apis\":["
                        + apis
                        + "]}",
                id);
    }

    private void route(long id, long... files) {
        StringBuilder steps = new StringBuilder();
        for (long f : files) {
            steps.append(steps.isEmpty() ? "" : ",")
                    .append("{\"order\":1,\"layer\":\"other\",\"fileId\":")
                    .append(f)
                    .append(",\"grounded\":false}");
        }
        jdbc.update(
                "INSERT INTO analysis_routes (analysis_id, method, path, steps, created_at)"
                        + " VALUES (?, 'GET', '/api/x', ?, ?)",
                id,
                "[" + steps + "]",
                LocalDateTime.now());
    }

    private ResultActions detail(long userId, long id) throws Exception {
        return mockMvc.perform(
                        get("/api/analyses/{id}", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk());
    }

    @Test
    void AS1_AC1_확장자가_많아도_읽지_않은_언어가_빠지지_않고_파일_목록은_5개다() throws Exception {
        long me = createUser("as1d9", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        overview(id);
        jdbc.update(
                "UPDATE analyses SET unsupported_file_count = 153, unsupported_extensions = ? WHERE"
                        + " id = ?",
                "[{\"ext\":\"json\",\"count\":60},{\"ext\":\"txt\",\"count\":50},"
                        + "{\"ext\":\"csv\",\"count\":20},{\"ext\":\"log\",\"count\":10},"
                        + "{\"ext\":\"md5\",\"count\":10},{\"ext\":\"py\",\"count\":3}]",
                id);

        detail(me, id)
                .andExpect(jsonPath("$.stackDepths[0].name").value("Python"))
                .andExpect(jsonPath("$.stackDepths[0].depth").value("NOT_READ"))
                .andExpect(jsonPath("$.unsupportedFiles.extensions.length()").value(5));
    }

    @Test
    void AS1_AC1_흐름이_지나간_스택은_FLOW_구조만_읽은_스택은_STRUCTURE_지원_밖은_NOT_READ다() throws Exception {
        long me = createUser("as1d1", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        long view = file(id, "front/src/Todo.vue", "vue");
        long api = file(id, "front/src/api.js", "js");
        long controller = file(id, "back/TodoController.java", "controller");
        long mapper = file(id, "back/TodoMapper.xml", "mapper");
        file(id, "back/Todo.java", "domain");
        file(id, "front/src/util.ts", "js");
        // 설정·테스트·문서는 스택의 깊이로 세지 않는다
        file(id, "front/vite.config.js", "config");
        file(id, "back/pom.xml", "config");
        file(id, "front/src/a.spec.ts", "test");
        file(id, "README.md", "doc");
        overview(id, controller);
        route(id, view, api, controller, mapper);
        jdbc.update(
                "UPDATE analyses SET unsupported_file_count = 7, unsupported_extensions = ? WHERE"
                        + " id = ?",
                "[{\"ext\":\"py\",\"count\":5},{\"ext\":\"txt\",\"count\":2}]",
                id);

        detail(me, id)
                .andExpect(jsonPath("$.stackDepths.length()").value(6))
                .andExpect(jsonPath("$.stackDepths[0].name").value("Java"))
                .andExpect(jsonPath("$.stackDepths[0].files").value(2))
                .andExpect(jsonPath("$.stackDepths[0].reached").value(1))
                .andExpect(jsonPath("$.stackDepths[0].depth").value("FLOW"))
                .andExpect(jsonPath("$.stackDepths[1].name").value("JavaScript"))
                .andExpect(jsonPath("$.stackDepths[1].files").value(1))
                .andExpect(jsonPath("$.stackDepths[1].depth").value("FLOW"))
                .andExpect(jsonPath("$.stackDepths[2].name").value("MyBatis XML"))
                .andExpect(jsonPath("$.stackDepths[2].depth").value("FLOW"))
                .andExpect(jsonPath("$.stackDepths[3].name").value("Vue"))
                .andExpect(jsonPath("$.stackDepths[3].depth").value("FLOW"))
                .andExpect(jsonPath("$.stackDepths[4].name").value("TypeScript"))
                .andExpect(jsonPath("$.stackDepths[4].files").value(1))
                .andExpect(jsonPath("$.stackDepths[4].depth").value("STRUCTURE"))
                .andExpect(jsonPath("$.stackDepths[5].name").value("Python"))
                .andExpect(jsonPath("$.stackDepths[5].files").value(5))
                .andExpect(jsonPath("$.stackDepths[5].reached").value(0))
                .andExpect(jsonPath("$.stackDepths[5].depth").value("NOT_READ"));
    }

    @Test
    void AS1_AC1_API는_찾았지만_다른_파일로_이어지지_않으면_ROUTE다() throws Exception {
        long me = createUser("as1d2", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        long controller = file(id, "TodoController.java", "controller");
        file(id, "App.tsx", "js");
        overview(id, controller);
        route(id, controller);

        detail(me, id)
                .andExpect(jsonPath("$.stackDepths.length()").value(2))
                .andExpect(jsonPath("$.stackDepths[0].name").value("Java"))
                .andExpect(jsonPath("$.stackDepths[0].depth").value("ROUTE"))
                .andExpect(jsonPath("$.stackDepths[1].name").value("React"))
                .andExpect(jsonPath("$.stackDepths[1].depth").value("STRUCTURE"));
    }

    @Test
    void AS1_AC1_개요가_없는_분석은_빈_목록이다() throws Exception {
        long me = createUser("as1d3", "JUNIOR");
        long id = insertAnalysis(me, "FETCHING", null, false, "todo");

        detail(me, id).andExpect(jsonPath("$.stackDepths.length()").value(0));
    }

    @Test
    void AS1_AC5_실행_배포_구성은_주인에게만_주고_공개_분석을_보는_사람에게는_주지_않는다() throws Exception {
        long me = createUser("as1d4", "JUNIOR");
        long other = createUser("as1d5", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "todo");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        overview(id);
        file(id, "Dockerfile", "deploy");
        file(id, "compose.yml", "deploy");
        file(id, "src/A.java", "other");

        detail(me, id)
                .andExpect(jsonPath("$.deployConfigs.length()").value(2))
                .andExpect(jsonPath("$.deployConfigs[*].kind", hasItems("COMPOSE", "DOCKERFILE")))
                .andExpect(jsonPath("$.deployConfigs[0].fileId").isNumber());
        detail(other, id).andExpect(jsonPath("$.deployConfigs.length()").value(0));
    }
}
