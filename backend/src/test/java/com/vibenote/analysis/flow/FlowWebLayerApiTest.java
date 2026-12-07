package com.vibenote.analysis.flow;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.flow.web.WebConceptNames;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * W-1 AC1·AC8·AC9·AC10 실행 흐름 응답의 웹 바깥 층 (docs/specs/W-1-web-outer-layer.md). 코드는 테스트 안에서 직접 만든다
 * (eval 데이터 금지).
 */
class FlowWebLayerApiTest extends FlowTestSupport {

    private static final List<String> APIS = List.of("POST /api/todos", "PATCH /api/todos/{id}");

    private static final String VIEW =
            """
            <template><button @click="add">추가</button></template>
            <script setup>
            import axios from 'axios'
            function add() { axios.post('/api/todos', { title: 't' }) }
            </script>
            """;

    private static final String JWT_FILTER =
            """
            package todo;

            public class JwtFilter extends OncePerRequestFilter {
            }
            """;

    private static final String TX_SERVICE =
            """
            package todo;

            @Service
            class TodoWriter {
                @Transactional
                void save() {}
            }
            """;

    /** controller → TodoWriter(@Transactional) 2단계 DONE 흐름. */
    private long doneFlow(long analysisId, String endpoint, long controllerId, long writerId) {
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, summary, steps,"
                        + " created_at) VALUES (?, ?, 'DONE', '요약', ?, ?)",
                analysisId,
                endpoint,
                ("[{\"no\":1,\"layer\":\"controller\",\"fileId\":%d,\"path\":\"src/main/java/todo/TodoController.java\","
                     + "\"symbol\":\"TodoController.create\",\"title\":\"t\",\"description\":\"d\"},"
                     + "{\"no\":2,\"layer\":\"service\",\"fileId\":%d,\"path\":\"src/main/java/todo/TodoWriter.java\","
                     + "\"symbol\":\"TodoWriter.save\",\"title\":\"t\",\"description\":\"d\"}]")
                        .formatted(controllerId, writerId),
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_flows WHERE analysis_id = ?", Long.class, analysisId);
    }

