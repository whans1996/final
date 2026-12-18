package com.vibenote.analysis.structure.java;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** AU-1 AC7: 1차 타입 색인을 JavaParser 없이 읽는 스캐너. */
class JavaDeclarationScannerTest {

    @Test
    void AC7_패키지와_중첩_타입의_FQN을_읽고_지역_익명_클래스는_빼다() {
        String code =
                """
                package com.example.todo;

                import java.util.List;

                /** class Fake {} 주석 */
                @Service
                public class TodoService {
                    private static final String S = "class InString {";
                    private final Class<?> type = String.class;

                    record Item(long id) {}

                    enum Status { OPEN, DONE; class InEnum {} }

                    public void run() {
                        class Local {}
                        Runnable r = new Runnable() { public void run() {} };
                        var record = 1;
                    }

                    interface Port<T extends Comparable<T>> {}

                    @interface Marker {}
                }

                final class Helper {}
                """;

        JavaDeclarationScanner.Declarations d = JavaDeclarationScanner.scan(code);

        assertThat(d.pkg()).isEqualTo("com.example.todo");
        assertThat(d.types())
                .containsExactly(
                        "com.example.todo.TodoService",
                        "com.example.todo.TodoService.Item",
                        "com.example.todo.TodoService.Status",
                        "com.example.todo.TodoService.Status.InEnum",
                        "com.example.todo.TodoService.Port",
                        "com.example.todo.TodoService.Marker",
                        "com.example.todo.Helper");
    }

    @Test
    void AC7_패키지가_없거나_텍스트_블록_안의_선언은_무시한다() {
        String code =
                "class A {\n"
                        + "  String t = \"\"\"\n"
                        + "    class NotReal {}\n"
                        + "    \"\"\";\n"
                        + "  char c = '{';\n"
                        + "}\n";

        JavaDeclarationScanner.Declarations d = JavaDeclarationScanner.scan(code);

        assertThat(d.pkg()).isEmpty();
        assertThat(d.types()).containsExactly("A");
    }
}
