package com.vibenote.analysis.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * F-26b AC6·AC7 선별 보강: TS·React 그래프와 요청 경로 Java (docs/specs/F-26b-ts-react-structure.md 5.4절). 입력은
 * 테스트 코드로 만든 합성 파일 목록이다 (eval 데이터 금지).
 */
class ImportanceRankerTsTest {

    private final ImportanceRanker ranker =
            new ImportanceRanker(new SelectionProperties(3, 50_000_000, Duration.ofSeconds(10)));

    private static SourceFile file(String path, String content) {
        return new SourceFile(path, content);
    }

    private static List<String> selectedPaths(List<RankedFile> ranked) {
        return ranked.stream().filter(RankedFile::selected).map(RankedFile::path).toList();
    }

    private static Map<String, Integer> importance(List<RankedFile> ranked) {
        return ranked.stream()
                .filter(r -> r.importance() != null)
                .collect(Collectors.toMap(RankedFile::path, RankedFile::importance));
    }

    /** main.tsx → App.tsx → TodoList.tsx, C1~C5가 TodoList를 import, C6~C40·Legacy는 아무도 쓰지 않는다. */
    private static List<SourceFile> reactApp() {
        List<SourceFile> files = new ArrayList<>();
        files.add(
                file(
                        "web/src/main.tsx",
                        "import App from './App'\ncreateRoot(el!).render(<App />)\n"));
        files.add(
                file(
                        "web/src/App.tsx",
                        "import { TodoList } from './components/TodoList'\n"
                                + "export default function App(): JSX.Element { return <TodoList />"
                                + " }\n"));
        files.add(
                file(
                        "web/src/components/TodoList.tsx",
                        "export function TodoList({ items }: { items: string[] }) {\n"
                                + "  return <ul>{items.map(i => <li key={i}>{i}</li>)}</ul>\n}\n"));
        for (int i = 1; i <= 40; i++) {
            String imports =
                    i <= 5
                            ? "import { TodoList } from './TodoList'\n"
                                    + "import type { Todo } from '../types'\n"
                            : "";
            files.add(
                    file(
                            "web/src/components/C" + i + ".tsx",
                            imports
                                    + "export const C"
                                    + i
                                    + " = (p: Props) => <div>{p.x}</div>\n"));
        }
        files.add(file("web/src/components/Legacy.tsx", "export const Legacy = () => <p />\n"));
        files.add(file("web/src/types.ts", "export interface Todo { id: number }\n"));
        files.add(file("web/src/util/format.ts", "export const fmt = (s: string): string => s\n"));
        return files;
    }

    @Test
    void AC6_tsx도_연결_수를_세고_가중치_6과_React_진입점_보너스를_받는다() {
        List<RankedFile> ranked = ranker.rank(reactApp(), 10);
        Map<String, Integer> score = importance(ranked);

        // tsx 6 + 들어오는 6곳(App, C1~C5) × 2
        assertThat(score.get("web/src/components/TodoList.tsx")).isEqualTo(18);
        // tsx 6 + 들어오는 1 × 2 + 나가는 1 + 진입점 5
        assertThat(score.get("web/src/App.tsx")).isEqualTo(14);
        // tsx 6 + 나가는 1 + 진입점 5
        assertThat(score.get("web/src/main.tsx")).isEqualTo(12);
        // 타입만 import(../types)는 간선이 아니다
        assertThat(score.get("web/src/components/C1.tsx")).isEqualTo(7);
        assertThat(score.get("web/src/types.ts")).isEqualTo(4);
        assertThat(score.get("web/src/components/Legacy.tsx")).isEqualTo(6);
        assertThat(score.get("web/src/util/format.ts")).isEqualTo(4);

        assertThat(selectedPaths(ranked))
                .contains(
                        "web/src/components/TodoList.tsx",
                        "web/src/App.tsx",
                        "web/src/main.tsx",
                        "web/src/components/C1.tsx")
                .doesNotContain("web/src/components/Legacy.tsx", "web/src/types.ts");
        assertThat(ranked)
                .filteredOn(r -> r.path().endsWith(".tsx") || r.path().endsWith(".ts"))
                .extracting(RankedFile::layer)
                .containsOnly(Layer.JS);
    }

