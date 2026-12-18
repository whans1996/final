package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ApiDetector;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.structure.AnalysisStructureResponse;
import com.vibenote.analysis.structure.StructureAnalyzer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** AX-1 AC22 정적 요청 경로. 입력은 테스트 안에서 만든 가짜 할 일 프로젝트다 (eval 데이터 금지, 저장소 자신의 구조를 본뜸). */
class StaticRouteBuilderTest {

    private static AnalysisFile file(long id, String path, String layer, String content) {
        AnalysisFile f = new AnalysisFile();
        f.setId(id);
        f.setAnalysisId(1L);
        f.setPath(path);
        f.setLayer(layer);
        f.setContent(content);
        f.setSelected(true);
        return f;
    }

    static final String API_JS =
            """
            import axios from 'axios'

            export function addTodo(title) {
              return axios.post('/api/todos', { title })
            }
            """;

    static final String CONTROLLER =
            """
            package com.example.todo.web;

            import com.example.todo.service.TodoService;

            @RestController
            @RequestMapping("/api/todos")
            public class TodoController {
                private final TodoService todoService;

                TodoController(TodoService todoService) {
                    this.todoService = todoService;
                }

                @PostMapping
                @PreAuthorize("isAuthenticated()")
                public ResponseEntity<Long> create(@Valid @RequestBody String title) {
                    long id = todoService.create(title);
                    return ResponseEntity.ok(id);
                }

                @GetMapping("/{id}")
                public String one(@PathVariable long id) {
                    return "todo-" + id;
                }
            }
            """;

    static final String SERVICE =
            """
            package com.example.todo.service;

            import com.example.todo.mapper.TodoMapper;

            @Service
            public class TodoService {
                private final TodoMapper todoMapper;

                TodoService(TodoMapper todoMapper) {
                    this.todoMapper = todoMapper;
                }

                public long create(String title) {
                    if (title.isBlank()) {
                        throw new IllegalArgumentException();
                    }
                    return todoMapper.insert(title);
                }
            }
            """;

    static final String MAPPER =
            """
            package com.example.todo.mapper;

            @Mapper
            public interface TodoMapper {
                long insert(String title);
            }
            """;

    static final String XML =
            """
            <?xml version="1.0" encoding="UTF-8" ?>
            <mapper namespace="com.example.todo.mapper.TodoMapper">
                <insert id="insert">
                    INSERT INTO todos (title) VALUES (#{title})
                </insert>
            </mapper>
            """;

    private static List<AnalysisFile> project() {
        List<AnalysisFile> files = new ArrayList<>();
        files.add(file(10, "frontend/src/api/todo.js", "js", API_JS));
        files.add(
                file(
                        20,
                        "backend/src/main/java/com/example/todo/web/TodoController.java",
                        "controller",
                        CONTROLLER));
        files.add(
                file(
                        30,
                        "backend/src/main/java/com/example/todo/service/TodoService.java",
                        "service",
                        SERVICE));
        files.add(
                file(
                        40,
                        "backend/src/main/java/com/example/todo/mapper/TodoMapper.java",
                        "mapper",
                        MAPPER));
        files.add(file(50, "backend/src/main/resources/mapper/TodoMapper.xml", "mapper", XML));
        return files;
    }

    private static List<StaticRoute> build(List<AnalysisFile> files) {
        List<ApiEndpoint> apis =
                ApiDetector.scan(
                                files.stream()
                                        .filter(f -> f.getLayer().equals("controller"))
                                        .toList())
                        .apis();
        AnalysisStructureResponse structure =
                new StructureAnalyzer(Integer.MAX_VALUE, 100).analyze(files, apis, null);
        return StaticRouteBuilder.build(files, structure, apis);
    }

