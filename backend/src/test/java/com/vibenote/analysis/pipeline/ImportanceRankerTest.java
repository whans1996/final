package com.vibenote.analysis.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** 중요도 선별 (F-26a 5.4절 AC5·AC6·AC7·AC11). 입력은 테스트 코드로 만든 합성 파일 목록이다 (eval 데이터 금지). */
@ExtendWith(OutputCaptureExtension.class)
class ImportanceRankerTest {

    private final ImportanceRanker ranker =
            new ImportanceRanker(new SelectionProperties(3, 50_000_000, Duration.ofSeconds(10)));

    private static SourceFile file(String path, String content) {
        return new SourceFile(path, content);
    }

    private static List<String> selectedPaths(List<RankedFile> ranked) {
        return ranked.stream().filter(RankedFile::selected).map(RankedFile::path).toList();
    }

    private static Map<String, RankedFile> byPath(List<RankedFile> ranked) {
        return ranked.stream().collect(Collectors.toMap(RankedFile::path, Function.identity()));
    }

    private static String controller(int n) {
        return """
        package a.web;

        import a.service.UsedService;

        public class C%dController {
            private final UsedService service;

            C%dController(UsedService service) {
                this.service = service;
            }

            String get() {
                return service.find();
            }
        }
        """
                .formatted(n, n);
    }

    /**
     * {@link #usedAndIdleServices} 3개 선별 (UsedService 14점, 컨트롤러 11점은 경로 순 2개, 저장 순서는 layer → 경로).
     */
    private static final List<String> EXPECTED_WITHOUT_BUILD =
            List.of(
                    "src/main/java/a/web/C1Controller.java",
                    "src/main/java/a/web/C2Controller.java",
                    "src/main/java/a/service/UsedService.java");

