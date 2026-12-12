package com.vibenote.analysis.flow;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * WP-5 AC1 흐름 단계 symbol → 줄 범위 (docs/specs/WP-5-code-map.md). 공용 fixture({@code
 * symbols/cases.json})는 FE {@code symbolRange.spec.js}도 읽어 FE·BE가 같은 범위를 내는지 본다. 코드는 직접 쓴 것이다 (eval
 * 데이터 금지).
 */
class SymbolLocatorTest {

    private static String resource(String name) {
        try (InputStream in = SymbolLocatorTest.class.getResourceAsStream("/symbols/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Stream<Arguments> sharedCases() {
        JsonNode root = JsonMapper.builder().build().readTree(resource("cases.json"));
        List<Arguments> out = new ArrayList<>();
        for (JsonNode c : root.get("cases")) {
            JsonNode expected = c.get("expected");
            out.add(
                    Arguments.of(
                            c.get("file").asString(),
                            c.get("symbol").asString(),
                            expected.isNull()
                                    ? null
                                    : new SymbolRange(
                                            expected.get("start").asInt(),
                                            expected.get("end").asInt())));
        }
        return out.stream();
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("sharedCases")
    void WP5_AC1_공용_fixture에서_FE와_같은_범위를_낸다(String file, String symbol, SymbolRange expected) {
        assertThat(SymbolLocator.locate(resource(file), symbol, "src/" + file)).isEqualTo(expected);
    }

    @Test
    void WP5_AC1_Java_인터페이스_메서드는_본문이_없어도_선언_줄을_준다() {
        String code =
                """
                package demo;

                public interface TodoMapper {
                    List<Todo> findAll();

                    int insert(Todo todo);
                }
                """;

        assertThat(SymbolLocator.locate(code, "TodoMapper.insert", "TodoMapper.java"))
                .isEqualTo(new SymbolRange(6, 6));
    }

    @Test
    void WP5_AC1_Java_생성자와_어노테이션이_있는_메서드는_이름_줄부터_본문_끝까지() {
        String code =
                """
                package demo;

                public class TodoService {
                    private final TodoMapper mapper;

                    public TodoService(TodoMapper mapper) {
                        this.mapper = mapper;
                    }

                    @Transactional
                    public Todo
                            create(TodoRequest req) {
                        return mapper.insert(req);
                    }
                }
                """;

        assertThat(SymbolLocator.locate(code, "TodoService.TodoService", "TodoService.java"))
                .isEqualTo(new SymbolRange(6, 8));
        assertThat(SymbolLocator.locate(code, "TodoService.create", "TodoService.java"))
                .isEqualTo(new SymbolRange(12, 14));
    }

    @Test
    void WP5_AC1_Java_클래스_부분이_있으면_그_타입_안에서만_찾는다() {
        String code =
                """
                class A {
                    void run() {
                    }
                }
                class B {
                    void run() {
                        go();
                    }
                }
                """;

        assertThat(SymbolLocator.locate(code, "B.run", "AB.java")).isEqualTo(new SymbolRange(6, 8));
        assertThat(SymbolLocator.locate(code, "A.missing", "AB.java")).isNull();
    }

    @Test
    void WP5_AC1_Java_클래스_부분이_있으면_그_타입이_직접_선언한_메서드만_본다() {
        // Codex #434: 중첩·익명 클래스의 같은 이름 메서드를 잡으면 다른 줄을 "■ 코드로 확인"으로 보인다
        String code =
                """
                class Outer {
                    static class Helper {
                        void run() {
                        }
                    }
                    Runnable r = new Runnable() {
                        public void run() {
                        }
                    };
                    void run() {
                        work();
                    }
                }
                """;

        assertThat(SymbolLocator.locate(code, "Outer.run", "Outer.java"))
                .isEqualTo(new SymbolRange(10, 12));
        assertThat(SymbolLocator.locate(code, "Helper.run", "Outer.java"))
                .isEqualTo(new SymbolRange(3, 4));
    }

    @Test
    void WP5_AC1_Java_파싱에_실패해도_규칙으로_찾는다() {
        String code =
                """
                public class Broken {
                    public void create(String name) {
                        run(
                    }
                """;

        // 파싱 실패 → FE 규칙: 짝이 맞는 첫 `}`(4줄)까지
        assertThat(SymbolLocator.locate(code, "Broken.create", "Broken.java"))
                .isEqualTo(new SymbolRange(2, 4));
    }

    @Test
    void WP5_AC1_범위는_80줄까지만() {
        StringBuilder code = new StringBuilder("class Big {\n  void run() {\n");
        for (int i = 0; i < 100; i++) {
            code.append("    step").append(i).append("();\n");
        }
        code.append("  }\n}\n");

        assertThat(SymbolLocator.locate(code.toString(), "Big.run", "Big.java"))
                .isEqualTo(new SymbolRange(2, 81));
        String js = code.toString().replace("void run()", "function run()");
        assertThat(SymbolLocator.locate(js, "Big.run", "big.js")).isEqualTo(new SymbolRange(2, 81));
    }

    @Test
    void WP5_AC1_symbol이나_내용이_없거나_모르는_확장자면_null() {
        assertThat(SymbolLocator.locate("class A { void a() {} }", null, "A.java")).isNull();
        assertThat(SymbolLocator.locate(null, "A.a", "A.java")).isNull();
        assertThat(SymbolLocator.locate("def a():\n  pass\n", "a", "a.py")).isNull();
        assertThat(SymbolLocator.locate("class A {}", "A.a b", "A.java")).isNull();
    }

    @Test
    void 이슈432_리뷰_JSX가_아주_깊게_중첩돼도_스택이_넘치지_않고_뒤_선언을_찾는다() {
        String deep =
                "const x = "
                        + "<a>".repeat(5000)
                        + "</a>".repeat(5000)
                        + "\n"
                        + "export function after() {\n  return 1\n}\n";

        assertThat(SymbolLocator.locate(deep, "after", "src/Deep.tsx"))
                .isEqualTo(new SymbolRange(2, 4));
    }
}