    private static StaticRoute route(List<StaticRoute> routes, String method, String path) {
        return routes.stream()
                .filter(r -> r.method().equals(method) && r.path().equals(path))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void AC22_FE_호출에서_컨트롤러_서비스_매퍼_XML까지_단계와_줄_범위를_코드로_잇는다() {
        StaticRoute post = route(build(project()), "POST", "/api/todos");

        assertThat(post.steps())
                .extracting(
                        RouteStep::order,
                        RouteStep::layer,
                        RouteStep::fileId,
                        RouteStep::symbol,
                        RouteStep::startLine,
                        RouteStep::endLine)
                .containsExactly(
                        tuple(1, "js", 10L, "addTodo", 3, 5),
                        tuple(2, "controller", 20L, "create", 16, 19),
                        tuple(3, "service", 30L, "create", 13, 18),
                        tuple(4, "mapper", 40L, "insert", 5, 5),
                        tuple(5, "mapper", 50L, "insert", 3, 5));
        assertThat(post.steps()).allMatch(s -> s.sentence() == null && s.grounded());
    }

    @Test
    void AC22_다음_층을_부르지_않는_메서드에서_멈추고_FE_호출이_없으면_컨트롤러부터다() {
        StaticRoute one = route(build(project()), "GET", "/api/todos/{id}");

        assertThat(one.steps())
                .extracting(RouteStep::order, RouteStep::fileId, RouteStep::symbol)
                .containsExactly(tuple(1, 20L, "one"));
    }

    @Test
    void AC22_서비스가_매퍼를_참조하지_않으면_서비스_단계에서_멈춘다() {
        List<AnalysisFile> files = new ArrayList<>(project());
        files.removeIf(f -> f.getId() == 40L || f.getId() == 50L);

        StaticRoute post = route(build(files), "POST", "/api/todos");

        assertThat(post.steps())
                .extracting(RouteStep::symbol)
                .containsExactly("addTodo", "create", "create");
    }

    @Test
    void AC22_같은_이름_메서드가_여러_서비스에_있으면_호출_수신자의_타입으로_고른다_Codex_리뷰() {
        List<AnalysisFile> files = new ArrayList<>(project());
        files.removeIf(f -> f.getId() == 20L);
        // 감사 서비스를 먼저 참조하고 같은 이름 create()가 있지만, 본문은 todoService.create()만 부른다
        files.add(
                file(
                        20,
                        "backend/src/main/java/com/example/todo/web/TodoController.java",
                        "controller",
                        CONTROLLER
                                .replace(
                                        "import com.example.todo.service.TodoService;",
                                        "import com.example.todo.audit.AuditService;\n"
                                                + "import com.example.todo.service.TodoService;")
                                .replace(
                                        "    private final TodoService todoService;",
                                        "    private final AuditService auditService;\n"
                                                + "    private final TodoService todoService;")));
        files.add(
                file(
                        60,
                        "backend/src/main/java/com/example/todo/audit/AuditService.java",
                        "service",
                        """
                        package com.example.todo.audit;

                        public class AuditService {
                            public long create(String title) {
                                return 0L;
                            }
                        }
                        """));

        StaticRoute post = route(build(files), "POST", "/api/todos");

        assertThat(post.steps())
                .extracting(RouteStep::fileId)
                .containsExactly(10L, 20L, 30L, 40L, 50L);
    }

    @Test
    void AC22_주석과_문자열_속_호출은_건너뛰고_실제_호출로_잇는다_Codex_리뷰() {
        List<AnalysisFile> files = new ArrayList<>(project());
        files.removeIf(f -> f.getId() == 20L || f.getId() == 30L);
        files.add(
                file(
                        20,
                        "backend/src/main/java/com/example/todo/web/TodoController.java",
                        "controller",
                        CONTROLLER.replace(
                                "        long id = todoService.create(title);",
                                "        // todoService.remove(title);\n"
                                        + "        /* todoService.remove(title); */\n"
                                        + "        String hint = \"todoService.remove(title)\";\n"
                                        + "        long id = todoService.create(title);")));
        files.add(
                file(
                        30,
                        "backend/src/main/java/com/example/todo/service/TodoService.java",
                        "service",
                        SERVICE.replace(
                                "    public long create(String title) {",
                                "    public void remove(String title) {\n"
                                        + "        todoMapper.insert(title);\n"
                                        + "    }\n\n"
                                        + "    public long create(String title) {")));

        StaticRoute post = route(build(files), "POST", "/api/todos");

        assertThat(post.steps())
                .extracting(RouteStep::fileId, RouteStep::symbol)
                .contains(tuple(30L, "create"))
                .doesNotContain(tuple(30L, "remove"));
    }

    @Test
    void AC22_서비스_인터페이스는_본문이_있는_구현_메서드로_잇는다() {
        List<AnalysisFile> files = new ArrayList<>(project());
        files.removeIf(f -> f.getId() == 30L);
        files.add(
                file(
                        31,
                        "backend/src/main/java/com/example/todo/service/TodoService.java",
                        "service",
                        """
                        package com.example.todo.service;

                        public interface TodoService {
                            long create(String title);
                        }
                        """));
        files.add(
                file(
                        32,
                        "backend/src/main/java/com/example/todo/service/TodoServiceImpl.java",
                        "service",
                        SERVICE.replace(
                                        "public class TodoService {",
                                        "public class TodoServiceImpl implements TodoService {")
                                .replace("TodoService(TodoMapper", "TodoServiceImpl(TodoMapper")));

        StaticRoute post = route(build(files), "POST", "/api/todos");

        assertThat(post.steps())
                .extracting(RouteStep::fileId, RouteStep::symbol)
                .containsExactly(
                        tuple(10L, "addTodo"),
                        tuple(20L, "create"),
                        tuple(32L, "create"),
                        tuple(40L, "insert"),
                        tuple(50L, "insert"));
    }

    @Test
    void AC22_핸들러_이름은_매핑_뒤_다른_어노테이션을_건너뛴_첫_메서드_선언이다() {
        assertThat(ApiDetector.handlers(CONTROLLER))
                .extracting(h -> h.api().method(), h -> h.api().path(), ApiDetector.Handler::name)
                .containsExactly(
                        tuple("POST", "/api/todos", "create"),
                        tuple("GET", "/api/todos/{id}", "one"));
    }
}
