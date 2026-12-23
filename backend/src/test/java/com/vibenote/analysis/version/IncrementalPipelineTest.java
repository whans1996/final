package com.vibenote.analysis.version;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import com.vibenote.analysis.AnalysisPipeline;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.pipeline.ExcludedFiles;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

    @MockitoSpyBean LlmClient llmClient;

    /** 그 분석의 그 단계 LLM 요청 수. 응답을 doReturn으로 고정한 단계는 사용량 기록이 남지 않아 spy가 받은 요청으로 센다. */
    private long requests(long analysisId, LlmStage stage) {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues().stream()
                .filter(r -> r.stage() == stage && Long.valueOf(analysisId).equals(r.analysisId()))
                .count();
    }

    /** 그 분석의 그 단계 프롬프트 (마지막 호출). */
    private String lastPrompt(long analysisId, LlmStage stage) {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues().stream()
                .filter(r -> r.stage() == stage && Long.valueOf(analysisId).equals(r.analysisId()))
                .reduce((a, b) -> b)
                .map(LlmRequest::prompt)
                .orElseThrow();
    }

    /** 개념 이름 → 연결 (파일 경로·line_hint·context_note·new_in_version). */
    private Map<String, Map<String, Object>> links(long analysisId) {
        Map<String, Map<String, Object>> result = new java.util.TreeMap<>();
        jdbc.queryForList(
                        "SELECT c.name, f.path, ac.line_hint, ac.context_note, ac.new_in_version"
                                + " FROM analysis_concepts ac JOIN concepts c ON c.id ="
                                + " ac.concept_id LEFT JOIN analysis_files f ON f.id = ac.file_id"
                                + " WHERE ac.analysis_id = ?",
                        analysisId)
                .forEach(r -> result.put((String) r.get("name"), r));
        return result;
    }

    private static String fileName(Object path) {
        return path == null
                ? null
                : path.toString().substring(path.toString().lastIndexOf('/') + 1);
    }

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
        assertThat(llmCalls(v.v1Analysis(), "file")).isEqualTo(2); // 8개 = 5 + 3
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
    void F27b_AC4_안_바뀐_파일은_두_학습_필드도_기준에서_복사한다() throws IOException {
        Versions v = analyzedV1("f27bac4", project(8));
        jdbc.update(
                "UPDATE analysis_files SET why_this_way = CONCAT('이유 v1:', path),"
                        + " common_misconception = CONCAT('오해 v1:', path)"
                        + " WHERE analysis_id = ? AND selected = TRUE",
                v.v1Analysis());
        Map<String, String> next = project(8);
        next.put(ROOT + "S2.java", "class S2 { void run() { stop(); } }"); // 바뀜
        long v2 = v2(v, next);

        pipeline.run(v2);

        List<Map<String, Object>> rows =
                jdbc.queryForList(
                        "SELECT path, why_this_way, common_misconception, explanation_reused"
                                + " FROM analysis_files WHERE analysis_id = ? AND selected = TRUE",
                        v2);
        Map<String, Object> same = byPath(rows, "S1.java");
        assertThat(same.get("explanation_reused")).isEqualTo(true);
        assertThat(same.get("why_this_way")).isEqualTo("이유 v1:" + same.get("path"));
        assertThat(same.get("common_misconception")).isEqualTo("오해 v1:" + same.get("path"));
        Object changedWhy = byPath(rows, "S2.java").get("why_this_way");
        assertThat(changedWhy == null || !changedWhy.toString().startsWith("이유 v1:")).isTrue();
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
    void WP5_AC32_요청_중점이_기준과_다르면_안_바뀐_파일도_설명을_복사하지_않고_새_중점으로_설명한다() throws IOException {
        Versions v = analyzedV1("wp5ac32focus", project(3));
        long same = v2(v, project(3));
        jdbc.update("UPDATE analyses SET focus = '로그인 흐름' WHERE id = ?", same);

        pipeline.run(same);

        List<Map<String, Object>> files = files(same);
        assertThat(files).allSatisfy(f -> assertThat(f.get("explanation_reused")).isEqualTo(false));
        assertThat(llmCalls(same, "file")).isEqualTo(1);
        assertThat(lastPrompt(same, LlmStage.FILE)).contains("로그인 흐름");
    }

    /** F-19 삭제와 같게: 파일·개념 연결을 지우고 deleted_at을 채운다. */
    private void softDelete(long analysisId) {
        jdbc.update("DELETE FROM analysis_concepts WHERE analysis_id = ?", analysisId);
        jdbc.update("DELETE FROM analysis_files WHERE analysis_id = ?", analysisId);
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", analysisId);
    }

    @Test
    void AC3_AC4_경로는_대소문자를_구분해_같은_파일끼리만_설명과_연결을_복사한다() throws IOException {
        insertConcept("p1b-test-A");
        Map<String, String> entries = project(6);
        entries.put(ROOT + "Dup.java", "class Dup { int upper; }");
        entries.put(ROOT + "dup.java", "class dup { int lower; }");
        Versions v = analyzedV1("accase", entries);
        // 기준 연결: A는 Dup.java (대문자) 하나에만
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint,"
                    + " context_note) SELECT ?, c.id, f.id, 'L1', 'Dup 설명' FROM concepts c JOIN"
                    + " analysis_files f ON f.analysis_id = ? AND f.path COLLATE utf8mb4_bin LIKE ?"
                    + " WHERE c.name = 'p1b-test-A'",
                v.v1Analysis(),
                v.v1Analysis(),
                "%/Dup.java");
        long v2 = v2(v, entries);

        pipeline.run(v2);

        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM analyses WHERE id = ?", String.class, v2))
                .isEqualTo("DONE");
        List<Map<String, Object>> files = files(v2);
        for (String name : List.of("Dup.java", "dup.java")) {
            Map<String, Object> f = byPath(files, name);
            assertThat(f.get("explanation_reused")).isEqualTo(true);
            assertThat(f.get("summary")).isEqualTo("v1:" + f.get("path"));
        }
        Map<String, Map<String, Object>> v2Links = links(v2);
        assertThat(v2Links).containsKey("p1b-test-A");
        assertThat(fileName(v2Links.get("p1b-test-A").get("path"))).isEqualTo("Dup.java");
    }

    @Test
    void AC6_SELECTING_뒤에_기준_분석이_삭제되면_전체를_LLM으로_설명하고_비교_결과는_남긴다() throws IOException {
        insertConcept("p1b-test-A");
        answerConcept("p1b-test-A", "1");
        Versions v = analyzedV1("ac6", project(8));
        long v2 = v2(v, project(8));
        doAnswer(
                        inv -> {
                            inv.callRealMethod();
                            softDelete(v.v1Analysis());
                            return null;
                        })
                .when(analysisService)
                // AU-1 AC16: 파이프라인은 제외 파일 목록을 함께 넘기는 4인자 saveFiles를 부른다
                .saveFiles(eq(v2), anyList(), anyInt(), any(ExcludedFiles.class));

        pipeline.run(v2);

        assertThat(requests(v2, LlmStage.CONCEPT)).isEqualTo(1);
        Map<String, Map<String, Object>> v2Links = links(v2);
        assertThat(v2Links).containsKey("p1b-test-A");
        // 기준 연결을 알 수 없으므로 new_in_version은 NULL이다
        assertThat(v2Links.values()).allSatisfy(l -> assertThat(l.get("new_in_version")).isNull());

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

    @Test
    void AC6_설명을_복사한_뒤_기준_분석이_삭제되면_개념은_전체_파일로_추출한다() throws IOException {
        insertConcept("p1b-test-A");
        answerConcept("p1b-test-A", "1");
        Versions v = analyzedV1("ac6late", project(8));
        long v2 = v2(v, project(8));
        doAnswer(
                        inv -> {
                            inv.callRealMethod();
                            softDelete(v.v1Analysis());
                            return null;
                        })
                .when(analysisService)
                .reuseExplanations(v2);

        pipeline.run(v2);

        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM analyses WHERE id = ?", String.class, v2))
                .isEqualTo("DONE");
        List<Map<String, Object>> files = files(v2);
        assertThat(files).allSatisfy(f -> assertThat(f.get("explanation_reused")).isEqualTo(true));
        assertThat(llmCalls(v2, "file")).isZero();
        // 복사할 기준 연결이 없으므로 설명을 이어받은 파일도 추출 입력에 넣는다
        assertThat(requests(v2, LlmStage.CONCEPT)).isEqualTo(1);
        String prompt = lastPrompt(v2, LlmStage.CONCEPT);
        for (int i = 1; i <= 8; i++) {
            assertThat(prompt).contains("S" + i + ".java");
        }
        Map<String, Map<String, Object>> v2Links = links(v2);
        assertThat(v2Links).containsKey("p1b-test-A");
        assertThat(v2Links.values()).allSatisfy(l -> assertThat(l.get("new_in_version")).isNull());
    }

    @Test
    void AC4_AC6_개념_추출_LLM을_기다리는_동안_기준이_삭제돼도_안_바뀐_파일의_연결을_복사한다() throws IOException {
        for (String c : List.of("A", "B", "C", "E")) {
            insertConcept("p1b-test-" + c);
        }
        answerConcept("p1b-test-A", "1", "p1b-test-B", "2", "p1b-test-C", "3");
        Versions v = analyzedV1("ac6llm", project(8));
        Map<String, String> next = project(8);
        next.put(ROOT + "S1.java", "class S1 { void run() { log(); } }"); // S1만 바뀜
        long v2 = v2(v, next);
        // 추출 LLM 응답을 기다리는 동안 기준 분석을 지운다 (F-19와 같게 연결도 지운다)
        doAnswer(
                        inv -> {
                            softDelete(v.v1Analysis());
                            return new LlmResponse(
                                    "{\"concepts\":[{\"new\":{\"name\":\"p1b-test-E\",\"category\":"
                                            + "\"spring\",\"summary\":\"s\"},\"fileNo\":1,"
                                            + "\"lineHint\":\"L1\",\"contextNote\":\"E 설명\"}]}",
                                    "fake",
                                    0,
                                    0);
                        })
                .when(llmClient)
                .complete(
                        argThat(
                                r ->
                                        r != null
                                                && r.stage() == LlmStage.CONCEPT
                                                && Long.valueOf(v2).equals(r.analysisId())));

        pipeline.run(v2);

        assertThat(requests(v2, LlmStage.CONCEPT)).isEqualTo(1);
        Map<String, Map<String, Object>> v2Links = links(v2);
        assertThat(v2Links).containsOnlyKeys("p1b-test-B", "p1b-test-C", "p1b-test-E");
        assertThat(fileName(v2Links.get("p1b-test-B").get("path"))).isEqualTo("S2.java");
        assertThat(fileName(v2Links.get("p1b-test-C").get("path"))).isEqualTo("S3.java");
        // 추출 전에 읽은 기준 연결로 판단한다
        assertThat(v2Links.get("p1b-test-B").get("new_in_version")).isEqualTo(false);
        assertThat(v2Links.get("p1b-test-E").get("new_in_version")).isEqualTo(true);
    }

    @AfterEach
    void cleanUpConcepts() {
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'p1b-test-%'");
    }

    private void insertConcept(String name) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'spring', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                name);
    }

    /**
     * CONCEPT 단계 응답을 고정한다. 항목은 {이름, fileNo}이고 fileNo는 프롬프트에 넣은 파일 번호다. 카드 목록은 글자 수로 잘리므로 새 초안 이름이
     * 기존 카드와 같으면 그 카드에 연결되는 규칙(F-08)을 쓴다.
     */
    private void answerConcept(String... nameAndFileNo) {
        StringBuilder json = new StringBuilder("{\"concepts\":[");
        for (int i = 0; i < nameAndFileNo.length; i += 2) {
            if (i > 0) {
                json.append(',');
            }
            json.append(
                    "{\"new\":{\"name\":\"%s\",\"category\":\"spring\",\"summary\":\"s\"},\"fileNo\":%s,\"lineHint\":\"L1\",\"contextNote\":\"%s 설명\"}"
                            .formatted(nameAndFileNo[i], nameAndFileNo[i + 1], nameAndFileNo[i]));
        }
        json.append("]}");
        doReturn(new LlmResponse(json.toString(), "fake", 0, 0))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.CONCEPT));
    }

    @Test
    void AC4_안_바뀐_파일의_개념_연결은_복사하고_추출은_새로_설명한_파일만_입력으로_한다() throws IOException {
        for (String c : List.of("A", "B", "C", "D", "E")) {
            insertConcept("p1b-test-" + c);
        }
        // v1 입력은 S1~S8 순서다: A·D는 S1, B는 S2, C는 S3
        answerConcept("p1b-test-A", "1", "p1b-test-B", "2", "p1b-test-C", "3", "p1b-test-D", "1");
        Versions v = analyzedV1("ac4", project(8));
        Map<String, Map<String, Object>> v1Links = links(v.v1Analysis());
        assertThat(v1Links).hasSize(4);
        Map<String, String> next = project(8);
        next.put(ROOT + "S1.java", "class S1 { void run() { log(); } }"); // S1만 바뀜
        long v2 = v2(v, next);
        // v2 입력은 바뀐 S1 하나뿐이다: A는 그대로, E는 이번에 새로 생긴 개념 (D는 S1에서 빠짐)
        answerConcept("p1b-test-A", "1", "p1b-test-E", "1");

        pipeline.run(v2);

        assertThat(requests(v2, LlmStage.CONCEPT)).isEqualTo(1);
        String prompt = lastPrompt(v2, LlmStage.CONCEPT);
        assertThat(prompt).contains("S1.java").doesNotContain("S2.java").doesNotContain("S3.java");
        Map<String, Map<String, Object>> v2Links = links(v2);
        assertThat(v2Links)
                .containsOnlyKeys("p1b-test-A", "p1b-test-B", "p1b-test-C", "p1b-test-E");
        // 안 바뀐 파일(S2·S3)의 기준 연결은 이번 분석의 같은 경로 파일로 복사된다
        for (String c : List.of("p1b-test-B", "p1b-test-C")) {
            Map<String, Object> copied = v2Links.get(c);
            assertThat(copied.get("path")).isEqualTo(v1Links.get(c).get("path"));
            assertThat(copied.get("line_hint")).isEqualTo("L1");
            assertThat(copied.get("context_note")).isEqualTo(c + " 설명");
            assertThat(copied.get("new_in_version")).isEqualTo(false);
        }
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_concepts ac JOIN analysis_files f ON"
                                        + " f.id = ac.file_id WHERE ac.analysis_id = ? AND"
                                        + " f.analysis_id <> ?",
                                Integer.class,
                                v2,
                                v2))
                .isZero(); // 기준 분석의 파일 id를 가리키지 않는다
        assertThat(v2Links.get("p1b-test-A").get("new_in_version")).isEqualTo(false);
        assertThat(v2Links.get("p1b-test-E").get("new_in_version")).isEqualTo(true);
        assertThat(fileName(v2Links.get("p1b-test-E").get("path"))).isEqualTo("S1.java");
        // AC5: 퀴즈는 복사하지 않고 새로 만든다
        assertThat(llmCalls(v2, "quiz")).isEqualTo(1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM quizzes WHERE analysis_id = ?",
                                Integer.class,
                                v2))
                .isEqualTo(1);
    }

    @Test
    void AC4_새로_설명한_파일이_없으면_개념_추출_LLM을_부르지_않고_연결만_복사한다() throws IOException {
        for (String c : List.of("A", "B", "N")) {
            insertConcept("p1b-test-" + c);
        }
        // N은 파일 없는 연결이라 어느 파일에서 왔는지 몰라 복사하지 않는다
        answerConcept("p1b-test-A", "1", "p1b-test-B", "2", "p1b-test-N", "null");
        Versions v = analyzedV1("ac4same", project(8));
        assertThat(links(v.v1Analysis())).hasSize(3);
        long v2 = v2(v, project(8));

        pipeline.run(v2);

        assertThat(llmCalls(v2, "file")).isZero();
        assertThat(requests(v2, LlmStage.CONCEPT)).isZero();
        Map<String, Map<String, Object>> v2Links = links(v2);
        assertThat(v2Links).containsOnlyKeys("p1b-test-A", "p1b-test-B");
        assertThat(v2Links.values())
                .allSatisfy(l -> assertThat(l.get("new_in_version")).isEqualTo(false));
    }

    /**
     * #294: 기준 분석의 개념 추출이 실패해(형식 오류) 연결 없이 DONE이면, 다음 버전은 안 바뀐 파일까지 전체 파일로 추출한다. 그렇지 않으면 안 바뀐 파일의
     * 개념이 빠진 채 다음 버전의 기준이 되어 공백이 이어진다. 기준 연결이 없으므로 새 개념 표시도 하지 않는다 (기준 없음과 같다).
     */
    @Test
    void issue294_기준_분석의_개념_연결이_없으면_전체_파일로_추출한다() throws IOException {
        insertConcept("p1b-test-A");
        doReturn(new LlmResponse("형식이 틀린 응답", "fake", 0, 0))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.CONCEPT));
        Versions v = analyzedV1("i294", project(8));
        assertThat(links(v.v1Analysis())).isEmpty();
        Map<String, String> next = project(8);
        next.put(ROOT + "S1.java", "class S1 { void run() { log(); } }"); // S1만 바뀜
        long v2 = v2(v, next);
        answerConcept("p1b-test-A", "2");

        pipeline.run(v2);

        assertThat(analysisRow(v2)).containsEntry("base_analysis_id", v.v1Analysis());
        assertThat(llmCalls(v2, "file")).isEqualTo(1); // 설명은 그대로 증분(S1만)
        assertThat(requests(v2, LlmStage.CONCEPT)).isEqualTo(1);
        String prompt = lastPrompt(v2, LlmStage.CONCEPT);
        for (int i = 1; i <= 8; i++) {
            assertThat(prompt).contains("S" + i + ".java");
        }
        Map<String, Map<String, Object>> v2Links = links(v2);
        assertThat(v2Links).containsOnlyKeys("p1b-test-A");
        assertThat(v2Links.get("p1b-test-A").get("new_in_version")).isNull();
    }

    /**
     * #294: 내용이 같은 새 버전이라 설명을 모두 복사해도, 기준 분석의 개념 연결이 0개면 개념 추출 LLM을 전체 파일로 1번 부른다 (AC4의 "새로 설명한 파일이
     * 없으면 부르지 않는다"의 예외).
     */
    @Test
    void issue294_바뀐_파일이_없어도_기준_연결이_없으면_전체_파일로_추출한다() throws IOException {
        insertConcept("p1b-test-A");
        doReturn(new LlmResponse("형식이 틀린 응답", "fake", 0, 0))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.CONCEPT));
        Versions v = analyzedV1("i294same", project(8));
        assertThat(links(v.v1Analysis())).isEmpty();
        long v2 = v2(v, project(8));
        answerConcept("p1b-test-A", "3");

        pipeline.run(v2);

        assertThat(llmCalls(v2, "file")).isZero();
        assertThat(requests(v2, LlmStage.CONCEPT)).isEqualTo(1);
        String prompt = lastPrompt(v2, LlmStage.CONCEPT);
        for (int i = 1; i <= 8; i++) {
            assertThat(prompt).contains("S" + i + ".java");
        }
        Map<String, Map<String, Object>> v2Links = links(v2);
        assertThat(v2Links).containsOnlyKeys("p1b-test-A");
        assertThat(v2Links.get("p1b-test-A").get("new_in_version")).isNull();
    }

    @Test
    void AC4_복사한_연결은_추출_결과_뒤에_채워_max_links를_넘지_않는다() throws IOException {
        for (int i = 1; i <= 20; i++) {
            insertConcept("p1b-test-K%02d".formatted(i));
        }
        insertConcept("p1b-test-X");
        // v1: K01~K15는 S2~S6에 3개씩 (max-links 15, UC-3 Q3 같은 파일 연결 3개 상한)
        String[] v1Answer = new String[30];
        for (int i = 0; i < 15; i++) {
            v1Answer[i * 2] = "p1b-test-K%02d".formatted(i + 1);
            v1Answer[i * 2 + 1] = String.valueOf(2 + i % 5);
        }
        answerConcept(v1Answer);
        Versions v = analyzedV1("ac4cap", project(8));
        assertThat(links(v.v1Analysis())).hasSize(15);
        Map<String, String> next = project(8);
        next.put(ROOT + "S1.java", "class S1 { void run() { log(); } }");
        long v2 = v2(v, next);
        answerConcept("p1b-test-X", "1");

        pipeline.run(v2);

        Map<String, Map<String, Object>> v2Links = links(v2);
        assertThat(v2Links).hasSize(15).containsKey("p1b-test-X"); // 추출 결과가 먼저다
        assertThat(v2Links.get("p1b-test-X").get("new_in_version")).isEqualTo(true);
    }
}
