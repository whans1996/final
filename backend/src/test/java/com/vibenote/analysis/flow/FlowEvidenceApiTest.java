package com.vibenote.analysis.flow;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * WP-5 AC1·AC2 실행 흐름 단계의 줄 범위·근거 등급 (docs/specs/WP-5-code-map.md). 코드는 테스트 안에서 직접 만든다 (eval 데이터
 * 금지).
 */
class FlowEvidenceApiTest extends FlowTestSupport {

    private static final String FACADE =
            """
            package todo;

            public class TodoFacade {
                private TodoStore store;

                public void create(String title) {
                    store.save(title);
                }
            }
            """;

    private static final String STORE =
            """
            package todo;

            public class TodoStore {
                void save(String title) {
                }
            }
            """;

    private static final String AUDIT =
            """
            package todo;

            public class AuditLog {
                void log() {}
            }
            """;

    private long flow(long analysisId, String steps) {
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, summary, steps,"
                        + " created_at) VALUES (?, 'POST /api/todos', 'DONE', '요약', ?, ?)",
                analysisId,
                steps,
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_flows WHERE analysis_id = ?", Long.class, analysisId);
    }

    private static String step(int no, Long fileId, String path, String symbol) {
        return ("{\"no\":%d,\"layer\":\"service\",\"fileId\":%s,\"path\":\"%s\",\"symbol\":%s,"
                        + "\"title\":\"t\",\"description\":\"d\"}")
                .formatted(
                        no,
                        fileId == null ? "null" : fileId,
                        path,
                        symbol == null ? "null" : "\"" + symbol + "\"");
    }

    @Test
    void WP5_AC1_AC2_단계에_줄_범위와_근거_등급이_붙고_저장_JSON은_그대로다() throws Exception {
        long userId = createUser("wp5a");
        long analysisId = analysis(userId, "DONE", "JUNIOR", List.of("POST /api/todos"));
        long facade =
                insertFile(analysisId, "src/main/java/todo/TodoFacade.java", "service", FACADE);
        long store = insertFile(analysisId, "src/main/java/todo/TodoStore.java", "service", STORE);
        long audit = insertFile(analysisId, "src/main/java/todo/AuditLog.java", "other", AUDIT);
        String steps =
                "["
                        + String.join(
                                ",",
                                step(
                                        1,
                                        facade,
                                        "src/main/java/todo/TodoFacade.java",
                                        "TodoFacade.create"),
                                step(
                                        2,
                                        store,
                                        "src/main/java/todo/TodoStore.java",
                                        "TodoStore.save"),
                                step(3, audit, "src/main/java/todo/AuditLog.java", "AuditLog.log"),
                                step(
                                        4,
                                        audit,
                                        "src/main/java/todo/AuditLog.java",
                                        "AuditLog.missing"),
                                step(5, null, "src/main/java/todo/Outside.java", "Outside.run"))
                        + "]";
        long flowId = flow(analysisId, steps);

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", analysisId)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].steps[0].startLine").value(6))
                .andExpect(jsonPath("$[0].steps[0].endLine").value(8))
                .andExpect(jsonPath("$[0].steps[0].grade").value("CODE"))
                // TodoFacade → TodoStore IMPORT 간선
                .andExpect(jsonPath("$[0].steps[1].startLine").value(4))
                .andExpect(jsonPath("$[0].steps[1].endLine").value(5))
                .andExpect(jsonPath("$[0].steps[1].grade").value("CODE"))
                // 찾았지만 앞 단계와 이어지지 않는다
                .andExpect(jsonPath("$[0].steps[2].startLine").value(4))
                .andExpect(jsonPath("$[0].steps[2].grade").value("AI"))
                // 같은 파일이지만 메서드가 없다
                .andExpect(jsonPath("$[0].steps[3].startLine").isEmpty())
                .andExpect(jsonPath("$[0].steps[3].endLine").isEmpty())
                .andExpect(jsonPath("$[0].steps[3].grade").value("AI"))
                // 선별 밖 파일(fileId null)
                .andExpect(jsonPath("$[0].steps[4].startLine").isEmpty())
                .andExpect(jsonPath("$[0].steps[4].grade").value("AI"));

        String stored =
                jdbc.queryForObject(
                        "SELECT steps FROM analysis_flows WHERE id = ?", String.class, flowId);
        org.assertj.core.api.Assertions.assertThat(stored)
                .doesNotContain("startLine")
                .doesNotContain("grade");
    }

    @Test
    void WP5_AC1_공개_분석은_비회원도_줄_범위를_받는다() throws Exception {
        long userId = createUser("wp5b");
        long analysisId = analysis(userId, "DONE", "JUNIOR", List.of("POST /api/todos"));
        long facade =
                insertFile(analysisId, "src/main/java/todo/TodoFacade.java", "service", FACADE);
        flow(
                analysisId,
                "["
                        + step(1, facade, "src/main/java/todo/TodoFacade.java", "TodoFacade.create")
                        + "]");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", analysisId);

        mockMvc.perform(get("/api/analyses/{id}/flows", analysisId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].steps[0].startLine").value(6))
                .andExpect(jsonPath("$[0].steps[0].grade").value("CODE"));
    }

    @Test
    void WP5_AC31_분석에서_뺀_파일도_흐름_단계_줄_범위는_그대로_보인다() throws Exception {
        long userId = createUser("wp5c");
        long analysisId = analysis(userId, "DONE", "JUNIOR", List.of("POST /api/todos"));
        long facade =
                insertFile(analysisId, "src/main/java/todo/TodoFacade.java", "service", FACADE);
        insertFile(analysisId, "src/main/java/todo/TodoStore.java", "service", STORE);
        flow(
                analysisId,
                "["
                        + step(1, facade, "src/main/java/todo/TodoFacade.java", "TodoFacade.create")
                        + "]");
        jdbc.update("UPDATE analysis_files SET selected = FALSE WHERE id = ?", facade);

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", analysisId)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].steps[0].startLine").value(6))
                .andExpect(jsonPath("$[0].steps[0].endLine").value(8));
    }
}
