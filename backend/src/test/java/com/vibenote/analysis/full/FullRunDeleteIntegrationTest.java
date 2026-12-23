package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * AX-1 PR 리뷰: 분석을 지우면(soft delete라 V69 CASCADE가 돌지 않는다) 전체 실행을 멈추고 모듈·경로를 지우며, 더 쓰는 파일이 없는 요약
 * 캐시(file_digests)도 지운다 (spec 4절 "file_blobs 정리와 같은 작업").
 */
class FullRunDeleteIntegrationTest extends IntegrationTestBase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    private final String nonce = UUID.randomUUID().toString();

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@ax1del.test'");
    }

    private long user(String name) {
        return userService.signup(
                new SignupRequest(
                        name + nonce.substring(0, 6) + "@ax1del.test",
                        "vibe1234",
                        name + nonce.substring(0, 6),
                        "JUNIOR"));
    }

    private long analysis(long userId) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, is_public, full_analysis, created_at) VALUES (?, ?,"
                        + " 'ZIP', 'todo-app', 'todo-app', 'JUNIOR', 'DONE', 0, 1, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    /** 파일 하나와 그 요약(file_digests)을 붙인다. 내용 해시를 돌려준다. */
    private String digestedFile(long analysisId, String path, String body) {
        String hash = TestBlobs.put(jdbc, body);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                        + " digest_hash, digest_prompt_version, digest_model) VALUES (?, ?,"
                        + " 'service', TRUE, SHA2(?, 256), SHA2(?, 256), 'test-v1', 'mock')",
                analysisId,
                path,
                hash,
                hash);
        jdbc.update(
                "INSERT IGNORE INTO file_digests (content_hash, prompt_version, model, kind, role,"
                        + " summary, created_at) VALUES (SHA2(?, 256), 'test-v1', 'mock', 'CODE',"
                        + " '역할', '요약', NOW())",
                hash);
        return jdbc.queryForObject("SELECT SHA2(?, 256)", String.class, hash);
    }

    private int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    @Test
    void 분석을_지우면_전체_실행을_멈추고_모듈_경로와_더_쓰지_않는_요약을_지운다_PR_리뷰() throws Exception {
        long me = user("del");
        long id = analysis(me);
        String only = digestedFile(id, "be/OnlyHere.java", "class OnlyHere {} // " + nonce);
        String shared = digestedFile(id, "be/Shared.java", "class Shared {} // " + nonce);
        long other = analysis(me);
        digestedFile(other, "be/Shared.java", "class Shared {} // " + nonce);
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "INSERT INTO analysis_full_runs (analysis_id, status, phase, attempts, updated_at)"
                        + " VALUES (?, 'RUNNING', 'MODULE', 1, ?)",
                id,
                now);
        jdbc.update(
                "INSERT INTO analysis_modules (analysis_id, module_key, layer_group, name)"
                        + " VALUES (?, 'be', 'SERVICE', '서비스')",
                id);
        jdbc.update(
                "INSERT INTO analysis_routes (analysis_id, method, path, steps, created_at)"
                        + " VALUES (?, 'GET', '/api/todos', '[]', ?)",
                id,
                now);

        mockMvc.perform(
                        delete("/api/analyses/{id}", id)
                                .header(
                                        "Authorization",
                                        "Bearer " + tokenProvider.createAccessToken(me, "USER")))
                .andExpect(status().isNoContent());

        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM analysis_full_runs WHERE analysis_id = ?",
                                String.class,
                                id))
                .isEqualTo("FAILED");
        assertThat(count("SELECT COUNT(*) FROM analysis_modules WHERE analysis_id = ?", id))
                .isZero();
        assertThat(count("SELECT COUNT(*) FROM analysis_routes WHERE analysis_id = ?", id))
                .isZero();
        // 이 분석만 쓰던 요약은 지우고, 다른 분석이 같은 내용을 쓰면 남긴다
        assertThat(count("SELECT COUNT(*) FROM file_digests WHERE content_hash = ?", only))
                .isZero();
        assertThat(count("SELECT COUNT(*) FROM file_digests WHERE content_hash = ?", shared))
                .isEqualTo(1);
    }

    /** 강사 리뷰 5번: 폴더 이름의 대소문자만 다르면 다른 모듈이다 (V91). */
    @Test
    void 리뷰5_대소문자만_다른_폴더의_모듈을_둘_다_저장한다(@Autowired FullRunMapper mapper) {
        long id = analysis(user("case"));
        for (String key : java.util.List.of("src/components", "src/Components")) {
            mapper.insertModule(
                    new ModuleRow(id, key, "SCREEN", key, "요약", 2, true, null, "v1", "mock"));
        }

        assertThat(count("SELECT COUNT(*) FROM analysis_modules WHERE analysis_id = ?", id))
                .isEqualTo(2);
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM analysis_modules WHERE analysis_id = ? AND"
                                        + " module_key = 'src/Components'",
                                id))
                .isEqualTo(1);
    }
}
