package com.vibenote.analysis.structure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/**
 * F-21a AC12·AC13 GET /api/analyses/{id}/structure (docs/specs/F-21a-structure-graph.md). 행을 직접 넣고 {@code
 * @f21.test} 회원을 지워 정리한다 (analyses → analysis_files는 FK CASCADE). 테스트 코드는 직접 만든다 (eval 데이터 금지).
 */
class StructureControllerTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;
    @Autowired StructureCache cache;

    @AfterEach
    void cleanUpUsers() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@f21.test'");
    }

    private long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@f21.test", "vibe1234", name, "JUNIOR"));
    }

    private ResultActions getStructure(Long userId, long analysisId) throws Exception {
        var request = get("/api/analyses/{id}/structure", analysisId);
        if (userId != null) {
            request.header(
                    "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
        }
        return mockMvc.perform(request);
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

    private long insertFile(
            long analysisId, String path, String layer, String role, String content) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, role, content_hash) VALUES"
                        + " (?, ?, ?, ?, SHA2(?, 256))",
                analysisId,
                path,
                layer,
                role,
                TestBlobs.put(jdbc, content));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    /** controller·service·view 3개 파일과 개요(GET /api/todos → controller)가 있는 분석. */
    private long[] fullAnalysis(long userId, boolean isPublic) {
        long id = analysis(userId, "DONE", isPublic);
        long controller =
                insertFile(
                        id,
                        "src/main/java/com/example/todo/TodoController.java",
                        "controller",
                        "할 일 API",
                        "package com.example.todo;\n\n"
                                + "public class TodoController {\n"
                                + "  TodoService service;\n"
                                + "}");
        long service =
                insertFile(
                        id,
                        "src/main/java/com/example/todo/TodoService.java",
                        "service",
                        null,
                        "package com.example.todo;\npublic class TodoService {}");
        long view =
                insertFile(
                        id,
                        "frontend/src/views/TodoView.vue",
                        "vue",
                        "할 일 화면",
                        "<script setup>\n"
                                + "import axios from 'axios'\n"
                                + "axios.get('/api/todos')\n"
                                + "import x from './Gone'\n"
                                + "</script>");
        jdbc.update(
                "UPDATE analyses SET progress = 100, overview = ? WHERE id = ?",
                "{\"summary\":\"할 일 앱\",\"techStack\":[],\"layers\":[],\"readingOrder\":[],"
                        + "\"apis\":[{\"method\":\"GET\",\"path\":\"/api/todos\",\"fileId\":"
                        + controller
                        + "}]}",
                id);
        return new long[] {id, controller, service, view};
    }

    @Test
    void AC12_내_분석의_구조를_계산해_200으로_준다() throws Exception {
        long owner = createUser("owner");
        long[] ids = fullAnalysis(owner, false);
        long id = ids[0];
        long controller = ids[1];
        long service = ids[2];
        long view = ids[3];

        String body =
                getStructure(owner, id)
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.nodes.length()").value(3))
                        .andExpect(jsonPath("$.nodes[0].fileId").value(controller))
                        .andExpect(jsonPath("$.nodes[0].name").value("TodoController.java"))
                        .andExpect(jsonPath("$.nodes[0].layer").value("controller"))
                        .andExpect(jsonPath("$.nodes[0].role").value("할 일 API"))
                        .andExpect(jsonPath("$.nodes[1].role").value(nullValue()))
                        .andExpect(jsonPath("$.edges.length()").value(2))
                        .andExpect(jsonPath("$.edges[0].from").value(controller))
                        .andExpect(jsonPath("$.edges[0].to").value(service))
                        .andExpect(jsonPath("$.edges[0].type").value("IMPORT"))
                        .andExpect(jsonPath("$.edges[0].line").value(4))
                        .andExpect(jsonPath("$.edges[1].from").value(view))
                        .andExpect(jsonPath("$.edges[1].to").value(controller))
                        .andExpect(jsonPath("$.edges[1].type").value("HTTP"))
                        .andExpect(jsonPath("$.edges[1].line").value(3))
                        .andExpect(jsonPath("$.unresolved.length()").value(1))
                        .andExpect(jsonPath("$.unresolved[0].fileId").value(view))
                        .andExpect(jsonPath("$.unresolved[0].line").value(4))
                        .andExpect(jsonPath("$.unresolved[0].kind").value("IMPORT"))
                        .andExpect(jsonPath("$.unresolved[0].reason").value("NOT_SELECTED"))
                        .andExpect(
                                jsonPath("$.unresolved[0].detail").value("frontend/src/views/Gone"))
                        .andExpect(jsonPath("$.edgesTruncated").value(false))
                        .andExpect(jsonPath("$.unresolvedTruncated").value(false))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertThat(getStructure(owner, id).andReturn().getResponse().getContentAsString())
                .isEqualTo(body);
    }

    @Test
    void WP5_AC4_노드에_설명_요약과_빈_태그_간선에_CODE_등급이_붙는다() throws Exception {
        long owner = createUser("wp5ac4");
        long[] ids = fullAnalysis(owner, false);
        jdbc.update(
                "UPDATE analysis_files SET summary = ? WHERE id = ?",
                "할 일 API를 받습니다. 검증은 @Valid로 합니다.",
                ids[1]);

        getStructure(owner, ids[0])
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodes[0].fileId").value(ids[1]))
                .andExpect(jsonPath("$.nodes[0].summary").value("할 일 API를 받습니다. 검증은 @Valid로 합니다."))
                .andExpect(jsonPath("$.nodes[0].tags").isArray())
                .andExpect(jsonPath("$.nodes[0].tags.length()").value(0))
                .andExpect(jsonPath("$.nodes[1].summary").value(nullValue()))
                .andExpect(jsonPath("$.nodes[1].tags.length()").value(0))
                .andExpect(jsonPath("$.edges.length()").value(2))
                .andExpect(jsonPath("$.edges[0].grade").value("CODE"))
                .andExpect(jsonPath("$.edges[1].grade").value("CODE"));
    }

    /** 선별 밖 파일 (인덱스에만 있다). */
    private long insertUnselected(long analysisId, String path, String layer, String content) {
        long fileId = insertFile(analysisId, path, layer, null, content);
        jdbc.update("UPDATE analysis_files SET selected = FALSE WHERE id = ?", fileId);
        return fileId;
    }

    private ResultActions getStructure(Long userId, long analysisId, String scope)
            throws Exception {
        var request = get("/api/analyses/{id}/structure", analysisId).param("scope", scope);
        if (userId != null) {
            request.header(
                    "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
        }
        return mockMvc.perform(request);
    }

    /** fullAnalysis + 선별 밖 테스트(TodoService를 씀)·화면(Gone.vue, 선별 화면이 import)·README. */
    private long[] analysisWithIndex(long userId, boolean isPublic) {
        long[] ids = fullAnalysis(userId, isPublic);
        long test =
                insertUnselected(
                        ids[0],
                        "src/test/java/com/example/todo/TodoServiceTest.java",
                        "test",
                        "package com.example.todo;\n"
                                + "class TodoServiceTest {\n"
                                + "  TodoService service;\n"
                                + "}");
        long gone =
                insertUnselected(
                        ids[0], "frontend/src/views/Gone.vue", "vue", "<template><p/></template>");
        long readme = insertUnselected(ids[0], "README.md", "doc", "# todo");
        return new long[] {ids[0], ids[1], ids[2], ids[3], test, gone, readme};
    }

    @Test
    void WP5_AC15_scope_all이면_주인에게_인덱스_전체와_selected를_주고_간선을_전체에서_계산한다() throws Exception {
        long owner = createUser("wp5ac15");
        long[] ids = analysisWithIndex(owner, false);
        long service = ids[2];
        long view = ids[3];
        long test = ids[4];
        long gone = ids[5];

        getStructure(owner, ids[0], "all")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodes.length()").value(6))
                .andExpect(jsonPath("$.nodes[0].selected").value(true))
                .andExpect(jsonPath("$.nodes[3].fileId").value(test))
                .andExpect(jsonPath("$.nodes[3].selected").value(false))
                .andExpect(jsonPath("$.nodes[3].layer").value("test"))
                .andExpect(jsonPath("$.nodes[5].name").value("README.md"))
                .andExpect(jsonPath("$.nodesTruncated").value(false))
                .andExpect(
                        jsonPath("$.edges[?(@.from == " + test + " && @.to == " + service + ")]")
                                .exists())
                .andExpect(
                        jsonPath("$.edges[?(@.from == " + view + " && @.to == " + gone + ")]")
                                .exists())
                // 선별 밖이라 확인하지 못했던 import가 이제 간선이다
                .andExpect(jsonPath("$.unresolved.length()").value(0));
        assertThat(cache.contains(ids[0], StructureScope.ALL)).isTrue();
    }

    @Test
    void WP5_AC15_scope가_없거나_selected면_지금_응답에_selected_true만_더해진다() throws Exception {
        long owner = createUser("wp5ac15b");
        long[] ids = analysisWithIndex(owner, false);

        String plain =
                getStructure(owner, ids[0])
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.nodes.length()").value(3))
                        .andExpect(jsonPath("$.nodes[0].selected").value(true))
                        .andExpect(jsonPath("$.nodes[2].selected").value(true))
                        .andExpect(jsonPath("$.nodesTruncated").value(false))
                        .andExpect(jsonPath("$.unresolved[0].reason").value("NOT_SELECTED"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(
                        getStructure(owner, ids[0], "selected")
                                .andReturn()
                                .getResponse()
                                .getContentAsString())
                .isEqualTo(plain);
    }

    @Test
    void WP5_AC15_남의_공개_분석은_scope_all이어도_선별_파일만_주고_잘못된_scope는_400() throws Exception {
        long owner = createUser("wp5ac15c");
        long viewer = createUser("wp5ac15d");
        long[] ids = analysisWithIndex(owner, true);

        getStructure(viewer, ids[0], "all")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodes.length()").value(3))
                .andExpect(jsonPath("$.nodes[?(@.selected == false)]").isEmpty());
        getStructure(null, ids[0], "all")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodes.length()").value(3));
        getStructure(owner, ids[0], "every")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
    }

    private ResultActions getSymbols(Long userId, long analysisId, long fileId) throws Exception {
        var request = get("/api/analyses/{id}/files/{fileId}/symbols", analysisId, fileId);
        if (userId != null) {
            request.header(
                    "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
        }
        return mockMvc.perform(request);
    }

    @Test
    void WP5_AC16_파일의_메서드_목록을_줄_범위와_함께_준다() throws Exception {
        long owner = createUser("wp5ac16");
        long id = analysis(owner, "DONE", false);
        long service =
                insertFile(
                        id,
                        "src/main/java/a/TodoService.java",
                        "service",
                        null,
                        "package a;\n"
                                + "public class TodoService {\n"
                                + "  public Todo create(String t) {\n"
                                + "    return null;\n"
                                + "  }\n"
                                + "}\n");
        long mapper =
                insertFile(id, "src/main/resources/mapper/TodoMapper.xml", "mapper", null, "<a/>");

        getSymbols(owner, id, service)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbols.length()").value(1))
                .andExpect(jsonPath("$.symbols[0].name").value("create"))
                .andExpect(jsonPath("$.symbols[0].kind").value("METHOD"))
                .andExpect(jsonPath("$.symbols[0].startLine").value(3))
                .andExpect(jsonPath("$.symbols[0].endLine").value(5));
        getSymbols(owner, id, mapper)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbols.length()").value(0));
    }

    @Test
    void WP5_AC16_권한은_파일_조회와_같다() throws Exception {
        long owner = createUser("wp5ac16b");
        long viewer = createUser("wp5ac16c");
        long[] ids = analysisWithIndex(owner, true);
        long privateId = fullAnalysis(owner, false)[0];
        long privateFile =
                jdbc.queryForObject(
                        "SELECT MIN(id) FROM analysis_files WHERE analysis_id = ?",
                        Long.class,
                        privateId);

        getSymbols(viewer, ids[0], ids[1]).andExpect(status().isOk());
        getSymbols(null, ids[0], ids[1]).andExpect(status().isOk());
        // 선별 밖 파일은 주인만
        getSymbols(owner, ids[0], ids[4]).andExpect(status().isOk());
        getSymbols(viewer, ids[0], ids[4])
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
        getSymbols(viewer, privateId, privateFile)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        getSymbols(owner, ids[0], privateFile)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
    }

    @Test
    void AC12_파일이_없는_진행_중_분석은_빈_배열로_200() throws Exception {
        long owner = createUser("owner");
        long id = analysis(owner, "SELECTING", false);

        getStructure(owner, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodes.length()").value(0))
                .andExpect(jsonPath("$.edges.length()").value(0))
                .andExpect(jsonPath("$.unresolved.length()").value(0));
    }

    @Test
    void AC13_공개_DONE_분석은_다른_회원도_주인과_같은_내용을_본다() throws Exception {
        long owner = createUser("owner");
        long viewer = createUser("viewer");
        long id = fullAnalysis(owner, true)[0];

        String mine = getStructure(owner, id).andReturn().getResponse().getContentAsString();
        getStructure(viewer, id).andExpect(status().isOk());
        assertThat(getStructure(viewer, id).andReturn().getResponse().getContentAsString())
                .isEqualTo(mine);
    }

    @Test
    void AC13_비공개_미완료_삭제_탈퇴_주인_없는_분석은_404_토큰_없어도_404() throws Exception {
        long owner = createUser("owner");
        long viewer = createUser("viewer");
        long hidden = fullAnalysis(owner, false)[0];
        long running = analysis(owner, "EXPLAINING", true);
        long deleted = fullAnalysis(owner, true)[0];
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);
        long gone = createUser("gone");
        long withdrawn = fullAnalysis(gone, true)[0];
        jdbc.update("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?", gone);

        for (long id : new long[] {hidden, running, deleted, withdrawn, 999_999_999L}) {
            getStructure(viewer, id)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        }
        getStructure(owner, deleted).andExpect(status().isNotFound());
        // WP-1 AC4: 공개 GET이라 토큰이 없어도 볼 수 없는 분석은 401이 아니라 404다
        getStructure(null, hidden)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    @Test
    void AC12_분석을_지우면_커밋_뒤_구조_캐시를_비운다() throws Exception {
        long owner = createUser("owner");
        long id = fullAnalysis(owner, false)[0];
        getStructure(owner, id).andExpect(status().isOk());
        assertThat(cache.contains(id)).isTrue();

        mockMvc.perform(
                        delete("/api/analyses/{id}", id)
                                .header(
                                        "Authorization",
                                        "Bearer " + tokenProvider.createAccessToken(owner, "USER")))
                .andExpect(status().isNoContent());

        assertThat(cache.contains(id)).isFalse();
        getStructure(owner, id).andExpect(status().isNotFound());
    }
}
