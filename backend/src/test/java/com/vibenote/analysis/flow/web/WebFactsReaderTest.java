package com.vibenote.analysis.flow.web;

import static com.vibenote.analysis.structure.StructureFiles.file;
import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.flow.web.WebFacts.FileFacts;
import com.vibenote.analysis.flow.web.WebFacts.FilterFact;
import com.vibenote.analysis.flow.web.WebFacts.FilterKind;
import com.vibenote.analysis.structure.HttpCallSite;
import java.util.List;
import org.junit.jupiter.api.Test;

/** W-1 AC4~AC6 웹 근거 탐지 (docs/specs/W-1-web-outer-layer.md 5.2절). 입력은 테스트 안의 가짜 코드다. */
class WebFactsReaderTest {

    private static AnalysisFile unselected(AnalysisFile f) {
        f.setSelected(false);
        return f;
    }

    private static WebFacts read(List<AnalysisFile> files) {
        return WebFactsReader.read(files, List.of());
    }

    @Test
    void AC4_필터_인터셉터_보안_설정을_찾고_주석_안은_세지_않는다() {
        AnalysisFile jwt =
                file(
                        12,
                        "src/main/java/a/JwtFilter.java",
                        "config",
                        """
                        package a;
                        /* 예전에는
                           implements HandlerInterceptor 였다 */
                        public class JwtFilter
                                extends OncePerRequestFilter {
                        }
                        """);
        AnalysisFile servlet =
                file(
                        11,
                        "src/main/java/a/LogFilter.java",
                        "config",
                        "package a;\n\n"
                                + "public class LogFilter implements jakarta.servlet.Filter {}\n");
        AnalysisFile web =
                file(
                        13,
                        "src/main/java/a/Audit.java",
                        "other",
                        "@WebFilter(\"/*\")\nclass Audit {}\n");
        AnalysisFile interceptor =
                file(
                        14,
                        "src/main/java/a/Timing.java",
                        "config",
                        "class Timing implements Serializable,\n    HandlerInterceptor {}\n");
        AnalysisFile security =
                file(
                        15,
                        "src/main/java/a/SecurityConfig.java",
                        "config",
                        """
                        class SecurityConfig {
                            @Bean
                            SecurityFilterChain filterChain(HttpSecurity http) {
                                return http.build();
                            }
                        }
                        """);
        AnalysisFile commentOnly =
                file(
                        16,
                        "src/main/java/a/Note.java",
                        "other",
                        "// class X extends OncePerRequestFilter\n"
                                + "class Note { String s = \"implements Filter {\"; }\n");
        AnalysisFile notServlet =
                file(
                        17,
                        "src/main/java/a/Search.java",
                        "other",
                        "class Search implements FilterSpec {}\n");
        AnalysisFile js =
                file(
                        18,
                        "frontend/src/filter.js",
                        "js",
                        "class A extends OncePerRequestFilter {}\n");

        WebFacts facts =
                read(
                        List.of(
                                jwt,
                                servlet,
                                web,
                                interceptor,
                                security,
                                commentOnly,
                                notServlet,
                                js));

        assertThat(facts.filters())
                .containsExactly(
                        new FilterFact(
                                11, "src/main/java/a/LogFilter.java", true, 3, FilterKind.FILTER),
                        new FilterFact(
                                12, "src/main/java/a/JwtFilter.java", true, 5, FilterKind.FILTER),
                        new FilterFact(
                                13, "src/main/java/a/Audit.java", true, 1, FilterKind.FILTER),
                        new FilterFact(
                                14, "src/main/java/a/Timing.java", true, 2, FilterKind.INTERCEPTOR),
                        new FilterFact(
                                15,
                                "src/main/java/a/SecurityConfig.java",
                                true,
                                3,
                                FilterKind.SECURITY));
    }

    @Test
    void AC4_선별_밖_파일의_필터는_세지_않는다() {
        AnalysisFile outside =
                unselected(
                        file(
                                20,
                                "src/main/java/a/AuthFilter.java",
                                "config",
                                "class AuthFilter extends GenericFilterBean {}\n"));

        assertThat(read(List.of(outside)).filters()).isEmpty();
    }

