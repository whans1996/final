package com.vibenote.analysis.version;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * P-1b 통합 테스트 공통. 프로젝트·버전·분석·파일 행을 직접 넣고, {@code @p1b.test} 회원을 지워 정리한다 (프로젝트·분석·파일은 users FK
 * CASCADE). llm_usage_logs는 분석 FK가 없어 따로 지운다.
 */
abstract class VersionTestSupport extends IntegrationTestBase {

    @Autowired UserService userService;
    @Autowired JdbcTemplate jdbc;

    @Value("${app.upload-dir}")
    String uploadDir;

    @AfterEach
    void cleanUp() {
        jdbc.update(
                "DELETE FROM llm_usage_logs WHERE user_id IN (SELECT id FROM users WHERE email"
                        + " LIKE '%@p1b.test')");
        jdbc.update("DELETE FROM users WHERE email LIKE '%@p1b.test'");
    }

    long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@p1b.test", "vibe1234", name, "JUNIOR"));
    }

    long zipProject(long userId) {
        jdbc.update(
                "INSERT INTO projects (user_id, source_type, name) VALUES (?, 'ZIP', 'todo-app')",
                userId);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM projects WHERE user_id = ?", Long.class, userId);
    }

    long version(long projectId, int number) {
        jdbc.update(
                "INSERT INTO project_versions (project_id, number) VALUES (?, ?)",
                projectId,
                number);
        return jdbc.queryForObject(
                "SELECT id FROM project_versions WHERE project_id = ? AND number = ?",
                Long.class,
                projectId,
                number);
    }

    /** 그 버전의 분석 행. deleted면 soft delete. */
    long analysis(
            long userId,
            long projectId,
            long versionId,
            String level,
            String status,
            boolean deleted) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, project_version_id, source_type,"
                        + " project_name, title, level, status, deleted_at) VALUES (?, ?, ?,"
                        + " 'ZIP', 'todo-app', 'todo-app', ?, ?, IF(?, NOW(), NULL))",
                userId,
                projectId,
                versionId,
                level,
                status,
                deleted);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    long analysis(long userId, long projectId, long versionId, String level, String status) {
        return analysis(userId, projectId, versionId, level, status, false);
    }

    /** 성공한 Ollama 호출 기록 = 간이 모드 분석 (F-27 AC10). */
    void markLiteMode(long userId, long analysisId) {
        jdbc.update(
                "INSERT INTO llm_usage_logs (user_id, analysis_id, stage, provider, model, success)"
                        + " VALUES (?, ?, 'file', 'ollama', 'qwen', TRUE)",
                userId,
                analysisId);
    }

    /** 이미 설명된 기준 파일. summary가 null이면 설명 없음. */
    long file(long analysisId, String path, String content, boolean selected, String summary) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                        + " role, summary) VALUES (?, ?, 'service', ?, SHA2(?, 256), ?, ?)",
                analysisId,
                path,
                selected,
                TestBlobs.put(jdbc, content),
                summary == null ? null : "역할: " + path,
                summary);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    Map<String, Object> analysisRow(long id) {
        return jdbc.queryForMap(
                "SELECT base_analysis_id, base_version_id, removed_files, removed_paths FROM"
                        + " analyses WHERE id = ?",
                id);
    }

    /** 경로 → change_type. */
    Map<String, String> changeTypes(long analysisId) {
        List<Map<String, Object>> rows =
                jdbc.queryForList(
                        "SELECT path, change_type FROM analysis_files WHERE analysis_id = ?",
                        analysisId);
        java.util.Map<String, String> result = new java.util.TreeMap<>();
        rows.forEach(r -> result.put((String) r.get("path"), (String) r.get("change_type")));
        return result;
    }

    /** 파이프라인이 FETCHING에서 읽는 ZIP 임시 파일을 만든다 (테스트 ZIP은 코드로 만든다, CLAUDE.md 규칙 11). */
    void writeZip(long analysisId, Map<String, String> entries) throws IOException {
        Path tmp = Path.of(uploadDir, "analysis-tmp", analysisId + ".zip");
        Files.createDirectories(tmp.getParent());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, String> e : entries.entrySet()) {
                ZipEntry entry = new ZipEntry(e.getKey());
                entry.setTime(1_700_000_000_000L);
                out.putNextEntry(entry);
                out.write(e.getValue().getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        Files.write(tmp, bytes.toByteArray());
    }

    /** stage별 LLM 호출 수 (mock 프로필도 llm_usage_logs에 남는다). */
    int llmCalls(long analysisId, String stage) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM llm_usage_logs WHERE analysis_id = ? AND stage = ?",
                Integer.class,
                analysisId,
                stage);
    }
}
