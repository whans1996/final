package com.vibenote.analysis.practice;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.practice.PracticeRules.Finding;
import com.vibenote.analysis.practice.PracticeRules.Rule;
import com.vibenote.analysis.practice.PracticeRules.Source;
import java.util.List;
import org.junit.jupiter.api.Test;

/** UX-7 AC89 실무 과제 규칙 (순수 함수). */
class PracticeRulesTest {

    private static List<Finding> scan(String path, String content) {
        return PracticeRules.scan(new Source(1, path, content));
    }

    private static List<Rule> rules(List<Finding> findings) {
        return findings.stream().map(Finding::rule).toList();
    }

    @Test
    void AC89_필드에_붙은_Autowired는_어노테이션부터_필드_줄까지_잡고_생성자_주입은_건너뛴다() {
        String java =
                """
                @Service
                public class TodoService {
                    @Autowired
                    private TodoMapper todoMapper;

                    @Autowired(required = false) private Clock clock;

                    private final UserMapper userMapper;

                    @Autowired
                    public TodoService(UserMapper userMapper) {
                        this.userMapper = userMapper;
                    }
                }
                """;

        List<Finding> found = scan("src/main/java/TodoService.java", java);

        assertThat(found)
                .filteredOn(f -> f.rule() == Rule.FIELD_INJECTION)
                .extracting(Finding::startLine, Finding::endLine)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(3, 4),
                        org.assertj.core.groups.Tuple.tuple(6, 6));
    }

    @Test
    void AC89_System_out과_printStackTrace를_잡고_주석_속은_건너뛴다() {
        String java =
                """
                class A {
                    void run() {
                        // System.out.println("주석");
                        System.out.println("debug");
                        try { go(); } catch (Exception e) { e.printStackTrace(); }
                        System.err.print("x");
                    }
                }
                """;

        assertThat(scan("A.java", java))
                .filteredOn(f -> f.rule() == Rule.SYSTEM_OUT)
                .extracting(Finding::startLine)
                .containsExactly(4, 5, 6);
    }

    @Test
    void AC89_빈_catch는_한_줄과_여러_줄_모두_잡고_무언가_하는_catch는_건너뛴다() {
        String java =
                """
                class A {
                    void run() {
                        try { a(); } catch (IOException e) {}
                        try {
                            b();
                        } catch (IllegalStateException | IllegalArgumentException e) {

                        }
                        try { c(); } catch (Exception e) {
                            log.warn("c 실패", e);
                        }
                    }
                }
                """;
        String js =
                """
                async function load() {
                  try {
                    await fetchTodos()
                  } catch {
                  }
                }
                """;

        assertThat(scan("A.java", java))
                .filteredOn(f -> f.rule() == Rule.EMPTY_CATCH)
                .extracting(Finding::startLine, Finding::endLine)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(3, 3),
                        org.assertj.core.groups.Tuple.tuple(6, 8));
        assertThat(scan("src/api/todo.js", js))
                .filteredOn(f -> f.rule() == Rule.EMPTY_CATCH)
                .extracting(Finding::startLine, Finding::endLine)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(4, 5));
    }

    @Test
    void AC89_비밀값_대입과_설정_파일_비밀_항목을_잡고_환경변수_참조와_키_이름_상수는_건너뛴다() {
        String java =
                """
                class Keys {
                    private static final String JWT_SECRET = "my-secret-value-123";
                    private static final String PASSWORD_PARAM = "password";
                    private String apiKey = System.getenv("API_KEY");
                    String dbPassword = "[REDACTED]";
                }
                """;
        String yml =
                """
                spring:
                  datasource:
                    password: 1234
                    username: root
                jwt:
                  secret: ${JWT_SECRET}
                  # secret: old
                openai:
                  api-key: ${OPENAI_KEY:[REDACTED]}
                """;
        String vue =
                """
                <template>
                  <input v-model="form.password" type="password" />
                </template>
                <script setup>
                const form = { password: 'hunter2' }
                </script>
                """;

        assertThat(scan("Keys.java", java))
                .filteredOn(f -> f.rule() == Rule.HARDCODED_SECRET)
                .extracting(Finding::startLine)
                .containsExactly(2, 5);
        assertThat(scan("src/main/resources/application.yml", yml))
                .extracting(Finding::rule, Finding::startLine)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(Rule.HARDCODED_SECRET, 3),
                        org.assertj.core.groups.Tuple.tuple(Rule.HARDCODED_SECRET, 9));
        assertThat(scan("src/views/Login.vue", vue))
                .filteredOn(f -> f.rule() == Rule.HARDCODED_SECRET)
                .extracting(Finding::startLine)
                .containsExactly(5);
    }

    @Test
    void AC89_console_log는_스크립트에서만_SELECT_별표는_매퍼_XML에서_잡는다() {
        String vue =
                """
                <script setup>
                // console.log('주석')
                console.log('todos', todos)
                console.error('실패')
                </script>
                """;
        String xml =
                """
                <mapper>
                  <select id="findAll">SELECT * FROM todos</select>
                  <select id="count">SELECT COUNT(*) FROM todos</select>
                  <select id="findOne">
                    select *
                    from todos where id = #{id}
                  </select>
                </mapper>
                """;

        assertThat(rules(scan("src/App.vue", vue))).containsExactly(Rule.CONSOLE_LOG);
        assertThat(scan("src/App.vue", vue).get(0).startLine()).isEqualTo(3);
        assertThat(scan("TodoMapper.xml", xml))
                .extracting(Finding::rule, Finding::startLine)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(Rule.SELECT_STAR, 2),
                        org.assertj.core.groups.Tuple.tuple(Rule.SELECT_STAR, 5));
        assertThat(scan("README.md", "console.log('x')\nSystem.out.println(1);")).isEmpty();
    }

    @Test
    void AC89_규칙마다_하나씩_중요한_규칙_순으로_최대_3개를_경로순으로_고른다() {
        List<Source> sources =
                List.of(
                        new Source(
                                20,
                                "b/B.java",
                                "class B {\n  void x() { System.out.println(1); }\n"
                                        + "  @Autowired\n  private A a;\n}\n"),
                        new Source(
                                10,
                                "a/A.java",
                                "class A {\n"
                                        + "  void y() { System.out.println(2); }\n"
                                        + "  void z() { try { q(); } catch (Exception e) {} }\n"
                                        + "}\n"),
                        new Source(30, "c/app.js", "console.log(1)\n"),
                        new Source(40, "src/test/java/TTest.java", "String password = \"x1\";\n"));

        List<Finding> picked = PracticeRules.select(sources, PracticeRules.MAX_TASKS);

        assertThat(picked)
                .extracting(Finding::rule, Finding::fileId, Finding::startLine)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(Rule.EMPTY_CATCH, 10L, 3),
                        org.assertj.core.groups.Tuple.tuple(Rule.FIELD_INJECTION, 20L, 3),
                        org.assertj.core.groups.Tuple.tuple(Rule.SYSTEM_OUT, 10L, 2));
        // 같은 입력이면 같은 결과 (결정적)
        assertThat(PracticeRules.select(sources.reversed(), PracticeRules.MAX_TASKS))
                .isEqualTo(picked);
    }

    @Test
    void AC89_걸린_규칙이_하나뿐이면_같은_규칙의_다른_곳으로_2개까지_채운다() {
        List<Source> sources =
                List.of(
                        new Source(
                                1,
                                "A.java",
                                "class A {\n  void a() { System.out.println(1); }\n"
                                        + "  void b() { System.out.println(2); }\n"
                                        + "  void c() { System.out.println(3); }\n}\n"));

        assertThat(PracticeRules.select(sources, PracticeRules.MAX_TASKS))
                .extracting(Finding::rule, Finding::startLine)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(Rule.SYSTEM_OUT, 2),
                        org.assertj.core.groups.Tuple.tuple(Rule.SYSTEM_OUT, 3));
        assertThat(PracticeRules.select(List.of(new Source(1, "A.java", "class A {}")), 3))
                .isEmpty();
    }

    @Test
    void AC89_테스트_경로는_건너뛴다() {
        assertThat(PracticeRules.isTestPath("src/test/java/a/ATest.java")).isTrue();
        assertThat(PracticeRules.isTestPath("frontend/src/__tests__/a.spec.js")).isTrue();
        assertThat(PracticeRules.isTestPath("src/utils/date.test.ts")).isTrue();
        assertThat(PracticeRules.isTestPath("src/main/java/a/Testimonial.java")).isFalse();
    }
}