    /** 리뷰 지적: CRA처럼 JSX를 .js에 쓰는 프로젝트의 src/App.js도 진입점이다. */
    @Test
    void AC6_CRA의_App_js도_진입점_보너스를_받는다() {
        List<SourceFile> files =
                List.of(
                        file("web/src/index.js", "import App from './App'\nrender(<App />)\n"),
                        file(
                                "web/src/App.js",
                                "export default function App() { return <div /> }\n"),
                        file("web/src/other.js", "export const o = 1\n"));

        Map<String, Integer> score = importance(ranker.rank(files, 10));

        // js 4 + 들어오는 1 × 2 + 진입점 5
        assertThat(score.get("web/src/App.js")).isEqualTo(11);
        assertThat(score.get("web/src/other.js")).isEqualTo(4);
    }

    @Test
    void AC6_같은_입력이면_결과가_같다() {
        assertThat(ranker.rank(reactApp(), 10)).isEqualTo(ranker.rank(reactApp(), 10));
    }

    private static String dto(int n) {
        return "package a.dto;\n\npublic record D%d(String v) {}\n".formatted(n);
    }

    private static String usingAllDtos(String pkg, String name, String annotation) {
        StringBuilder code = new StringBuilder("package a." + pkg + ";\n\n");
        for (int i = 1; i <= 25; i++) {
            code.append("import a.dto.D").append(i).append(";\n");
        }
        code.append("\n").append(annotation).append("\npublic class ").append(name).append(" {\n");
        for (int i = 1; i <= 25; i++) {
            code.append("    D").append(i).append(" m").append(i).append("() { return null; }\n");
        }
        return code.append("}\n").toString();
    }

    /** DTO 25개를 controller·service가 모두 쓰고, 요청 경로 파일 셋은 SecurityConfig만(또는 아무도) 쓰지 않는다. */
    private static List<SourceFile> springWithFilters() {
        List<SourceFile> files = new ArrayList<>();
        files.add(
                file(
                        "src/main/java/a/web/TodoController.java",
                        usingAllDtos("web", "TodoController", "@RestController")));
        files.add(
                file(
                        "src/main/java/a/service/TodoService.java",
                        usingAllDtos("service", "TodoService", "@Service")));
        for (int i = 1; i <= 25; i++) {
            files.add(file("src/main/java/a/dto/D" + i + ".java", dto(i)));
        }
        files.add(
                file(
                        "src/main/java/a/config/SecurityConfig.java",
                        """
                        package a.config;

                        import a.auth.JwtAuthenticationFilter;

                        @Configuration
                        public class SecurityConfig {
                            JwtAuthenticationFilter filter;
                        }
                        """));
        files.add(
                file(
                        "src/main/java/a/auth/JwtAuthenticationFilter.java",
                        """
                        package a.auth;

                        import org.springframework.web.filter.OncePerRequestFilter;

                        public class JwtAuthenticationFilter extends OncePerRequestFilter {}
                        """));
        files.add(
                file(
                        "src/main/java/a/web/AuthCheck.java",
                        """
                        package a.web;

                        public class AuthCheck implements HandlerInterceptor {}
                        """));
        files.add(
                file(
                        "src/main/java/a/web/RateLimitFilter.java",
                        "package a.web;\n\npublic class RateLimitFilter {}\n"));
        files.add(
                file(
                        "src/main/java/a/util/Helper.java",
                        """
                        package a.util;

                        // 예전에는 extends OncePerRequestFilter 였다
                        /* implements HandlerInterceptor */
                        public class Helper {}
                        """));
        return files;
    }

    @Test
    void AC7_필터와_인터셉터는_요청_경로_가중치_8을_받아_DTO보다_먼저_선별된다() {
        List<RankedFile> ranked = ranker.rank(springWithFilters(), 5);
        Map<String, Integer> score = importance(ranked);

        // 요청 경로 8 + 들어오는 1(SecurityConfig) × 2
        assertThat(score.get("src/main/java/a/auth/JwtAuthenticationFilter.java")).isEqualTo(10);
        assertThat(score.get("src/main/java/a/web/AuthCheck.java")).isEqualTo(8);
        assertThat(score.get("src/main/java/a/web/RateLimitFilter.java")).isEqualTo(8);
        // DTO는 domain 3 + 들어오는 2 × 2
        assertThat(score.get("src/main/java/a/dto/D1.java")).isEqualTo(7);
        // 주석 속 extends·implements는 보지 않는다 (other 1)
        assertThat(score.get("src/main/java/a/util/Helper.java")).isEqualTo(1);

        assertThat(selectedPaths(ranked))
                .contains(
                        "src/main/java/a/auth/JwtAuthenticationFilter.java",
                        "src/main/java/a/web/AuthCheck.java",
                        "src/main/java/a/web/RateLimitFilter.java")
                .noneMatch(p -> p.contains("/dto/"));
    }

