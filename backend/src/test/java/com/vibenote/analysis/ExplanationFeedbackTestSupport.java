package com.vibenote.analysis;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * WP-6 PR② 고치기(I3)·신고(C5)·지표(F4) 테스트 공통. 원래 수준 JUNIOR인 DONE 분석에 선정 파일 A, 선정 밖 파일 B, 단계 2개인 흐름, 숙련
 * 수준 전환(DONE: 개요·파일 A만 만듦)을 넣는다.
 */
abstract class ExplanationFeedbackTestSupport extends AnalysisTestSupport {

    static final String SHARE_HEADER = "X-Share-Token";

    record Fixture(long id, long fileA, long fileB, long flow) {}

    Fixture fixture(long ownerId, boolean isPublic) {
        long id = insertAnalysis(ownerId, "DONE", null, false, "todo-app");
        jdbc.update(
                "UPDATE analyses SET level = 'JUNIOR', progress = 100, is_public = ?, overview ="
                        + " '{\"summary\":\"할 일 앱\",\"techStack\":[],\"layers\":[],"
                        + "\"readingOrder\":[],\"apis\":[]}' WHERE id = ?",
                isPublic,
                id);
        long fileA = file(id, "src/A.java", true, "A 설명");
        long fileB = file(id, "src/B.java", false, "B 설명");
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, summary, steps,"
                        + " created_at, updated_at) VALUES (?, 'POST /api/todos', 'DONE', '흐름"
                        + " 요약', ?, NOW(), NOW())",
                id,
                "[{\"no\":1,\"layer\":\"controller\",\"fileId\":null,\"path\":\"A.java\","
                        + "\"symbol\":\"A.create\",\"title\":\"요청 받기\",\"description\":\"단계 1\"},"
                        + "{\"no\":2,\"layer\":\"service\",\"fileId\":null,\"path\":\"B.java\","
                        + "\"symbol\":\"B.create\",\"title\":\"저장\",\"description\":\"단계 2\"}]");
        long flow =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM analysis_flows WHERE analysis_id = ?", Long.class, id);
        run(id, ownerId, "SENIOR", "DONE");
        levelExplanation(id, "SENIOR", "OVERVIEW", id, "{\"summary\":\"숙련 개요\"}");
        levelExplanation(id, "SENIOR", "FILE", fileA, "{\"role\":\"역할\",\"summary\":\"숙련 A\"}");
        return new Fixture(id, fileA, fileB, flow);
    }

    long file(long analysisId, String path, boolean selected, String summary) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                    + " summary, role, why_this_way) VALUES (?, ?, 'service', ?, SHA2(?, 256), ?,"
                    + " '역할', ?)",
                analysisId,
                path,
                selected,
                TestBlobs.put(jdbc, "class X {}"),
                summary,
                "왜 " + path);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    void run(long analysisId, long userId, String level, String status) {
        jdbc.update(
                "INSERT INTO analysis_level_runs (analysis_id, level, status, total_units,"
                        + " done_units, made_units, requested_by, requested_at, finished_at) VALUES"
                        + " (?, ?, ?, 3, 2, 2, ?, ?, ?)",
                analysisId,
                level,
                status,
                userId,
                LocalDateTime.now(KST).withNano(0),
                LocalDateTime.now(KST).withNano(0));
    }

    void levelExplanation(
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

    ResultActions perform(MockHttpServletRequestBuilder request, Long userId) throws Exception {
        if (userId != null) {
            request.header(HttpHeaders.AUTHORIZATION, bearer(userId));
        }
        return mockMvc.perform(request);
    }

    static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    String shareToken(long analysisId, long ownerId) throws Exception {
        String body =
                perform(
                                json(
                                        post("/api/analyses/{id}/share-links", analysisId),
                                        "{\"expiresInDays\":7}"),
                                ownerId)
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(body).path("token").asString();
    }
}