    private long fileId(long analysisId, String path) {
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ? AND path = ?",
                Long.class,
                analysisId,
                path);
    }

    private long conceptId(String name) {
        return jdbc.queryForObject("SELECT id FROM concepts WHERE name = ?", Long.class, name);
    }

    private record Setup(
            long analysisId, long controllerId, long viewId, long filterId, long writerId) {}

    private Setup setup(long userId) {
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        long controllerId = fileId(analysisId, "src/main/java/todo/TodoController.java");
        long viewId = insertFile(analysisId, "frontend/src/views/TodoList.vue", "vue", VIEW);
        long filterId =
                insertFile(analysisId, "src/main/java/todo/JwtFilter.java", "config", JWT_FILTER);
        long writerId =
                insertFile(analysisId, "src/main/java/todo/TodoWriter.java", "service", TX_SERVICE);
        return new Setup(analysisId, controllerId, viewId, filterId, writerId);
    }

    @Test
    void W1_AC1_DONE_흐름에_근거가_있는_웹_단계와_카드가_붙고_PENDING은_null() throws Exception {
        long userId = createUser("w1a");
        Setup s = setup(userId);
        doneFlow(s.analysisId(), "POST /api/todos", s.controllerId(), s.writerId());
        insertFlow(s.analysisId(), "PATCH /api/todos/{id}", "PENDING", null);

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", s.analysisId())
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].webLayer.before[0].key").value("BROWSER_EVENT"))
                .andExpect(jsonPath("$[0].webLayer.before[1].key").value("FE_CALL"))
                .andExpect(jsonPath("$[0].webLayer.before[1].evidence[0].fileId").value(s.viewId()))
                .andExpect(
                        jsonPath("$[0].webLayer.before[1].evidence[0].path")
                                .value("frontend/src/views/TodoList.vue"))
                .andExpect(jsonPath("$[0].webLayer.before[1].evidence[0].line").value(4))
                .andExpect(jsonPath("$[0].webLayer.before[2].key").value("HTTP_REQUEST"))
                .andExpect(jsonPath("$[0].webLayer.before[3].key").value("FILTER"))
                .andExpect(
                        jsonPath("$[0].webLayer.before[3].evidence[0].fileId").value(s.filterId()))
                .andExpect(jsonPath("$[0].webLayer.before[3].evidence[0].line").value(3))
                .andExpect(jsonPath("$[0].webLayer.before[4].key").value("DISPATCHER"))
                .andExpect(jsonPath("$[0].webLayer.before[4].evidence[0].line").value(1))
                .andExpect(
                        jsonPath("$[0].webLayer.before[4].concepts[0].id")
                                .value(conceptId(WebConceptNames.DISPATCHER)))
                .andExpect(
                        jsonPath("$[0].webLayer.before[4].concepts[0].name")
                                .value(WebConceptNames.DISPATCHER))
                .andExpect(jsonPath("$[0].webLayer.after[0].key").value("TX_COMMIT"))
                .andExpect(
                        jsonPath("$[0].webLayer.after[0].evidence[0].fileId").value(s.writerId()))
                .andExpect(jsonPath("$[0].webLayer.after[0].evidence[0].line").value(5))
                .andExpect(jsonPath("$[0].webLayer.after[1].key").value("JSON_SERIALIZE"))
                .andExpect(jsonPath("$[0].webLayer.after[2].key").value("HTTP_RESPONSE"))
                .andExpect(jsonPath("$[0].webLayer.after[3].key").value("SCREEN_UPDATE"))
                .andExpect(jsonPath("$[0].webLayer.after[3].moreEvidence").value(0))
                .andExpect(jsonPath("$[0].webLayer.after.length()").value(4))
                // 응답은 before·after 두 필드만 (contract-checker: 편의 getter가 새지 않게)
                .andExpect(jsonPath("$[0].webLayer.empty").doesNotExist())
                .andExpect(jsonPath("$[1].status").value("PENDING"))
                .andExpect(jsonPath("$[1].webLayer").isEmpty());
    }

    @Test
    void W1_AC8_숨긴_카드는_빠지고_단계는_남는다() throws Exception {
        long userId = createUser("w1b");
        Setup s = setup(userId);
        doneFlow(s.analysisId(), "POST /api/todos", s.controllerId(), s.writerId());
        String status =
                jdbc.queryForObject(
                        "SELECT status FROM concepts WHERE name = ?",
                        String.class,
                        WebConceptNames.DISPATCHER);
        jdbc.update(
                "UPDATE concepts SET status = 'HIDDEN' WHERE name = ?", WebConceptNames.DISPATCHER);
        try {
            mockMvc.perform(
                            get("/api/analyses/{id}/flows", s.analysisId())
                                    .header("Authorization", bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].webLayer.before[4].key").value("DISPATCHER"))
                    .andExpect(jsonPath("$[0].webLayer.before[4].concepts.length()").value(1))
                    .andExpect(
                            jsonPath("$[0].webLayer.before[4].concepts[0].name")
                                    .value(WebConceptNames.REST_CONTROLLER));
        } finally {
            jdbc.update(
                    "UPDATE concepts SET status = ? WHERE name = ?",
                    status,
                    WebConceptNames.DISPATCHER);
        }
    }

    @Test
    void W1_AC10_공개_분석은_비회원도_webLayer를_받는다() throws Exception {
        long userId = createUser("w1c");
        Setup s = setup(userId);
        doneFlow(s.analysisId(), "POST /api/todos", s.controllerId(), s.writerId());
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", s.analysisId());

        mockMvc.perform(get("/api/analyses/{id}/flows", s.analysisId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].webLayer.before[1].key").value("FE_CALL"))
                .andExpect(jsonPath("$[0].webLayer.after[0].key").value("TX_COMMIT"));
    }

    @Test
    void W1_AC2_FE_호출과_필터가_없으면_controller_근거_단계만() throws Exception {
        long userId = createUser("w1d");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        insertFlow(analysisId, "POST /api/todos", "DONE", null);

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", analysisId)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].webLayer.before.length()").value(2))
                .andExpect(jsonPath("$[0].webLayer.before[0].key").value("HTTP_REQUEST"))
                .andExpect(jsonPath("$[0].webLayer.before[1].key").value("DISPATCHER"))
                .andExpect(jsonPath("$[0].webLayer.after.length()").value(2))
                .andExpect(jsonPath("$[0].webLayer.after[0].key").value("JSON_SERIALIZE"))
                .andExpect(jsonPath("$[0].webLayer.after[1].key").value("HTTP_RESPONSE"));
    }
}
