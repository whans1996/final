package com.vibenote.analysis.version;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

import com.vibenote.analysis.AnalysisPipeline;
import com.vibenote.analysis.AnalysisService;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * P-1b 증분 재분석 파이프라인 (docs/specs/P-1b-incremental-reanalysis.md AC3~AC6). v1 ZIP을 끝까지 분석한 뒤 파일 일부를
 * 바꾼 v2를 같은 프로젝트·수준으로 분석한다. LLM은 mock이고 호출 수는 llm_usage_logs로 센다.
 */
class IncrementalPipelineTest extends VersionTestSupport {

    private static final String ROOT = "todo-app/src/main/java/com/example/todo/service/";

    @Autowired AnalysisPipeline pipeline;

    @MockitoSpyBean AnalysisService analysisService;

    /** 선별될 서비스 파일 n개 (S1.java …). */
    private static Map<String, String> project(int n) {
        Map<String, String> entries = new LinkedHashMap<>();
        for (int i = 1; i <= n; i++) {
            entries.put(ROOT + "S" + i + ".java", "class S" + i + " { void run() {} }");
        }
        return entries;
    }

    private record Versions(long userId, long projectId, long v1Analysis) {}

    /** v1을 끝까지 분석하고, 복사됐는지 알아볼 수 있게 v1 설명을 "v1:" 접두어로 바꾼다. */
    private Versions analyzedV1(String name, Map<String, String> entries) throws IOException {
        long me = createUser(name);
        long project = zipProject(me);
        long v1 = analysis(me, project, version(project, 1), "JUNIOR", "FETCHING");
        writeZip(v1, entries);
        pipeline.run(v1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM analyses WHERE id = ?", String.class, v1))
                .isEqualTo("DONE");
        jdbc.update(
                "UPDATE analysis_files SET summary = CONCAT('v1:', path), role = CONCAT('역할 v1:',"
                        + " path) WHERE analysis_id = ? AND selected = TRUE",
                v1);
        return new Versions(me, project, v1);
    }

    private long v2(Versions v, Map<String, String> entries) throws IOException {
        long v2 =
                analysis(
                        v.userId(), v.projectId(), version(v.projectId(), 2), "JUNIOR", "FETCHING");
        writeZip(v2, entries);
        return v2;
    }

    private List<Map<String, Object>> files(long analysisId) {
        return jdbc.queryForList(
                "SELECT path, role, summary, change_type, explanation_reused FROM analysis_files"
                        + " WHERE analysis_id = ? AND selected = TRUE ORDER BY id",
                analysisId);
    }

    private static Map<String, Object> byPath(List<Map<String, Object>> files, String file) {
        return files.stream()
                .filter(f -> f.get("path").toString().endsWith("/" + file))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void AC3_안_바뀐_선별_파일은_기준_설명을_복사하고_새_파일과_바뀐_파일만_LLM으로_설명한다() throws IOException {
        Versions v = analyzedV1("ac3", project(8));
        assertThat(llmCalls(v.v1Analysis(), "file")).isEqualTo(2); // 8개 = 6 + 2
        Map<String, String> next = project(8);
        next.put(ROOT + "S2.java", "class S2 { void run() { stop(); } }"); // 바뀜
        next.put(ROOT + "S9.java", "class S9 {}"); // 새 파일
        long v2 = v2(v, next);

        pipeline.run(v2);

        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM analyses WHERE id = ?", String.class, v2))
                .isEqualTo("DONE");
        List<Map<String, Object>> files = files(v2);
        assertThat(files).hasSize(9);
        Map<String, Object> same = byPath(files, "S1.java");
        assertThat(same.get("summary").toString()).startsWith("v1:").endsWith("/S1.java");
        assertThat(same.get("role").toString()).startsWith("역할 v1:");
        assertThat(same.get("explanation_reused")).isEqualTo(true);
        assertThat(files.stream().filter(f -> Boolean.TRUE.equals(f.get("explanation_reused"))))
                .hasSize(7);
        for (String changed : List.of("S2.java", "S9.java")) {
            Map<String, Object> f = byPath(files, changed);
            assertThat(f.get("explanation_reused")).isEqualTo(false);
            assertThat(f.get("summary")).isNotNull();
            assertThat(f.get("summary").toString()).doesNotStartWith("v1:");
        }
        assertThat(byPath(files, "S2.java").get("change_type")).isEqualTo("MODIFIED");
        assertThat(byPath(files, "S9.java").get("change_type")).isEqualTo("ADDED");
        assertThat(llmCalls(v2, "file")).isEqualTo(1); // 바뀐·새 파일 2개 = 1묶음
        assertThat(llmCalls(v2, "overview")).isEqualTo(1); // 개요는 늘 새로
    }

    @Test
    void AC3_기준에서_설명이_없던_안_바뀐_파일은_다시_설명한다() throws IOException {
        Versions v = analyzedV1("ac3empty", project(3));
        // 기준 분석에서 S3 묶음이 실패해 설명이 비었다고 본다
        jdbc.update(
                "UPDATE analysis_files SET summary = NULL, role = NULL WHERE analysis_id = ? AND"
                        + " path LIKE '%/S3.java'",
                v.v1Analysis());
        long v2 = v2(v, project(3));

        pipeline.run(v2);

        List<Map<String, Object>> files = files(v2);
        assertThat(byPath(files, "S1.java").get("explanation_reused")).isEqualTo(true);
        Map<String, Object> s3 = byPath(files, "S3.java");
        assertThat(s3.get("change_type")).isEqualTo("UNCHANGED");
        assertThat(s3.get("explanation_reused")).isEqualTo(false);
        assertThat(s3.get("summary")).isNotNull();
        assertThat(llmCalls(v2, "file")).isEqualTo(1);
    }

    @Test
    void AC6_SELECTING_뒤에_기준_분석이_삭제되면_전체를_LLM으로_설명하고_비교_결과는_남긴다() throws IOException {
        Versions v = analyzedV1("ac6", project(8));
        long v2 = v2(v, project(8));
        doAnswer(
                        inv -> {
                            inv.callRealMethod();
                            // F-19 삭제와 같게: 파일·흐름·개념 연결을 지우고 deleted_at을 채운다
                            long base = v.v1Analysis();
                            jdbc.update(
                                    "DELETE FROM analysis_concepts WHERE analysis_id = ?", base);
                            jdbc.update("DELETE FROM analysis_files WHERE analysis_id = ?", base);
                            jdbc.update(
                                    "UPDATE analyses SET deleted_at = NOW() WHERE id = ?", base);
                            return null;
                        })
                .when(analysisService)
                .saveFiles(eq(v2), anyList(), anyInt());

        pipeline.run(v2);

        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM analyses WHERE id = ?", String.class, v2))
                .isEqualTo("DONE");
        List<Map<String, Object>> files = files(v2);
        assertThat(files).allSatisfy(f -> assertThat(f.get("explanation_reused")).isEqualTo(false));
        assertThat(files).allSatisfy(f -> assertThat(f.get("summary")).isNotNull());
        assertThat(files).allSatisfy(f -> assertThat(f.get("change_type")).isEqualTo("UNCHANGED"));
        assertThat(llmCalls(v2, "file")).isEqualTo(2);
        assertThat(analysisRow(v2)).containsEntry("base_analysis_id", v.v1Analysis());
    }
}