    @Test
    void AC7_요청_경로_판정은_layer를_바꾸지_않고_config_상한에_세지_않는다() {
        List<SourceFile> files = new ArrayList<>(springWithFilters());
        for (int i = 1; i <= 4; i++) {
            files.add(
                    file(
                            "src/main/java/a/config/C" + i + "Config.java",
                            "package a.config;\n\n@Configuration\npublic class C"
                                    + i
                                    + "Config {}\n"));
        }
        List<RankedFile> ranked = ranker.rank(files, 40);
        Map<String, RankedFile> byPath =
                ranked.stream().collect(Collectors.toMap(RankedFile::path, Function.identity()));

        assertThat(byPath.get("src/main/java/a/auth/JwtAuthenticationFilter.java").layer())
                .isEqualTo(Layer.OTHER);
        assertThat(ranked).filteredOn(r -> r.selected() && r.layer() == Layer.CONFIG).hasSize(3);
        assertThat(selectedPaths(ranked))
                .contains(
                        "src/main/java/a/auth/JwtAuthenticationFilter.java",
                        "src/main/java/a/web/AuthCheck.java",
                        "src/main/java/a/web/RateLimitFilter.java");
    }

    @Test
    void AC7_요청_경로_판정() {
        assertThat(
                        FileSelector.isRequestPath(
                                "a/X.java", "class X extends OncePerRequestFilter {}"))
                .isTrue();
        assertThat(FileSelector.isRequestPath("a/X.java", "class X extends GenericFilterBean {}"))
                .isTrue();
        assertThat(
                        FileSelector.isRequestPath(
                                "a/X.java", "class X implements Serializable, Filter {}"))
                .isTrue();
        assertThat(
                        FileSelector.isRequestPath(
                                "a/X.java", "class X implements jakarta.servlet.Filter {}"))
                .isTrue();
        assertThat(FileSelector.isRequestPath("a/XInterceptor.java", "class XInterceptor {}"))
                .isTrue();
        assertThat(FileSelector.isRequestPath("a/XFilter.java", "class XFilter {}")).isTrue();
        assertThat(FileSelector.isRequestPath("a/X.java", "// extends OncePerRequestFilter"))
                .isFalse();
        assertThat(FileSelector.isRequestPath("a/X.java", "class X implements FilterChainProxy {}"))
                .isFalse();
        assertThat(FileSelector.isRequestPath("web/src/authFilter.ts", "export const f = 1"))
                .isFalse();
        assertThat(FileSelector.isRequestPath("a/FilterTest.java", "class FilterTest {}"))
                .isFalse();
    }

    /** 리뷰 지적: 검색 조건 DTO({@code ProductSearchFilter})는 이름이 Filter로 끝나도 요청 경로가 아니다. */
    @Test
    void AC7_파일명_규칙은_도메인_DTO에는_적용하지_않는다() {
        assertThat(
                        FileSelector.isRequestPath(
                                "src/main/java/shop/dto/ProductSearchFilter.java",
                                "public record ProductSearchFilter(String q) {}"))
                .isFalse();
        assertThat(
                        FileSelector.isRequestPath(
                                "src/main/java/shop/PriceFilter.java",
                                "@Entity public class PriceFilter { Long id; }"))
                .isFalse();
        // 도메인 폴더에 있어도 실제 필터를 상속·구현하면 요청 경로다
        assertThat(
                        FileSelector.isRequestPath(
                                "src/main/java/shop/domain/AuthFilter.java",
                                "class AuthFilter extends OncePerRequestFilter {}"))
                .isTrue();
        assertThat(
                        FileSelector.isRequestPath(
                                "src/main/java/shop/auth/JwtFilter.java", "class JwtFilter {}"))
                .isTrue();
    }

    /** 리뷰 지적: implements 뒤를 길이 제한 없이 훑으면 {가 없는 입력에서 계산량이 제곱으로 는다 (WorkBudget 밖). */
    @Test
    void AC7_요청_경로_판정은_implements가_반복된_큰_파일에서도_곧_끝난다() {
        String repeated = "class X " + "implements a ".repeat(70_000);
        String chain = "class Y implements " + "a.".repeat(20_000) + "b {}";

        assertTimeoutPreemptively(
                Duration.ofSeconds(2),
                () -> {
                    assertThat(FileSelector.isRequestPath("a/X.java", repeated)).isFalse();
                    assertThat(FileSelector.isRequestPath("a/Y.java", chain)).isFalse();
                });
        assertThat(
                        FileSelector.isRequestPath(
                                "a/Z.java",
                                "class Z implements Serializable,\n  jakarta.servlet.Filter {}"))
                .isTrue();
    }
}