    /** controller 3개가 UsedService를 import·호출하고 IdleService는 아무도 쓰지 않는다. */
    private static List<SourceFile> usedAndIdleServices() {
        List<SourceFile> files = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            files.add(file("src/main/java/a/web/C" + i + "Controller.java", controller(i)));
        }
        files.add(
                file(
                        "src/main/java/a/service/UsedService.java",
                        "package a.service;\n\npublic class UsedService {\n"
                                + "    public String find() {\n        return \"x\";\n    }\n}\n"));
        files.add(
                file(
                        "src/main/java/a/service/IdleService.java",
                        "package a.service;\n\npublic class IdleService {}\n"));
        return files;
    }

    @Test
    void AC5_쓰이는_service의_importance가_높고_먼저_선별된다() {
        List<RankedFile> ranked = ranker.rank(usedAndIdleServices(), 4);

        Map<String, RankedFile> rows = byPath(ranked);
        RankedFile used = rows.get("src/main/java/a/service/UsedService.java");
        RankedFile idle = rows.get("src/main/java/a/service/IdleService.java");
        assertThat(used.importance()).isGreaterThan(idle.importance());
        // 서로 다른 파일 3개에서 들어오는 연결: service 8 + 2×3
        assertThat(used.importance()).isEqualTo(14);
        assertThat(idle.importance()).isEqualTo(8);
        assertThat(used.selected()).isTrue();
        assertThat(idle.selected()).isFalse();
    }

    @Test
    void WP5_AC20_주석_밖_Entity가_있는_domain은_가중치_5를_받는다() {
        List<RankedFile> ranked =
                ranker.rank(
                        List.of(
                                file(
                                        "src/main/java/a/domain/Todo.java",
                                        "import jakarta.persistence.Entity;\n"
                                                + "@Entity\n"
                                                + "public class Todo {}"),
                                file(
                                        "src/main/java/a/domain/Memo.java",
                                        "@jakarta.persistence.Entity(name = \"memo\")\n"
                                                + "public class Memo {}")),
                        30);

        Map<String, RankedFile> rows = byPath(ranked);
        assertThat(rows.get("src/main/java/a/domain/Todo.java").layer()).isEqualTo(Layer.DOMAIN);
        assertThat(rows.get("src/main/java/a/domain/Todo.java").importance()).isEqualTo(5);
        assertThat(rows.get("src/main/java/a/domain/Memo.java").importance()).isEqualTo(5);
    }

    @Test
    void WP5_AC20_Table만_있거나_Entity가_주석_안이면_domain_가중치_3_그대로다() {
        List<RankedFile> ranked =
                ranker.rank(
                        List.of(
                                file(
                                        "src/main/java/a/domain/Tag.java",
                                        "@Table(name = \"tags\")\npublic class Tag {}"),
                                file(
                                        "src/main/java/a/domain/Note.java",
                                        "// @Entity 로 바꿀 예정\n/* @Entity */\npublic class Note {}"),
                                file(
                                        "src/main/java/a/domain/EntityId.java",
                                        "@EntityListeners(X.class)\npublic class EntityId {}")),
                        30);

        Map<String, RankedFile> rows = byPath(ranked);
        assertThat(rows.get("src/main/java/a/domain/Tag.java").importance()).isEqualTo(3);
        assertThat(rows.get("src/main/java/a/domain/Note.java").importance()).isEqualTo(3);
        assertThat(rows.get("src/main/java/a/domain/EntityId.java").importance()).isEqualTo(3);
    }

    @Test
    void AC5_점수가_같으면_경로_오름차순이고_결과가_항상_같다() {
        List<SourceFile> files =
                List.of(
                        file("src/main/java/a/BService.java", "class BService {}"),
                        file("src/main/java/a/AService.java", "class AService {}"));

        List<RankedFile> first = ranker.rank(files, 1);
        List<RankedFile> second = ranker.rank(List.of(files.get(1), files.get(0)), 1);

        assertThat(selectedPaths(first)).containsExactly("src/main/java/a/AService.java");
        assertThat(second).isEqualTo(first);
    }

    @Test
    void AC5_진입점은_보너스_5점을_받는다() {
        List<RankedFile> ranked =
                ranker.rank(
                        List.of(
                                file(
                                        "src/main/java/a/App.java",
                                        "@SpringBootApplication\npublic class App {}"),
                                file("src/main/java/a/Plain.java", "public class Plain {}"),
                                file("frontend/src/App.vue", "<template><div/></template>"),
                                file("frontend/src/Other.vue", "<template><div/></template>"),
                                file("frontend/src/main.js", "const a = 1;"),
                                file("frontend/src/util/main.js", "const a = 1;"),
                                file("frontend/src/router/index.js", "const a = 1;")),
                        30);

        Map<String, RankedFile> rows = byPath(ranked);
        assertThat(rows.get("src/main/java/a/App.java").importance()).isEqualTo(1 + 5);
        assertThat(rows.get("src/main/java/a/Plain.java").importance()).isEqualTo(1);
        assertThat(rows.get("frontend/src/App.vue").importance()).isEqualTo(6 + 5);
        assertThat(rows.get("frontend/src/Other.vue").importance()).isEqualTo(6);
        assertThat(rows.get("frontend/src/main.js").importance()).isEqualTo(4 + 5);
        assertThat(rows.get("frontend/src/util/main.js").importance()).isEqualTo(4);
        assertThat(rows.get("frontend/src/router/index.js").importance()).isEqualTo(4 + 5);
    }

    @Test
    void AC6_BE_200개_FE_40개면_FE가_최소_10개를_받는다() {
        List<SourceFile> files = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            files.add(file("be/src/main/java/p/U%03dController.java".formatted(i), "class U {}"));
        }
        for (int i = 0; i < 40; i++) {
            files.add(file("fe/src/u%02d.js".formatted(i), "const a = 1;"));
        }

        List<String> selected = selectedPaths(ranker.rank(files, 30));

        assertThat(selected).hasSize(30);
        assertThat(selected).filteredOn(p -> p.startsWith("fe/")).hasSize(10);
    }

    @Test
    void AC6_FE_후보가_5개뿐이면_모두_고르고_남은_자리는_BE에_넘긴다() {
        List<SourceFile> files = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            files.add(file("be/src/main/java/p/U%03dController.java".formatted(i), "class U {}"));
        }
        for (int i = 0; i < 5; i++) {
            files.add(file("fe/src/u%02d.js".formatted(i), "const a = 1;"));
        }

        List<String> selected = selectedPaths(ranker.rank(files, 30));

        assertThat(selected).hasSize(30);
        assertThat(selected).filteredOn(p -> p.startsWith("fe/")).hasSize(5);
        assertThat(selected).filteredOn(p -> p.startsWith("be/")).hasSize(25);
    }

    @Test
    void AC6_한쪽만_있는_저장소는_그쪽이_30자리를_다_쓴다() {
        List<SourceFile> files = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            files.add(file("fe/src/u%02d.js".formatted(i), "const a = 1;"));
        }

        assertThat(selectedPaths(ranker.rank(files, 30))).hasSize(30);
    }

    @Test
    void AC7_test_migration_doc은_자리가_남아도_선별되지_않고_importance가_없다() {
        List<RankedFile> ranked =
                ranker.rank(
                        List.of(
                                file("src/main/java/a/A.java", "class A {}"),
                                file("src/test/java/a/ATest.java", "class ATest {}"),
                                file(
                                        "src/main/resources/db/migration/V1__a.sql",
                                        "create table a;"),
                                file("README.md", "# a")),
                        30);

        assertThat(selectedPaths(ranked)).containsExactly("src/main/java/a/A.java");
        assertThat(ranked).hasSize(4);
        assertThat(ranked)
                .filteredOn(f -> f.layer().indexOnly())
                .allSatisfy(f -> assertThat(f.importance()).isNull());
    }

    @Test
    void AC7_config_후보가_6개면_3개만_선별된다() {
        List<RankedFile> ranked =
                ranker.rank(
                        List.of(
                                file("build.gradle", "plugins {}"),
                                file("pom.xml", "<project/>"),
                                file("src/main/resources/application.yml", "a: b"),
                                file("src/main/java/a/WebConfig.java", "class WebConfig {}"),
                                file("frontend/package.json", "{}"),
                                file("frontend/vite.config.js", "export default {};"),
                                file("src/main/java/a/A.java", "class A {}"),
                                file("frontend/src/a.js", "const a = 1;")),
                        30);

        assertThat(ranked).filteredOn(f -> f.selected() && f.layer() == Layer.CONFIG).hasSize(3);
        assertThat(selectedPaths(ranked)).contains("src/main/java/a/A.java", "frontend/src/a.js");
    }

    /**
     * #159: 점수 상위 config가 몫이 찬 BE에 있어도 FE 몫의 config가 선별된다. FE 13 / 전체 46이라 FE 몫 10·BE 몫 20이고, BE 몫은
     * controller(10점) 30개로 찬다. config는 모두 5점이라 경로순이 되므로 BE의 {@code a/application*}이 전체 상위 3개가 되게
     * 두었다 (경로를 바꾸면 옛 구현도 통과해 회귀를 못 잡는다). FE config는 js·mjs·cjs를 섞어 {@code *.config.cjs}도 FE로 보는지 함께
     * 본다 (#158).
     */
    @Test
    void AC7_config_상한은_FE_BE_몫_안에서_실제로_고를_때_센다() {
        List<SourceFile> files = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            files.add(
                    file(
                            String.format("src/main/java/a/web/C%02dController.java", i),
                            "class C" + i + "Controller {}"));
        }
        for (int i = 0; i < 3; i++) {
            files.add(file("a/application" + i + ".yml", "a: b"));
        }
        for (int i = 0; i < 10; i++) {
            files.add(file("frontend/src/util" + i + ".js", "const a = 1;"));
        }
        List<String> feConfigs =
                List.of("z/tool0.config.cjs", "z/tool1.config.mjs", "z/tool2.config.js");
        feConfigs.forEach(path -> files.add(file(path, "export default {};")));

        List<RankedFile> ranked = ranker.rank(files, 30);

        assertThat(selectedPaths(ranked)).hasSize(30);
        assertThat(selectedPaths(ranked))
                .filteredOn(p -> p.startsWith("frontend/") || p.startsWith("z/"))
                .hasSize(10);
        // UC-3 Q8: application 설정 1개는 고정석으로 먼저 들어가 config 상한 1자리를 쓴다. 나머지 BE 설정은 몫이 차서 상한을 차지하지
        // 않는다.
        // 남은 2자리에 #158 확장자(cjs·mjs)가 들어가 FE 설정으로 세는지도 본다
        assertThat(ranked)
                .filteredOn(f -> f.selected() && f.layer() == Layer.CONFIG)
                .extracting(RankedFile::path)
                .containsExactlyInAnyOrder(
                        "a/application0.yml", "z/tool0.config.cjs", "z/tool1.config.mjs");
    }

    @Test
    void AC7_config_상한은_FE_BE를_합쳐_센다() {
        List<SourceFile> files = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            files.add(file("a/application" + i + ".yml", "a: b"));
            files.add(file("z/tool" + i + ".config.js", "export default {};"));
        }
        files.add(file("src/main/java/a/A.java", "class A {}"));
        files.add(file("frontend/src/a.js", "const a = 1;"));

        List<RankedFile> ranked = ranker.rank(files, 30);

        assertThat(ranked).filteredOn(f -> f.selected() && f.layer() == Layer.CONFIG).hasSize(3);
        assertThat(selectedPaths(ranked)).hasSize(5);
    }

    @Test
    void AC5_저장_순서는_선별_파일을_layer_경로순으로_먼저_그다음_나머지를_경로순() {
        List<RankedFile> ranked =
                ranker.rank(
                        List.of(
                                file("z/README.md", "# z"),
                                file("src/main/java/a/B.java", "class B {}"),
                                file("src/main/java/a/AService.java", "class AService {}"),
                                file("src/main/java/a/HomeController.java", "class H {}"),
                                file("src/test/java/a/HTest.java", "class HTest {}")),
                        2);

        assertThat(ranked)
                .extracting(RankedFile::path)
                .containsExactly(
                        "src/main/java/a/HomeController.java",
                        "src/main/java/a/AService.java",
                        "src/main/java/a/B.java",
                        "src/test/java/a/HTest.java",
                        "z/README.md");
        assertThat(selectedPaths(ranked))
                .containsExactly(
                        "src/main/java/a/HomeController.java", "src/main/java/a/AService.java");
    }

    @Test
    void F05a_AC5_후보가_다_들어가면_저장_순서는_layer와_경로순이다() {
        List<RankedFile> ranked =
                ranker.rank(
                        List.of(
                                file("z/Util.java", "u"),
                                file("a/domain/User.java", "d"),
                                file("b/BController.java", "c2"),
                                file("a/AController.java", "c1"),
                                file("App.vue", "v"),
                                file("a/UserService.java", "s"),
                                file("application.yml", "y"),
                                file("main.js", "j"),
                                file("a/UserMapper.xml", "m")),
                        30);

        assertThat(selectedPaths(ranked))
                .containsExactly(
                        "a/AController.java",
                        "b/BController.java",
                        "a/UserService.java",
                        "a/UserMapper.xml",
                        "App.vue",
                        "main.js",
                        "application.yml",
                        "a/domain/User.java",
                        "z/Util.java");
        assertThat(ranked.get(0).layer()).isEqualTo(Layer.CONTROLLER);
        assertThat(ranked.get(0).content()).isEqualTo("c1");
    }

    @Test
    void F05a_AC7_상한을_넘으면_점수_상위만_고른다() {
        List<SourceFile> files = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            files.add(file(String.format("u/Util%02d.java", i), "u"));
        }
        files.add(file("z/ZController.java", "c"));

        List<String> selected = selectedPaths(ranker.rank(files, 30));

        assertThat(selected).hasSize(30);
        assertThat(selected.get(0)).isEqualTo("z/ZController.java");
        assertThat(selected.get(29)).isEqualTo("u/Util28.java");
    }

    @Test
    void 이슈557_한_기능_폴더가_자리를_다_가져가지_않게_폴더마다_상한을_두고_남은_자리는_점수순으로_채운다() {
        // 배포 점검(12-20): 선별 30개가 모두 analysis 패키지라 인증·팀 등 다른 기능이 개요·면접에서 빠졌다
        List<SourceFile> files = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            files.add(
                    file(
                            String.format(
                                    "backend/src/main/java/com/x/analysis/web/A%02dController.java",
                                    i),
                            "c"));
        }
        files.add(file("backend/src/main/java/com/x/auth/AuthService.java", "s"));
        files.add(file("backend/src/main/java/com/x/auth/TokenService.java", "s"));
        files.add(file("backend/src/main/java/com/x/auth/LoginService.java", "s"));
        files.add(file("backend/src/main/java/com/x/team/TeamService.java", "s"));

        List<String> selected = selectedPaths(ranker.rank(files, 10));

        // 상한 = max(3, ⌈10/5⌉) = 3: 1차에 analysis 3·auth 3·team 1, 남은 3자리는 점수순(analysis 컨트롤러)
        assertThat(selected).hasSize(10);
        assertThat(selected)
                .contains(
                        "backend/src/main/java/com/x/auth/AuthService.java",
                        "backend/src/main/java/com/x/auth/LoginService.java",
                        "backend/src/main/java/com/x/auth/TokenService.java",
                        "backend/src/main/java/com/x/team/TeamService.java");
        assertThat(selected.stream().filter(p -> p.contains("/analysis/"))).hasSize(6);
    }

    @Test
    void 이슈557_기능_폴더는_자바_공통_패키지_다음_칸이고_FE는_src_아래_폴더다() {
        String base = "com/x";
        assertThat(
                        ImportanceRanker.module(
                                "backend/src/main/java/com/x/analysis/flow/FlowService.java", base))
                .isEqualTo("backend/src/main/java/com/x/analysis");
        assertThat(ImportanceRanker.module("backend/src/main/java/com/x/App.java", base))
                .isEqualTo("backend/src/main/java/com/x");
        assertThat(ImportanceRanker.module("frontend/src/components/analysis/A.vue", base))
                .isEqualTo("frontend/src/components/analysis");
        assertThat(ImportanceRanker.module("frontend/src/views/HomeView.vue", base))
                .isEqualTo("frontend/src/views");
        assertThat(ImportanceRanker.module("frontend/src/App.vue", base)).isEqualTo("frontend/src");
        assertThat(ImportanceRanker.module("backend/build.gradle", base)).isEqualTo("backend");
    }

    @Test
    void F07_AC12_선별할_때_내용으로_controller를_판정한다() {
        List<RankedFile> ranked =
                ranker.rank(
                        List.of(
                                file("a/Util.java", "class Util {}"),
                                file(
                                        "web/ArticlesApi.java",
                                        "@RestController class ArticlesApi {}")),
                        30);

        assertThat(ranked.get(0).path()).isEqualTo("web/ArticlesApi.java");
        assertThat(ranked.get(0).layer()).isEqualTo(Layer.CONTROLLER);
    }

    @Test
    void AC11_그래프_예산을_다_쓰면_실패하지_않고_연결_수_0으로_선별하고_경고를_남긴다(CapturedOutput output) {
        ImportanceRanker exhausted =
                new ImportanceRanker(new SelectionProperties(3, 0, Duration.ofSeconds(10)));

        List<RankedFile> ranked = exhausted.rank(usedAndIdleServices(), 4);

        Map<String, RankedFile> rows = byPath(ranked);
        assertThat(rows.get("src/main/java/a/service/UsedService.java").importance()).isEqualTo(8);
        assertThat(rows.get("src/main/java/a/web/C1Controller.java").importance()).isEqualTo(10);
        // 점수가 같은 두 service는 경로순: IdleService가 먼저
        assertThat(selectedPaths(ranked))
                .contains("src/main/java/a/service/IdleService.java")
                .doesNotContain("src/main/java/a/service/UsedService.java");
        assertThat(output).contains("선별 그래프 계산 예산");
    }

    @Test
    void UC3_AC11_점수가_낮은_빌드_파일과_application_설정이_선별_상한_안에_든다() {
        List<SourceFile> files = new ArrayList<>(usedAndIdleServices());
        for (int i = 1; i <= 6; i++) {
            files.add(file("src/main/java/a/web/X" + i + "Controller.java", controller(10 + i)));
        }
        files.add(file("build.gradle", "dependencies {}"));
        files.add(file("sub/build.gradle", "dependencies {}"));
        files.add(file("src/main/resources/application.yml", "a: 1"));

        List<String> selected = selectedPaths(ranker.rank(files, 4));

        assertThat(selected)
                .hasSize(4)
                .contains("build.gradle", "src/main/resources/application.yml")
                .doesNotContain("sub/build.gradle");
    }

    @Test
    void UC3_AC11_빌드_설정_파일이_없으면_기존_선별과_같다() {
        // 점수 순 그대로: 많이 쓰이는 UsedService와 앞 컨트롤러 두 개 (고정석 없음)
        assertThat(selectedPaths(ranker.rank(usedAndIdleServices(), 3)))
                .containsExactlyElementsOf(EXPECTED_WITHOUT_BUILD);
    }

    @Test
    void AS1_AC5_실행_배포_구성은_색인에만_담겨_코드_파일의_자리를_빼앗지_않는다() {
        List<SourceFile> index =
                new ArrayList<>(
                        List.of(
                                new SourceFile("compose.yml", "services: {}"),
                                new SourceFile("Dockerfile", "FROM a"),
                                new SourceFile(".github/workflows/ci.yml", "on: push")));
        for (int i = 0; i < 3; i++) {
            index.add(new SourceFile("util/U" + i + ".java", "class U" + i + " {}"));
        }

        List<RankedFile> ranked =
                new ImportanceRanker(
                                new SelectionProperties(
                                        3, 50_000_000, java.time.Duration.ofSeconds(10)))
                        .rank(index, 5);

        assertThat(ranked)
                .filteredOn(RankedFile::selected)
                .extracting(RankedFile::path)
                .containsExactly("util/U0.java", "util/U1.java", "util/U2.java");
        assertThat(ranked).hasSize(6);
    }
}
