package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.fetch.FakeRepositoryServer;
import com.vibenote.analysis.pipeline.ExcludedFiles;
import com.vibenote.common.Level;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;

/**
 * F-05a 파이프라인 (docs/specs/F-05a-analysis-request-zip.md AC5~AC10). 행과 임시 ZIP을 직접 만들고 {@link
 * AnalysisPipeline#run}을 동기로 불러 DB를 확인한다.
 */
class AnalysisPipelineTest extends AnalysisTestSupport {

    private static final String GOOGLE_KEY = "AIza" + "k".repeat(35);

    @Autowired AnalysisPipeline pipeline;

    /** 단계 순서 확인과 예기치 못한 예외 주입용. */
    @MockitoSpyBean AnalysisService analysisService;

    /** DB 세션 시간대와 상관없이 상태 시각이 서비스 시계로 기록되는지 보려고 고정한다. */
    private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2030, 1, 2, 3, 4, 5);

    @TestBean Clock clock;

    static Clock clock() {
        return Clock.fixed(FIXED_NOW.atZone(KST).toInstant(), KST);
    }

    private long prepare(long userId, byte[] zipBytes) throws IOException {
        long id = insertAnalysis(userId, "FETCHING", null, false, "todo-app");
        Path tmp = tempZip(id);
        Files.createDirectories(tmp.getParent());
        Files.write(tmp, zipBytes);
        return id;
    }

    /** 선별 파일 (F-26a 뒤로 analysis_files에는 인덱스 전체가 있고, 설명 대상은 selected = TRUE인 행이다). */
    private List<Map<String, Object>> files(long analysisId) {
        return jdbc.queryForList(
                "SELECT path, layer, content FROM analysis_files"
                        + " JOIN file_blobs ON file_blobs.hash = analysis_files.content_hash"
                        + " WHERE analysis_id = ? AND selected = TRUE ORDER BY id",
                analysisId);
    }

    private static Map<String, String> springProject() {
        Map<String, String> entries = new LinkedHashMap<>();
        String java = "todo-app/src/main/java/com/example/todo/";
        entries.put(java + "controller/UserController.java", "class UserController {}");
        entries.put(java + "service/UserService.java", "class UserService {}");
        entries.put(java + "mapper/UserMapper.java", "interface UserMapper {}");
        entries.put(java + "domain/User.java", "class User {}");
        entries.put("todo-app/src/main/resources/mapper/UserMapper.xml", "<mapper/>");
        entries.put(
                "todo-app/src/main/resources/application.yml",
                "spring:\n  datasource:\n    password: ${DB_PASSWORD}\n");
        entries.put("todo-app/frontend/src/views/TodoView.vue", "<template><div/></template>");
        entries.put("todo-app/frontend/node_modules/vue/index.js", "module.exports = {}");
        entries.put("todo-app/build/classes/Stale.java", "class Stale {}");
        entries.put("todo-app/.env", "DB_PASSWORD=hunter2");
        entries.put("todo-app/id_rsa", "secret");
        entries.put("todo-app/logo.png", "png");
        return entries;
    }

    @Test
    void AC5_Spring_프로젝트를_선별해_저장하고_DONE이_된다() throws IOException {
        long userId = createUser("ac5", "JUNIOR");
        long id = prepare(userId, zip(springProject()));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("progress")).isEqualTo(100);
        assertThat(row.get("error_code")).isNull();
        assertThat(row.get("error_message")).isNull();

        assertThat(files(id))
                .extracting(f -> f.get("path") + " " + f.get("layer"))
                .containsExactly(
                        "src/main/java/com/example/todo/controller/UserController.java controller",
                        "src/main/java/com/example/todo/service/UserService.java service",
                        "src/main/java/com/example/todo/mapper/UserMapper.java mapper",
                        "src/main/resources/mapper/UserMapper.xml mapper",
                        "frontend/src/views/TodoView.vue vue",
                        "src/main/resources/application.yml config",
                        "src/main/java/com/example/todo/domain/User.java domain");

        assertThat(
                        jdbc.queryForList(
                                "SELECT type FROM activities WHERE user_id = ? AND target_id = ?",
                                String.class,
                                userId,
                                id))
                .containsExactly("ANALYSIS");
    }

    /**
     * F-27b AC14: mock으로 끝까지 돈 분석은 수준마다 그 수준 fixture대로 파일 설명·퀴즈를 저장한다. 선별 7개는 5 + 2 묶음이라 파일 설명은
     * fixture 1~5번과 1~2번이고, 퀴즈는 점검(UNIQUE)에서 빠지는 문항 없이 fixture 문항 그대로다.
     */
    @ParameterizedTest
    @EnumSource(Level.class)
    void F27b_AC14_수준별_mock으로_끝까지_돌면_그_수준_fixture대로_저장한다(Level level) throws IOException {
        String key = level.name().toLowerCase(Locale.ROOT);
        long id = prepare(createUser("f27bac14" + key, "JUNIOR"), zip(springProject()));
        jdbc.update("UPDATE analyses SET level = ? WHERE id = ?", level.name(), id);
        Path fixtures = Path.of("src/main/resources/llm-fixtures");
        JsonNode fileFixture =
                objectMapper
                        .readTree(Files.readString(fixtures.resolve("file/" + key + ".json")))
                        .path("files");
        JsonNode quizFixture =
                objectMapper
                        .readTree(Files.readString(fixtures.resolve("quiz/" + key + ".json")))
                        .path("questions");

        pipeline.run(id);

        assertThat(analysisRow(id).get("status")).isEqualTo("DONE");
        List<String> explained =
                jdbc.queryForList(
                        "SELECT summary FROM analysis_files WHERE analysis_id = ? AND selected ="
                                + " TRUE",
                        String.class,
                        id);
        assertThat(explained)
                .containsExactlyInAnyOrder(
                        fileFixture.get(0).path("explanation").asString(),
                        fileFixture.get(1).path("explanation").asString(),
                        fileFixture.get(2).path("explanation").asString(),
                        fileFixture.get(3).path("explanation").asString(),
                        fileFixture.get(4).path("explanation").asString(),
                        fileFixture.get(0).path("explanation").asString(),
                        fileFixture.get(1).path("explanation").asString());
        assertThat(
                        jdbc.queryForList(
                                "SELECT q.question FROM quiz_questions q JOIN quizzes z ON z.id ="
                                        + " q.quiz_id WHERE z.analysis_id = ? ORDER BY q.id",
                                String.class,
                                id))
                .containsExactlyElementsOf(
                        // AU-1 AC6: fixture에 섞은 규칙 위반 문항("파서가 버림")은 저장되지 않는다
                        quizFixture
                                .valueStream()
                                .map(q -> q.path("question").asString())
                                .filter(q -> !q.contains("파서가 버림"))
                                .toList());
    }

    @Test
    void AC5_단계를_FETCHING_FILTERING_SELECTING_EXPLAINING_EXTRACTING_QUIZ_순서로_거친다()
            throws IOException {
        long id = prepare(createUser("ac5order", "JUNIOR"), zip(springProject()));

        pipeline.run(id);

        InOrder order = inOrder(analysisService);
        order.verify(analysisService).advance(id, AnalysisStatus.FETCHING, 5);
        order.verify(analysisService).advance(id, AnalysisStatus.FILTERING, 15);
        order.verify(analysisService).advance(id, AnalysisStatus.SELECTING, 25);
        // F-06이 SELECTING 뒤에 EXPLAINING을 끼웠다 (F-06 AC1)
        order.verify(analysisService).advance(id, AnalysisStatus.EXPLAINING, 40);
        // F-08이 EXPLAINING 뒤에 EXTRACTING을 끼웠다 (F-08 AC1)
        order.verify(analysisService).advance(id, AnalysisStatus.EXTRACTING, 70);
        // F-14가 EXTRACTING 뒤에 QUIZ를 끼웠다 (F-14 AC1)
        order.verify(analysisService).advance(id, AnalysisStatus.QUIZ, 85);
        order.verify(analysisService).complete(eq(id));
    }

    @Test
    void AC6_저장된_내용에서_키와_비밀_설정값이_가려진다() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put(
                "p/src/main/java/GeminiController.java",
                "class GeminiController {\n  String key = \"" + GOOGLE_KEY + "\";\n}");
        entries.put(
                "p/src/main/resources/application.yml",
                "spring:\n  datasource:\n    password: hunter2\n    username: ${DB_USERNAME}\n"
                        + "db:\n  password: ${DB_PASSWORD}\napp:\n  api-key: xyz\n");
        entries.put(
                "p/src/main/resources/application.properties", "jwt.secret=abc\nserver.port=8080");
        long id = prepare(createUser("ac6", "JUNIOR"), zip(entries));

        pipeline.run(id);

        assertThat(analysisRow(id).get("status")).isEqualTo("DONE");
        Map<String, String> saved = new LinkedHashMap<>();
        files(id).forEach(f -> saved.put((String) f.get("path"), (String) f.get("content")));
        assertThat(saved.get("src/main/java/GeminiController.java"))
                .isEqualTo("class GeminiController {\n  String key = \"[REDACTED]\";\n}");
        assertThat(saved.get("src/main/resources/application.yml"))
                .isEqualTo(
                        "spring:\n  datasource:\n    password: [REDACTED]\n"
                                + "    username: ${DB_USERNAME}\n"
                                + "db:\n  password: ${DB_PASSWORD}\napp:\n  api-key: [REDACTED]\n");
        assertThat(saved.get("src/main/resources/application.properties"))
                .isEqualTo("jwt.secret=[REDACTED]\nserver.port=8080");
        assertThat(String.join("\n", saved.values()))
                .doesNotContain(GOOGLE_KEY, "hunter2", "xyz", "=abc");
    }

    @Test
    void F26a_AC2_지원_파일이_201개여도_413이_아니고_DONE이다() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        for (int i = 0; i < 201; i++) {
            entries.put("p/F" + i + ".java", "class F" + i + " {}");
        }
        long id = prepare(createUser("ac7many", "JUNIOR"), zip(entries));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("error_code")).isNull();
    }

    @Test
    void AC7_지원_파일이_200개면_DONE이고_30개만_저장한다() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        for (int i = 0; i < 198; i++) {
            entries.put(String.format("p/u/Util%03d.java", i), "class U {}");
        }
        entries.put("p/web/HomeController.java", "class HomeController {}");
        // 1MB 초과 파일은 읽지 않고 건너뛴다
        entries.put("p/Huge.java", "x".repeat(1024 * 1024 + 1));
        long id = prepare(createUser("ac7select", "JUNIOR"), zip(entries));

        pipeline.run(id);

        assertThat(analysisRow(id).get("status")).isEqualTo("DONE");
        List<Map<String, Object>> saved = files(id);
        assertThat(saved).hasSize(30);
        assertThat(saved.get(0).get("path")).isEqualTo("web/HomeController.java");
        assertThat(saved).extracting(f -> f.get("path")).doesNotContain("Huge.java");
    }

    @Test
    void F26a_AC2_읽은_합계가_10MB를_넘어도_413이_아니고_DONE이다() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        for (int i = 0; i < 11; i++) {
            entries.put("p/F" + i + ".java", "class F" + i + " {}\n//" + "x".repeat(1_000_000));
        }
        long id = prepare(createUser("ac7size", "JUNIOR"), zip(entries));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("error_code")).isNull();
    }

    /** 코드 480 + controller 1 + test 10 + doc 9 = 인덱스 500개, 1MB 초과 1개는 버린다. */
    private static Map<String, String> indexOf500() {
        Map<String, String> entries = new LinkedHashMap<>();
        for (int i = 0; i < 480; i++) {
            entries.put(String.format("p/u/Util%03d.java", i), "class Util" + i + " {}");
        }
        // 선별되지 않을 파일에 키를 넣어 인덱스 전체가 가려지는지 본다
        entries.put("p/u/Util479.java", "class Util479 { String k = \"" + GOOGLE_KEY + "\"; }");
        entries.put("p/web/HomeController.java", "class HomeController {}");
        for (int i = 0; i < 10; i++) {
            entries.put("p/src/test/java/T" + i + "Test.java", "class T" + i + "Test {}");
        }
        for (int i = 0; i < 9; i++) {
            entries.put("p/docs/d" + i + ".md", "# doc " + i);
        }
        entries.put("p/Huge.java", "x".repeat(1024 * 1024 + 1));
        return entries;
    }

    @Test
    void F26a_AC8_인덱스_전체를_가려_저장하고_30개만_selected다() throws IOException {
        long id = prepare(createUser("f26ac8", "JUNIOR"), zip(indexOf500()));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("indexed_files")).isEqualTo(500);
        assertThat(row.get("dropped_files")).isEqualTo(1);

        List<Map<String, Object>> all =
                jdbc.queryForList(
                        "SELECT id, path, layer, selected, importance, content, summary FROM"
                                + " analysis_files JOIN file_blobs ON file_blobs.hash ="
                                + " analysis_files.content_hash WHERE analysis_id = ? ORDER BY id",
                        id);
        assertThat(all).hasSize(500);
        assertThat(all).filteredOn(f -> Boolean.TRUE.equals(f.get("selected"))).hasSize(30);
        assertThat(all)
                .extracting(f -> (String) f.get("content"))
                .noneMatch(c -> c.contains(GOOGLE_KEY));
        assertThat(all)
                .filteredOn(f -> f.get("path").equals("u/Util479.java"))
                .singleElement()
                .satisfies(f -> assertThat(f.get("selected")).isEqualTo(false));
        // 선별 파일이 먼저 저장된다 (5.4절 7): 앞 30행이 선별, 뒤 470행은 선별되지 않음
        assertThat(all.subList(0, 30)).allMatch(f -> Boolean.TRUE.equals(f.get("selected")));
        assertThat(all.subList(30, 500)).allMatch(f -> Boolean.FALSE.equals(f.get("selected")));
        // test·doc은 점수가 없고, 후보는 점수가 있다
        assertThat(all)
                .filteredOn(f -> List.of("test", "doc").contains(f.get("layer")))
                .hasSize(19)
                .allMatch(f -> f.get("importance") == null);
        assertThat(all)
                .filteredOn(f -> !List.of("test", "doc").contains(f.get("layer")))
                .allMatch(f -> f.get("importance") != null);
    }

    @Test
    void F26a_AC9_개요용_인덱스_조회는_루트_README만_내용을_읽는다() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("p/Readme.md", "# 소개");
        entries.put("p/web/HomeController.java", "class HomeController {}");
        entries.put("p/docs/README.md", "# 하위 문서");
        long id = prepare(createUser("f26ac9", "JUNIOR"), zip(entries));
        pipeline.run(id);

        List<AnalysisFile> index = analysisService.findIndexFiles(id);

        assertThat(index)
                .extracting(AnalysisFile::getPath, AnalysisFile::getContent)
                .containsExactlyInAnyOrder(
                        tuple("Readme.md", "# 소개"),
                        tuple("web/HomeController.java", null),
                        tuple("docs/README.md", null));
    }

    @Test
    void UC3_AC8_개요용_인덱스_조회는_빌드_package_json_application_설정_내용도_읽고_분석은_감지_스택과_읽지_않은_확장자를_준다()
            throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("p/build.gradle", "dependencies { runtimeOnly 'org.xerial:sqlite-jdbc:3' }");
        entries.put("p/web/package.json", "{\"dependencies\":{\"vue\":\"3\"}}");
        entries.put("p/src/main/resources/application-dev.yml", "url: jdbc:sqlite:./app.db");
        entries.put("p/src/main/resources/other.yml", "a: 1");
        entries.put("p/web/HomeController.java", "class HomeController {}");
        entries.put("p/schema/a.graphqls", "type Query { a: Int }");
        long id = prepare(createUser("uc3ac8", "JUNIOR"), zip(entries));
        pipeline.run(id);

        List<AnalysisFile> index = analysisService.findIndexFiles(id);

        assertThat(index)
                .filteredOn(f -> f.getContent() != null)
                .extracting(AnalysisFile::getPath)
                .containsExactlyInAnyOrder(
                        "build.gradle",
                        "web/package.json",
                        "src/main/resources/application-dev.yml");
        com.vibenote.analysis.domain.Analysis analysis = analysisService.findForPipeline(id);
        assertThat(analysis.getStackSummary()).isEqualTo("Vue 프런트, DB SQLite");
        assertThat(analysis.getUnsupportedExtensionsJson()).contains("graphqls");
    }

    @Test
    void F26a_AC8_설명과_개념_연결은_선별_파일만_본다() throws IOException {
        long id = prepare(createUser("f26ac8b", "JUNIOR"), zip(indexOf500()));

        pipeline.run(id);

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_files WHERE analysis_id = ? AND"
                                        + " selected = FALSE AND (summary IS NOT NULL OR role IS"
                                        + " NOT NULL)",
                                Integer.class,
                                id))
                .isZero();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_concepts ac JOIN analysis_files f"
                                        + " ON f.id = ac.file_id WHERE ac.analysis_id = ? AND"
                                        + " f.selected = FALSE",
                                Integer.class,
                                id))
                .isZero();
    }

    @Test
    void F26b_AC8_개요_API는_선별_controller_먼저_선별_밖_controller를_이어서_담는다() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        for (int i = 0; i < 35; i++) {
            entries.put(
                    String.format("p/web/C%02dController.java", i),
                    String.format(
                            "@RestController class C%02dController {\n"
                                    + "  @GetMapping(\"/api/c%02d\") void get() {}\n}",
                            i, i));
        }
        long id = prepare(createUser("f26bac8", "JUNIOR"), zip(entries));

        pipeline.run(id);

        assertThat(analysisRow(id).get("status")).isEqualTo("DONE");
        Map<Long, Boolean> selected = new java.util.HashMap<>();
        jdbc.queryForList("SELECT id, selected FROM analysis_files WHERE analysis_id = ?", id)
                .forEach(
                        r ->
                                selected.put(
                                        ((Number) r.get("id")).longValue(),
                                        (Boolean) r.get("selected")));
        assertThat(selected.values()).filteredOn(Boolean.TRUE::equals).hasSize(30);
        JsonNode apis =
                objectMapper
                        .readTree(
                                jdbc.queryForObject(
                                        "SELECT overview FROM analyses WHERE id = ?",
                                        String.class,
                                        id))
                        .get("apis");
        assertThat(apis).hasSize(35);
        List<Boolean> flags = new java.util.ArrayList<>();
        for (JsonNode api : apis) {
            boolean flag = api.get("fileSelected").asBoolean();
            assertThat(flag).isEqualTo(selected.get(api.get("fileId").asLong()));
            flags.add(flag);
        }
        // 선별 controller의 API 30개가 먼저, 선별 밖 5개가 뒤에 온다
        assertThat(flags.subList(0, 30)).containsOnly(true);
        assertThat(flags.subList(30, 35)).containsOnly(false);
        // 구조 계산이 다시 훑는 controller 조회: 선별 여부와 상관없이 controller만, 내용·selected 포함
        List<AnalysisFile> controllers = analysisService.findControllerFiles(id);
        assertThat(controllers).hasSize(35).allMatch(f -> f.getContent() != null);
        assertThat(controllers).filteredOn(f -> !f.isSelected()).hasSize(5);
    }

    @Test
    void AC8_지원_스택_코드가_없으면_FAILED_ANALYSIS_415() throws IOException {
        long id =
                prepare(
                        createUser("ac8", "JUNIOR"),
                        zip(Map.of("p/app.py", "print(1)", "p/application.yml", "a: b")));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_415");
        assertThat(row.get("error_message"))
                .isEqualTo("분석할 수 있는 코드가 없습니다. Java·Spring·MyBatis·JavaScript·Vue 프로젝트만 지원합니다.");
        assertThat(files(id)).isEmpty();
    }

    @Test
    void AC9_루트_밖_경로가_있으면_FAILED_ANALYSIS_400이고_밖에_파일이_생기지_않는다() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("p/A.java", "class A {}");
        entries.put("../../evil.java", "class Evil {}");
        long id = prepare(createUser("ac9slip", "JUNIOR"), zip(entries));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_400");
        assertThat(row.get("error_message"))
                .isEqualTo("ZIP 파일을 읽을 수 없습니다. 손상되었거나 허용되지 않는 경로가 들어 있습니다.");
        Path tmpDir = tempZip(id).getParent();
        assertThat(tmpDir.resolve("../../evil.java").normalize()).doesNotExist();
        assertThat(tmpDir.resolve("../evil.java").normalize()).doesNotExist();
        assertThat(Path.of("evil.java")).doesNotExist();
        assertThat(files(id)).isEmpty();
    }

    @Test
    void AC9_손상된_ZIP이면_FAILED_ANALYSIS_400() throws IOException {
        long id =
                prepare(
                        createUser("ac9broken", "JUNIOR"),
                        new byte[] {'P', 'K', 3, 4, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9});

        pipeline.run(id);

        assertThat(analysisRow(id).get("error_code")).isEqualTo("ANALYSIS_400");
    }

    @Test
    void AC10_DONE이든_FAILED든_임시_ZIP을_지운다() throws IOException {
        long done = prepare(createUser("ac10done", "JUNIOR"), zip(springProject()));
        long failed =
                prepare(createUser("ac10failed", "JUNIOR"), zip(Map.of("p/app.py", "print(1)")));

        pipeline.run(done);
        pipeline.run(failed);

        assertThat(analysisRow(done).get("status")).isEqualTo("DONE");
        assertThat(analysisRow(failed).get("status")).isEqualTo("FAILED");
        assertThat(tempZip(done)).doesNotExist();
        assertThat(tempZip(failed)).doesNotExist();
    }

    @Test
    void AC10_예기치_못한_예외는_FAILED_ANALYSIS_500이고_progress를_유지한다() throws IOException {
        long id = prepare(createUser("ac10error", "JUNIOR"), zip(springProject()));
        doThrow(new IllegalStateException("db down"))
                .when(analysisService)
                .saveFiles(anyLong(), anyList(), anyInt(), any(ExcludedFiles.class));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(row.get("error_message")).isEqualTo("분석 중 오류가 발생했습니다. 다시 요청해 주세요.");
        assertThat(row.get("progress")).isEqualTo(25);
        assertThat(tempZip(id)).doesNotExist();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM activities WHERE target_id = ?",
                                Long.class,
                                id))
                .isZero();
    }

    @Test
    void AC10_Error가_나도_FAILED_ANALYSIS_500으로_바꾸고_다시_던진다() throws IOException {
        long id = prepare(createUser("ac10fatal", "JUNIOR"), zip(springProject()));
        doThrow(new StackOverflowError())
                .when(analysisService)
                .saveFiles(anyLong(), anyList(), anyInt(), any(ExcludedFiles.class));

        assertThatThrownBy(() -> pipeline.run(id)).isInstanceOf(StackOverflowError.class);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(tempZip(id)).doesNotExist();
    }

    @Test
    void AC13_상태_변경_시각은_서비스_시계로_기록한다() throws IOException {
        long userId = createUser("ac13clock", "JUNIOR");
        long done = prepare(userId, zip(springProject()));
        long failed = prepare(userId, zip(Map.of("p/app.py", "print(1)")));
        long interrupted = insertAnalysis(userId, "FILTERING", null, false, "interrupted");

        pipeline.run(done);
        pipeline.run(failed);
        analysisService.failInterrupted("restart");

        for (long id : List.of(done, failed, interrupted)) {
            assertThat(analysisRow(id).get("updated_at"))
                    .as("analysis %d", id)
                    .isEqualTo(FIXED_NOW);
        }
    }

    // ═════════════ F-05b 저장소 URL 수집 (docs/specs/F-05b-analysis-request-url.md AC4·AC6·AC11)
    // ═════════════

    /** 가짜 GitHub·GitLab 서버. 테스트마다 다른 저장소 경로를 쓴다. */
    static final FakeRepositoryServer REPOSITORY = new FakeRepositoryServer();

    @DynamicPropertySource
    static void repositoryServer(DynamicPropertyRegistry registry) {
        registry.add("analysis.fetch.github-api-base", REPOSITORY::base);
        registry.add("analysis.fetch.gitlab-api-base", () -> REPOSITORY.base() + "/api/v4");
        registry.add("analysis.fetch.allowed-hosts", () -> "localhost");
    }

    @AfterAll
    static void closeRepositoryServer() {
        REPOSITORY.close();
    }

    /** springProject()의 최상위 폴더를 GitHub zipball 형식({owner}-{repo}-{sha})으로 바꾼다. */
    private static byte[] githubArchive(Map<String, String> entries) {
        Map<String, String> renamed = new LinkedHashMap<>();
        entries.forEach(
                (path, content) ->
                        renamed.put(
                                path.replaceFirst("^todo-app/", "octo-todo-app-1a2b3c4/"),
                                content));
        return zip(renamed);
    }

    @Test
    void F05b_AC4_GitHub_저장소를_받아_선별하고_DONE이_되며_임시_파일을_지운다() {
        long userId = createUser("b4github", "JUNIOR");
        long id = insertUrlAnalysis(userId, "https://github.com/octo/b4-app");
        REPOSITORY
                .on(
                        "/repos/octo/b4-app/zipball",
                        FakeRepositoryServer.redirect(
                                302, REPOSITORY.base() + "/codeload/octo/b4-app/zip/main"))
                .on(
                        "/codeload/octo/b4-app/zip/main",
                        FakeRepositoryServer.zip(githubArchive(springProject())));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("error_code")).isNull();
        assertThat(files(id))
                .extracting(f -> (String) f.get("path"))
                .contains("src/main/java/com/example/todo/controller/UserController.java")
                .allSatisfy(path -> assertThat(path).doesNotStartWith("octo-todo-app"));
        assertThat(tempZip(id)).doesNotExist();
    }

    @Test
    void F05b_AC5_GitLab_저장소를_받아_DONE이_된다() {
        long userId = createUser("b5gitlab", "JUNIOR");
        long id = insertUrlAnalysis(userId, "https://gitlab.com/group/sub/b5-app");
        REPOSITORY.on(
                "/api/v4/projects/group%2Fsub%2Fb5-app/repository/archive.zip",
                FakeRepositoryServer.zip(zip(springProject())));

        pipeline.run(id);

        assertThat(analysisRow(id).get("status")).isEqualTo("DONE");
        assertThat(tempZip(id)).doesNotExist();
    }

    @Test
    void F05b_AC6_저장소가_없으면_FAILED_ANALYSIS_004이고_한도를_깎지_않는다() {
        long userId = createUser("b6missing", "JUNIOR");
        long id = insertUrlAnalysis(userId, "https://github.com/octo/b6-missing");
        REPOSITORY.on("/repos/octo/b6-missing/zipball", FakeRepositoryServer.status(404));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_004");
        assertThat(row.get("error_message"))
                .isEqualTo("저장소를 찾을 수 없습니다. 공개 저장소인지, 주소가 맞는지, 기본 브랜치에 코드가 있는지 확인해 주세요.");
        assertThat(tempZip(id)).doesNotExist();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analyses WHERE user_id = ? AND status <>"
                                        + " 'FAILED'",
                                Long.class,
                                userId))
                .isZero();
    }

    @Test
    void F05b_AC11_받은_아카이브에_지원_코드가_없으면_ANALYSIS_415() {
        long userId = createUser("b11none", "JUNIOR");
        long id = insertUrlAnalysis(userId, "https://github.com/octo/b11-docs");
        REPOSITORY.on(
                "/repos/octo/b11-docs/zipball",
                FakeRepositoryServer.zip(
                        zip(
                                Map.of(
                                        "octo-b11-docs-1a2b3c4/README.md",
                                        "# docs",
                                        "octo-b11-docs-1a2b3c4/logo.png",
                                        "png"))));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_415");
        assertThat(tempZip(id)).doesNotExist();
    }

    @Test
    void F26a_AC2_받은_아카이브의_지원_파일이_200개를_넘어도_DONE이다() {
        long userId = createUser("b11many", "JUNIOR");
        long id = insertUrlAnalysis(userId, "https://github.com/octo/b11-many");
        Map<String, String> entries = new LinkedHashMap<>();
        for (int i = 0; i < 201; i++) {
            entries.put("octo-b11-many-1a2b3c4/src/A" + i + ".java", "class A" + i + " {}");
        }
        REPOSITORY.on("/repos/octo/b11-many/zipball", FakeRepositoryServer.zip(zip(entries)));

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("error_code")).isNull();
        assertThat(tempZip(id)).doesNotExist();
    }

    // ═════════════ P-1a FETCHING에서 버전 정하기 (docs/specs/P-1a-project-versions.md AC2·AC3)
    // ═════════════

    private static final String SHA_A = "aaaa4e1a7b3d5f60812c9e4a1b2c3d4e5f607182";
    private static final String SHA_B = "bbbb4e1a7b3d5f60812c9e4a1b2c3d4e5f607182";

    /** GitHub 커밋 목록 첫 항목이 {@code sha}가 되게 하고, 그 커밋 zipball을 준다. */
    private static void githubAt(String repo, String sha, String message) {
        REPOSITORY
                .on(
                        "/repos/octo/" + repo + "/commits",
                        FakeRepositoryServer.body(
                                200,
                                ("[{\"sha\":\"%s\",\"commit\":{\"message\":\"%s\","
                                     + "\"committer\":{\"date\":\"2026-11-28T05:02:11Z\"}}}]")
                                        .formatted(sha, message)
                                        .getBytes(StandardCharsets.UTF_8)))
                .on(
                        "/repos/octo/" + repo + "/zipball/" + sha,
                        FakeRepositoryServer.zip(githubArchive(springProject())));
    }

    private List<Map<String, Object>> versions(long userId) {
        return jdbc.queryForList(
                "SELECT v.* FROM project_versions v JOIN projects p ON p.id = v.project_id"
                        + " WHERE p.user_id = ? ORDER BY v.number",
                userId);
    }

    @Test
    void P1a_AC2_같은_커밋을_두_수준으로_분석하면_같은_버전에_붙고_커밋_정보를_저장한다() {
        long userId = createUser("p2same", "JUNIOR");
        githubAt("p2-same", SHA_A, "feat: JWT 로그인");
        long beginner = insertUrlAnalysis(userId, "https://github.com/octo/p2-same");
        long senior = insertUrlAnalysis(userId, "https://github.com/octo/p2-same");
        jdbc.update("UPDATE analyses SET level = 'SENIOR' WHERE id = ?", senior);

        pipeline.run(beginner);
        pipeline.run(senior);

        assertThat(analysisRow(beginner).get("status")).isEqualTo("DONE");
        assertThat(analysisRow(senior).get("status")).isEqualTo("DONE");
        List<Map<String, Object>> versions = versions(userId);
        assertThat(versions).hasSize(1);
        Map<String, Object> v1 = versions.get(0);
        assertThat(v1.get("number")).isEqualTo(1);
        assertThat(v1.get("commit_sha")).isEqualTo(SHA_A);
        assertThat(v1.get("commit_message")).isEqualTo("feat: JWT 로그인");
        assertThat(v1.get("committed_at")).isEqualTo(LocalDateTime.of(2026, 11, 28, 14, 2, 11));
        assertThat(analysisRow(beginner).get("project_version_id")).isEqualTo(v1.get("id"));
        assertThat(analysisRow(senior).get("project_version_id")).isEqualTo(v1.get("id"));
        assertThat(REPOSITORY.requests())
                .extracting(FakeRepositoryServer.Recorded::rawPath)
                .contains("/repos/octo/p2-same/zipball/" + SHA_A)
                .doesNotContain("/repos/octo/p2-same/zipball");
    }

    @Test
    void P1a_AC2_새_커밋이면_최대_번호_더하기_1인_새_버전에_붙는다() {
        long userId = createUser("p2next", "JUNIOR");
        githubAt("p2-next", SHA_A, "feat: 첫 커밋");
        long first = insertUrlAnalysis(userId, "https://github.com/octo/p2-next");
        pipeline.run(first);

        githubAt("p2-next", SHA_B, "feat: 둘째 커밋");
        long second = insertUrlAnalysis(userId, "https://github.com/octo/p2-next");
        pipeline.run(second);

        List<Map<String, Object>> versions = versions(userId);
        assertThat(versions)
                .extracting(v -> v.get("number"), v -> v.get("commit_sha"))
                .containsExactly(tuple(1, SHA_A), tuple(2, SHA_B));
        assertThat(analysisRow(second).get("project_version_id"))
                .isEqualTo(versions.get(1).get("id"));
    }

    @Test
    void P1a_AC3_커밋_조회가_실패하면_기본_브랜치를_받고_커밋_정보_없는_새_버전에_붙는다() {
        long userId = createUser("p3nocommit", "JUNIOR");
        REPOSITORY
                .on("/repos/octo/p3-nocommit/commits", FakeRepositoryServer.status(503))
                .on(
                        "/repos/octo/p3-nocommit/zipball",
                        FakeRepositoryServer.zip(githubArchive(springProject())));
        long first = insertUrlAnalysis(userId, "https://github.com/octo/p3-nocommit");
        long second = insertUrlAnalysis(userId, "https://github.com/octo/p3-nocommit");

        pipeline.run(first);
        pipeline.run(second);

        assertThat(analysisRow(first).get("status")).isEqualTo("DONE");
        assertThat(analysisRow(first).get("error_code")).isNull();
        List<Map<String, Object>> versions = versions(userId);
        assertThat(versions)
                .extracting(
                        v -> v.get("number"),
                        v -> v.get("commit_sha"),
                        v -> v.get("commit_message"))
                .containsExactly(tuple(1, null, null), tuple(2, null, null));
        assertThat(analysisRow(first).get("project_version_id"))
                .isEqualTo(versions.get(0).get("id"));
        assertThat(analysisRow(second).get("project_version_id"))
                .isEqualTo(versions.get(1).get("id"));
    }

    @Test
    void P1a_AC3_아카이브_받기가_실패하면_지금과_같은_코드로_FAILED이고_버전을_만들지_않는다() {
        long userId = createUser("p3fail", "JUNIOR");
        githubAt("p3-fail", SHA_A, "feat: 받기 실패");
        REPOSITORY.on("/repos/octo/p3-fail/zipball/" + SHA_A, FakeRepositoryServer.status(404));
        long id = insertUrlAnalysis(userId, "https://github.com/octo/p3-fail");

        pipeline.run(id);

        Map<String, Object> row = analysisRow(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_004");
        assertThat(row.get("project_version_id")).isNull();
        assertThat(versions(userId)).isEmpty();
        assertThat(tempZip(id)).doesNotExist();
    }
}