    @Test
    void AC5_AC6_파일마다_Transactional_컨트롤러_JSON_첫_줄을_찾는다() {
        AnalysisFile controller =
                file(
                        101,
                        "src/main/java/a/TodoController.java",
                        "controller",
                        """
                        package a;
                        // @Transactional 은 여기 없다
                        @RestController
                        @RequestMapping("/api/todos")
                        class TodoController {}
                        """);
        AnalysisFile service =
                file(
                        102,
                        "src/main/java/a/TodoService.java",
                        "service",
                        """
                        package a;

                        @Service
                        class TodoService {
                            @org.springframework.transaction.annotation.Transactional(readOnly = true)
                            void list() {}
                            @Transactional
                            void create() {}
                        }
                        """);
        AnalysisFile mvc =
                unselected(
                        file(
                                103,
                                "src/main/java/a/PageController.java",
                                "controller",
                                """
                                @Controller
                                class PageController {
                                    @GetMapping("/x") @ResponseBody String x() { return ""; }
                                }
                                """));
        AnalysisFile advice =
                file(
                        104,
                        "src/main/java/a/Errors.java",
                        "other",
                        "@RestControllerAdvice\nclass Errors {}\n");
        AnalysisFile vue =
                file(105, "frontend/src/A.vue", "vue", "<script>@Transactional</script>\n");

        WebFacts facts = read(List.of(controller, service, mvc, advice, vue));

        assertThat(facts.files().get(101L))
                .isEqualTo(
                        new FileFacts(
                                101, "src/main/java/a/TodoController.java", true, null, 3, 3));
        assertThat(facts.files().get(102L))
                .isEqualTo(
                        // #462: 메서드에 붙은 @Transactional은 메서드별 줄로, 클래스 줄은 없다
                        new FileFacts(
                                102,
                                "src/main/java/a/TodoService.java",
                                true,
                                null,
                                null,
                                null,
                                java.util.Map.of("list", 5, "create", 7),
                                null));
        assertThat(facts.files().get(103L))
                .isEqualTo(
                        new FileFacts(
                                103, "src/main/java/a/PageController.java", false, null, 1, 3));
        // @RestControllerAdvice는 컨트롤러가 아니다
        assertThat(facts.files().get(104L).controllerLine()).isNull();
        assertThat(facts.files().get(104L).jsonLine()).isNull();
        assertThat(facts.files().get(105L))
                .isEqualTo(new FileFacts(105, "frontend/src/A.vue", true, null, null, null));
    }

    @Test
    void 구조의_httpCalls를_그대로_싣는다() {
        List<HttpCallSite> calls = List.of(new HttpCallSite(131, 42, "POST", "/api/todos"));

        assertThat(WebFactsReader.read(List.of(), calls).httpCalls()).isEqualTo(calls);
    }

    @Test
    void 이슈462_AC4_트랜잭션_근거는_메서드별_줄과_클래스_줄을_따로_찾는다() {
        AnalysisFile methodOnly =
                file(
                        21,
                        "src/main/java/a/TodoService.java",
                        "service",
                        """
                        @Service
                        public class TodoService {
                            public Todo create(TodoRequest req) { return null; }

                            @Transactional(readOnly = true)
                            @Deprecated
                            public List<Todo> findAll() { return List.of(); }
                        }
                        """);
        AnalysisFile classLevel =
                file(
                        22,
                        "src/main/java/a/UserService.java",
                        "service",
                        """
                        @Service
                        @Transactional
                        public class UserService {
                            @Transactional(propagation = Propagation.REQUIRES_NEW)
                            public void join() {}
                        }
                        """);
        AnalysisFile advice =
                file(
                        23,
                        "src/main/java/a/GlobalExceptionHandler.java",
                        "other",
                        "package a;\n\n@RestControllerAdvice\nclass GlobalExceptionHandler {\n"
                                + "  @ExceptionHandler(Exception.class) void h() {}\n}\n");
        AnalysisFile bodyAdvice =
                file(
                        24,
                        "src/main/java/a/Wrap.java",
                        "other",
                        "@ControllerAdvice\nclass Wrap implements ResponseBodyAdvice<Object> {}\n");

        // id가 더 작은 @ControllerAdvice 처리기와 테스트 레이어 처리기가 있어도 흐름 입력과 같은 하나(@RestControllerAdvice)만 근거다
        // (PR #471 Codex)
        AnalysisFile older =
                file(
                        20,
                        "src/main/java/a/OldHandler.java",
                        "other",
                        "@ControllerAdvice\nclass OldHandler { @ExceptionHandler void h() {} }\n");
        AnalysisFile testAdvice =
                file(
                        19,
                        "src/test/java/a/TestAdvice.java",
                        "test",
                        "@RestControllerAdvice\n"
                                + "class TestAdvice { @ExceptionHandler void h() {} }\n");

        WebFacts facts =
                read(List.of(methodOnly, classLevel, advice, bodyAdvice, older, testAdvice));

        FileFacts todo = facts.files().get(21L);
        assertThat(todo.transactionalLine()).isNull();
        assertThat(todo.methodTransactionalLines())
                .containsExactly(java.util.Map.entry("findAll", 5));
        FileFacts user = facts.files().get(22L);
        assertThat(user.transactionalLine()).isEqualTo(2);
        assertThat(user.methodTransactionalLines()).containsExactly(java.util.Map.entry("join", 4));
        assertThat(facts.files().get(23L).adviceLine()).isEqualTo(3);
        assertThat(todo.adviceLine()).isNull();
        // 오류 응답을 만들지 않는 advice는 예외 처리기 근거가 아니다 (리뷰 권장 2)
        assertThat(facts.files().get(24L).adviceLine()).isNull();
        assertThat(facts.files().get(20L).adviceLine()).isNull();
        assertThat(facts.files().get(19L).adviceLine()).isNull();
    }
}
