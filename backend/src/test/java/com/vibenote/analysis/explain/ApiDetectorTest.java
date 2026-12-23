package com.vibenote.analysis.explain;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.domain.AnalysisFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** F-06 AC7 규칙 기반 API 탐지 (docs/specs/F-06-overview-explanation.md). */
class ApiDetectorTest {

    static AnalysisFile file(long id, String path, String layer, String content) {
        AnalysisFile f = new AnalysisFile();
        f.setId(id);
        f.setAnalysisId(1L);
        f.setPath(path);
        f.setLayer(layer);
        f.setContent(content);
        return f;
    }

    static AnalysisFile controller(long id, String content) {
        return file(id, "src/main/java/web/C" + id + ".java", "controller", content);
    }

    @Test
    void AC7_클래스_경로와_메서드_경로를_합치고_path_method_순으로_정렬한다() {
        String code =
                """
                @RestController
                @RequestMapping("/api/users")
                public class UserController {
                    @GetMapping
                    public List<User> list() { return null; }

                    @PostMapping("")
                    public User create() { return null; }

                    @GetMapping("/{id}")
                    public User get(@PathVariable long id) { return null; }

                    @PatchMapping(value = "/{id}", produces = "application/json")
                    public User update() { return null; }

                    @DeleteMapping(path = "/{id}")
                    public void delete() {}

                    @PutMapping({"/{id}/name", "/{id}/nick"})
                    public void rename() {}
                }
                """;

        assertThat(ApiDetector.detect(List.of(controller(7, code))))
                .containsExactly(
                        new ApiEndpoint("GET", "/api/users", 7L),
                        new ApiEndpoint("POST", "/api/users", 7L),
                        new ApiEndpoint("DELETE", "/api/users/{id}", 7L),
                        new ApiEndpoint("GET", "/api/users/{id}", 7L),
                        new ApiEndpoint("PATCH", "/api/users/{id}", 7L),
                        new ApiEndpoint("PUT", "/api/users/{id}/name", 7L),
                        new ApiEndpoint("PUT", "/api/users/{id}/nick", 7L));
    }

    @Test
    void AC7_RequestMapping의_method_속성과_method가_없으면_ANY() {
        String code =
                """
                @Controller
                public class LegacyController {
                    @RequestMapping(value = "/legacy", method = RequestMethod.POST)
                    public String post() { return "x"; }

                    @RequestMapping(path = "/multi", method = {RequestMethod.GET, RequestMethod.HEAD})
                    public String multi() { return "x"; }

                    @RequestMapping("/any")
                    public String any() { return "x"; }
                }
                """;

        assertThat(ApiDetector.detect(List.of(controller(3, code))))
                .containsExactly(
                        new ApiEndpoint("ANY", "/any", 3L),
                        new ApiEndpoint("POST", "/legacy", 3L),
                        new ApiEndpoint("GET", "/multi", 3L),
                        new ApiEndpoint("HEAD", "/multi", 3L));
    }

    @Test
    void AC7_슬래시를_하나로_정규화한다() {
        String code =
                """
                @RequestMapping("api/v1/")
                class A {
                    @GetMapping("/items/") void a() {}
                    @GetMapping("//things") void b() {}
                }
                """;

        assertThat(ApiDetector.detect(List.of(controller(1, code))))
                .extracting(ApiEndpoint::path)
                .containsExactly("/api/v1/items", "/api/v1/things");
    }

    @Test
    void AC7_주석_처리된_어노테이션은_무시하고_문자열_안의_주석_기호는_그대로_둔다() {
        String code =
                """
                @RequestMapping("/api/*")
                class A {
                    // @GetMapping("/commented")
                    /* @PostMapping("/block")
                       @PutMapping("/block2") */
                    @GetMapping("/real") // trailing comment
                    void a() {}
                    /** javadoc @DeleteMapping("/doc") */
                    @GetMapping(value = "/str//*x") void b() {}
                }
                """;

        assertThat(ApiDetector.detect(List.of(controller(1, code))))
                .containsExactly(
                        new ApiEndpoint("GET", "/api/*/real", 1L),
                        new ApiEndpoint("GET", "/api/*/str/*x", 1L));
    }

    @Test
    void AC7_controller_layer_java가_아니면_보지_않고_없으면_빈_배열() {
        String code = "class S { @GetMapping(\"/x\") void a() {} }";

        assertThat(
                        ApiDetector.detect(
                                List.of(
                                        file(1, "src/S.java", "service", code),
                                        file(2, "web/x.js", "controller", code))))
                .isEmpty();
        assertThat(ApiDetector.detect(List.of(controller(3, "class Empty {}")))).isEmpty();
        assertThat(ApiDetector.detect(List.of())).isEmpty();
    }

    @Test
    void AC7_중복을_제거하고_상한으로_자른다() {
        // AU-1 AC27: 상한을 50에서 MAX_APIS(300)로 올렸다
        int n = ApiDetector.MAX_APIS + 10;
        StringBuilder code = new StringBuilder("@RequestMapping(\"/api\")\nclass A {\n");
        for (int i = 0; i < n; i++) {
            code.append(String.format("  @GetMapping(\"/r%03d\") void m%d() {}%n", i, i));
        }
        code.append("}\n");
        List<AnalysisFile> files = new ArrayList<>();
        files.add(controller(1, code.toString()));
        files.add(controller(2, code.toString()));

        List<ApiEndpoint> apis = ApiDetector.detect(files);

        assertThat(apis).hasSize(ApiDetector.MAX_APIS).doesNotHaveDuplicates();
        assertThat(apis.get(0)).isEqualTo(new ApiEndpoint("GET", "/api/r000", 1L));
        assertThat(apis.get(ApiDetector.MAX_APIS - 1).path())
                .isEqualTo("/api/r%03d".formatted(ApiDetector.MAX_APIS - 1));
    }

    @Test
    void F21a_잘렸거나_건너뛴_매핑이_있으면_목록이_불완전하다고_알린다() {
        String literal =
                "@RequestMapping(\"/api\")\nclass A {\n  @GetMapping(\"/a\") void a() {}\n}\n";
        assertThat(ApiDetector.scan(List.of(controller(1, literal))).incomplete()).isFalse();

        StringBuilder many = new StringBuilder("class A {\n");
        for (int i = 0; i <= ApiDetector.MAX_APIS; i++) {
            many.append(String.format("  @GetMapping(\"/r%03d\") void m%d() {}%n", i, i));
        }
        many.append("}\n");
        ApiDetector.Detection truncated = ApiDetector.scan(List.of(controller(1, many.toString())));
        assertThat(truncated.apis()).hasSize(ApiDetector.MAX_APIS);
        assertThat(truncated.incomplete()).isTrue();

        String constantMethod = "class A {\n  @GetMapping(Paths.X) void a() {}\n}\n";
        String constantClass = "@RequestMapping(BASE)\nclass B {\n  @GetMapping void b() {}\n}\n";
        String longPath = "class C {\n  @GetMapping(\"/" + "x".repeat(200) + "\") void c() {}\n}\n";
        for (String code : List.of(constantMethod, constantClass, longPath)) {
            assertThat(ApiDetector.scan(List.of(controller(1, code))).incomplete())
                    .as(code)
                    .isTrue();
        }
    }

    @Test
    void AC7_클래스_경로를_알_수_없으면_그_파일의_API는_건너뛴다() {
        String constant =
                """
                @RestController
                @RequestMapping(Paths.USERS)
                public class UserController {
                    @GetMapping("/{id}")
                    public User get() { return null; }
                }
                """;
        String literal =
                """
                @RestController
                @RequestMapping("/api/todos")
                public class TodoController {
                    @GetMapping
                    public List<Todo> list() { return null; }
                }
                """;

        assertThat(ApiDetector.detect(List.of(controller(1, constant), controller(2, literal))))
                .containsExactly(new ApiEndpoint("GET", "/api/todos", 2L));
    }

    @Test
    void UX17_같은_파일의_문자열_상수와_이어_붙인_경로는_읽는다() {
        String code =
                """
                @RestController
                public class JourneyController {
                    private static final String PATH = "/api/analyses/{id}/journey";
                    @GetMapping(PATH)
                    public void get() {}
                    @DeleteMapping("/api/tours/{id:\\\\d+}")
                    public void remove() {}
                    @PutMapping(PATH + "/tour")
                    public void tour() {}
                    static class A { static final String TWICE = "/a"; }
                    static class B { static final String TWICE = "/b"; }
                    @GetMapping(TWICE)
                    public void twice() {}
                }
                """;

        assertThat(ApiDetector.detect(List.of(controller(1, code))))
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("DELETE", "/api/tours/{id:\\d+}", 1L),
                        new ApiEndpoint("GET", "/api/analyses/{id}/journey", 1L),
                        new ApiEndpoint("PUT", "/api/analyses/{id}/journey/tour", 1L));
    }

    @Test
    void AC13_메서드_경로가_다른_파일의_상수면_그_메서드만_뺀다() {
        String code =
                """
                @RestController
                @RequestMapping("/api")
                public class UserController {
                    @GetMapping("/users" + "/me")
                    public User me() { return null; }

                    @GetMapping(Paths.API + "/x")
                    public User x() { return null; }

                    @PostMapping(value = BASE)
                    public User create() { return null; }

                    @PutMapping(path = {"/a", BASE})
                    public void put() {}

                    @DeleteMapping(value = {"/b", "/c"}, produces = "application/json")
                    public void delete() {}

                    @GetMapping("/ok")
                    public void ok() {}
                }
                """;

        assertThat(ApiDetector.detect(List.of(controller(1, code))))
                .containsExactly(
                        new ApiEndpoint("DELETE", "/api/b", 1L),
                        new ApiEndpoint("DELETE", "/api/c", 1L),
                        new ApiEndpoint("GET", "/api/ok", 1L),
                        new ApiEndpoint("GET", "/api/users/me", 1L));
    }

    @Test
    void AC13_클래스_경로를_모르면_그_파일을_뺀다() {
        String concat =
                """
                @RestController
                @RequestMapping(Paths.API + "/users")
                public class UserController {
                    @GetMapping("/{id}")
                    public User get() { return null; }
                }
                """;
        String valueConstant =
                """
                @RestController
                @RequestMapping(value = BASE)
                public class TodoController {
                    @GetMapping
                    public List<Todo> list() { return null; }
                }
                """;

        assertThat(ApiDetector.detect(List.of(controller(1, concat), controller(2, valueConstant))))
                .isEmpty();
    }

    @Test
    void AC13_경로가_190자를_넘으면_뺀다() {
        String tooLong = "/" + "a".repeat(190);
        String fits = "/" + "b".repeat(189);
        String code =
                "@RestController class C {\n"
                        + "  @GetMapping(\""
                        + tooLong
                        + "\") void a() {}\n"
                        + "  @GetMapping(\""
                        + fits
                        + "\") void b() {}\n"
                        + "}";

        assertThat(ApiDetector.detect(List.of(controller(1, code))))
                .containsExactly(new ApiEndpoint("GET", fits, 1L));
    }

    @Test
    void AC7_다른_파일의_같은_method_path는_목록에_하나만_두고_중복으로_따로_돌려준다() {
        // #122: 매핑 조건(params 등)만 다른 같은 method+path가 여러 파일에 있으면 구조 그래프가 한 파일로 확정하지 않게 알린다
        String a =
                """
                @RestController class A {
                    @GetMapping(value = "/todos", params = "kind=a") void a() {}
                    @GetMapping(value = "/todos", params = "kind=c") void c() {}
                }
                """;
        String b =
                """
                @RestController class B {
                    @GetMapping(value = "/todos", params = "kind=b") void b() {}
                    @PostMapping("/todos") void create() {}
                }
                """;

        ApiDetector.Detection detection =
                ApiDetector.scan(List.of(controller(2, a), controller(3, b)));

        assertThat(detection.apis())
                .containsExactly(
                        new ApiEndpoint("GET", "/todos", 2L),
                        new ApiEndpoint("POST", "/todos", 3L));
        assertThat(detection.duplicates()).containsExactly(new ApiEndpoint("GET", "/todos", 3L));
        assertThat(detection.incomplete()).isFalse();
    }

    static AnalysisFile unselected(AnalysisFile f) {
        f.setSelected(false);
        return f;
    }

    @Test
    void F26b_AC8_선별_파일의_API를_먼저_담고_같은_API는_선별_파일_것을_남긴다() {
        String outside =
                """
                @RestController class Admin {
                    @GetMapping("/a") void a() {}
                    @GetMapping("/z") void z() {}
                }
                """;
        String selected =
                """
                @RestController class Todo {
                    @GetMapping("/z") void z() {}
                    @GetMapping("/m") void m() {}
                }
                """;

        ApiDetector.Detection detection =
                ApiDetector.scan(
                        List.of(unselected(controller(5, outside)), controller(9, selected)));

        assertThat(detection.apis())
                .containsExactly(
                        new ApiEndpoint("GET", "/m", 9L, true),
                        new ApiEndpoint("GET", "/z", 9L, true),
                        new ApiEndpoint("GET", "/a", 5L, false));
        assertThat(detection.duplicates()).containsExactly(new ApiEndpoint("GET", "/z", 5L, false));
    }

    @Test
    void F26b_AC8_선별_API가_상한을_채우면_선별_밖_API는_빠지고_incomplete다() {
        StringBuilder many = new StringBuilder("@RestController class Many {\n");
        for (int i = 0; i < ApiDetector.MAX_APIS; i++) {
            many.append("@GetMapping(\"/api/z%02d\") void m%d() {}\n".formatted(i, i));
        }
        many.append("}");
        String outside = "@RestController class Admin { @GetMapping(\"/api/a\") void a() {} }";

        ApiDetector.Detection detection =
                ApiDetector.scan(
                        List.of(
                                controller(1, many.toString()),
                                unselected(controller(2, outside))));

        assertThat(detection.apis())
                .hasSize(ApiDetector.MAX_APIS)
                .allMatch(ApiEndpoint::fileSelected);
        assertThat(detection.incomplete()).isTrue();
    }

    @Test
    void F26b_AC8_fileSelected가_없는_저장된_개요는_null로_읽는다() {
        ApiEndpoint api =
                JsonMapper.builder()
                        .build()
                        .readValue(
                                "{\"method\":\"GET\",\"path\":\"/a\",\"fileId\":1}",
                                ApiEndpoint.class);

        assertThat(api.fileSelected()).isNull();
        assertThat(api.fileId()).isEqualTo(1L);
    }

    @Test
    void AU1_AC27_50개를_넘어도_모두_주고_관리자_API는_뒤로_보낸다() {
        StringBuilder many = new StringBuilder("@RestController class Many {\n");
        for (int i = 0; i < 80; i++) {
            many.append("@GetMapping(\"/api/x%02d\") void m%d() {}\n".formatted(i, i));
        }
        many.append("@GetMapping(\"/api/admin/users\") void admin() {}\n");
        many.append("@GetMapping(\"/api/zoo\") void zoo() {}\n}");

        List<ApiEndpoint> apis = ApiDetector.scan(List.of(controller(1, many.toString()))).apis();

        assertThat(apis).hasSize(82);
        assertThat(apis.getLast().path()).isEqualTo("/api/admin/users");
        assertThat(apis.get(apis.size() - 2).path()).isEqualTo("/api/zoo");
    }
}
