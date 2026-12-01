package com.vibenote.analysis.structure.js;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.structure.WorkBudget;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * F-26b AC1·AC2·AC4 TS·TSX·JSX 토크나이저 (docs/specs/F-26b-ts-react-structure.md 5.1절). 합성 코드만 쓴다.
 *
 * <p>JSX 요소는 {@code ( 0 , ( 식 ) , … )} 모양으로 바뀐다: 태그·속성 이름·속성 문자열·텍스트는 토큰이 아니고, {@code {}} 식만 괄호로 감싸
 * 쉼표로 잇는다 (식끼리 붙어 가짜 호출이 되지 않게).
 */
class JsTokenizerTsTest {

    private static List<String> texts(List<JsToken> tokens) {
        return tokens.stream().map(JsToken::text).toList();
    }

    private static List<JsToken> file(String path, String content) {
        return JsTokenizer.tokenizeFile(path, content, WorkBudget.unlimited(), Integer.MAX_VALUE);
    }

    // ---- AC1 TS 문법 ----

    @Test
    void AC1_인터페이스_제네릭_단언_데코레이터가_있는_ts도_토큰으로_나눈다() {
        List<JsToken> tokens =
                file(
                        "src/api/todo.ts",
                        """
                        import type { Todo } from './types'
                        import { http } from '@/lib/http'
                        export interface Page<T> { items: T[]; total?: number }
                        type Id = string | number
                        enum Status { Open = 'open', Done = 'done' }
                        declare const VERSION: string
                        @Injectable()
                        export abstract class TodoApi {
                          private readonly cache = new Map<string, Todo[]>()
                          constructor(protected base: string) {}
                          list(page?: number): Promise<Page<Todo>> {
                            const url = `/todos?page=${page ?? 1}` as const
                            return http.get<Page<Todo>>(url)!.then(r => r.data satisfies Page<Todo>)
                          }
                        }
                        const ratio = total! / 2
                        const re = /a\\/b/g
                        """);

        assertThat(texts(tokens))
                .startsWith("import", "type", "{", "Todo", "}", "from", "'./types'")
                .contains("satisfies", "abstract", "readonly", "@", "Injectable")
                .containsSubsequence("total", "!", "/", "2")
                .containsSubsequence("re", "=", "/a\\/b/g");
        assertThat(tokens.getLast().line()).isEqualTo(17);
    }

    @Test
    void AC1_ts의_꺾쇠_단언은_JSX가_아니다() {
        assertThat(texts(file("src/a.ts", "const t = <Todo>raw\nconst u = a < b && c > d")))
                .containsExactly(
                        "const", "t", "=", "<", "Todo", ">", "raw", "const", "u", "=", "a", "<",
                        "b", "&&", "c", ">", "d");
    }

    // ---- AC2 JSX ----

    @Test
    void AC2_tsx의_JSX는_식만_괄호로_감싸_남기고_태그와_텍스트는_버린다() {
        List<JsToken> tokens =
                file(
                        "src/components/TodoList.tsx",
                        """
                        import { Item } from './Item'
                        export function TodoList({ todos }: Props) {
                          return (
                            <>
                              <h1 className="title" data-x='it"s'>Don't / 50% done</h1>
                              {todos.length === 0 && <Empty />}
                              <ul>
                                {todos.map(t => <Item key={t.id} todo={t} />)}
                              </ul>
                              <button onClick={() => api.post('/api/todos')} {...rest}>추가</button>
                            </>
                          )
                        }
                        """);

        assertThat(texts(tokens))
                .containsExactly(
                        "import",
                        "{",
                        "Item",
                        "}",
                        "from",
                        "'./Item'",
                        "export",
                        "function",
                        "TodoList",
                        "(",
                        "{",
                        "todos",
                        "}",
                        ":",
                        "Props",
                        ")",
                        "{",
                        "return",
                        "(",
                        // <> 조각
                        "(",
                        "0",
                        // <h1>: 식 없음
                        ",",
                        "(",
                        "0",
                        ")",
                        // {todos.length === 0 && <Empty />}
                        ",",
                        "(",
                        "todos",
                        ".",
                        "length",
                        "===",
                        "0",
                        "&&",
                        "(",
                        "0",
                        ")",
                        ")",
                        // <ul>{todos.map(t => <Item key={t.id} todo={t} />)}</ul>
                        ",",
                        "(",
                        "0",
                        ",",
                        "(",
                        "todos",
                        ".",
                        "map",
                        "(",
                        "t",
                        "=>",
                        "(",
                        "0",
                        ",",
                        "(",
                        "t",
                        ".",
                        "id",
                        ")",
                        ",",
                        "(",
                        "t",
                        ")",
                        ")",
                        ")",
                        ")",
                        ")",
                        // <button onClick={…} {...rest}>
                        ",",
                        "(",
                        "0",
                        ",",
                        "(",
                        "(",
                        ")",
                        "=>",
                        "api",
                        ".",
                        "post",
                        "(",
                        "'/api/todos'",
                        ")",
                        ")",
                        ",",
                        "(",
                        "...",
                        "rest",
                        ")",
                        ")",
                        ")",
                        ")",
                        "}");
        JsToken post =
                tokens.stream().filter(t -> t.text().equals("'/api/todos'")).findFirst().get();
        assertThat(post.line()).isEqualTo(10);
        assertThat(tokens.getLast().line()).isEqualTo(13);
    }

    @Test
    void AC2_js_jsx_파일의_JSX도_읽고_비교_연산자는_그대로다() {
        for (String path : List.of("src/App.js", "src/App.jsx")) {
            List<JsToken> tokens =
                    file(
                            path,
                            """
                            const ok = a < b
                            const el = cond ? <A.B x={n < 3} /> : <c-d>it's</c-d>
                            for (let i = 0; i<n; i++) {}
                            """);
            assertThat(texts(tokens))
                    .as(path)
                    .containsExactly(
                            "const", "ok", "=", "a", "<", "b", "const", "el", "=", "cond", "?", "(",
                            "0", ",", "(", "n", "<", "3", ")", ")", ":", "(", "0", ")", "for", "(",
                            "let", "i", "=", "0", ";", "i", "<", "n", ";", "i", "++", ")", "{",
                            "}");
        }
    }

    @Test
    void AC2_tsx의_제네릭_화살표와_JSX_주석_속성_값_요소를_읽는다() {
        List<JsToken> tokens =
                file(
                        "src/util.tsx",
                        """
                        const id = <T,>(x: T) => x
                        const keep = <K extends string>(k: K) => k
                        const el = <Card icon=<Icon /> title={/* 제목 */ name}>{/* 비움 */}</Card>
                        """);

        assertThat(texts(tokens))
                .containsExactly(
                        "const", "id", "=", "<", "T", ",", ">", "(", "x", ":", "T", ")", "=>", "x",
                        "const", "keep", "=", "<", "K", "extends", "string", ">", "(", "k", ":",
                        "K", ")", "=>", "k", "const", "el", "=", "(", "0", ",", "(", "0", ")", ",",
                        "(", "name", ")", ")");
    }

    @Test
    void AC2_닫는_태그가_맞지_않거나_끝나지_않은_JSX는_PARSE_ERROR다() {
        assertThatThrownBy(() -> file("src/A.tsx", "const a = (\n  <div><span></div>\n)"))
                .isInstanceOf(JsSyntaxException.class)
                .extracting("line")
                .isEqualTo(2);
        assertThatThrownBy(() -> file("src/B.jsx", "const b = <div>\n{x}\n"))
                .isInstanceOf(JsSyntaxException.class);
    }

    // ---- AC4 Vue lang="ts" ----

    @Test
    void AC4_vue의_TS_script_블록을_읽는다() {
        for (String lang : List.of("lang=\"ts\"", "lang='tsx'", "LANG=TS", "lang = \"ts\"")) {
            List<JsToken> tokens =
                    file(
                            "src/App.vue",
                            "<template><div/></template>\n"
                                    + "<script>\n"
                                    + "export default {}\n"
                                    + "</script>\n"
                                    + "<script setup "
                                    + lang
                                    + ">\n"
                                    + "import type { A } from './a'\n"
                                    + "const n = ref<number>(0)!\n"
                                    + "</script>\n");
            assertThat(texts(tokens))
                    .as(lang)
                    .containsExactly(
                            "export", "default", "{", "}", "import", "type", "{", "A", "}", "from",
                            "'./a'", "const", "n", "=", "ref", "<", "number", ">", "(", "0", ")",
                            "!");
            assertThat(tokens.getLast().line()).as(lang).isEqualTo(7);
        }
    }

    /** 리뷰 지적: 타입 자리의 제네릭 함수 타입 {@code <T>(x: T) => T}는 JSX가 아니다. */
    @Test
    void AC2_TSX의_제네릭_함수_타입은_JSX로_읽지_않는다() {
        List<JsToken> tokens =
                file(
                        "src/List.tsx",
                        "type Fn = <T>(x: T) => T\n"
                                + "type P = { render: <T>(item: T) => JSX.Element }\n"
                                + "import { A } from './A'\n"
                                + "export const L = () => <div>(text)</div>\n");

        assertThat(texts(tokens)).containsSubsequence("import", "{", "A", "}", "from");
        assertThat(texts(tokens)).containsSubsequence("type", "Fn", "=", "<", "T", ">", "(");
        assertThat(tokens.getLast().line()).isEqualTo(4);
    }

    /** Codex P2 (PR #301 재리뷰): 기본 타입 인자가 있는 제네릭({@code <T = unknown>})은 JSX가 아니다. */
    @Test
    void AC2_기본_타입_인자가_있는_제네릭은_JSX로_읽지_않는다() {
        List<JsToken> tokens =
                file(
                        "src/Gen.tsx",
                        "type F = <T = unknown>(x: T) => T\n"
                                + "import { A } from './A'\n"
                                + "export const g = <T = string,>(x: T) => api.get('/x')\n");

        assertThat(texts(tokens))
                .containsSubsequence("import", "{", "A", "}", "from")
                .containsSubsequence("api", ".", "get", "(", "'/x'", ")");
        assertThat(tokens.getLast().line()).isEqualTo(3);
    }

    /** Codex P2 (PR #301): TSX 요소 이름 뒤의 제네릭 타입 인자는 건너뛴다. */
    @Test
    void AC2_TSX_태그의_제네릭_타입_인자를_건너뛴다() {
        List<JsToken> tokens =
                file(
                        "src/Pick.tsx",
                        "export const P = () => <Select<Option> value={v} onChange={(o) =>"
                            + " api.post('/x')} />\n"
                            + "export const L = () => <List<Map<string, Item>>>{items}</List>\n");

        assertThat(texts(tokens))
                .containsSubsequence("api", ".", "post", "(", "'/x'", ")")
                .containsSubsequence("items")
                .doesNotContain("Option", "Item");
        assertThat(tokens.getLast().line()).isEqualTo(2);
    }

    /** 되돌리기는 파일 끝까지 훑을 수 있으므로 {@code <T>(} 모양이 아주 많아도 계산량이 제곱으로 늘지 않는다 (AC14). */
    @Test
    void AC14_제네릭_함수_타입이_아주_많은_TSX도_곧_끝난다() {
        String many = "type F = <T>(x: T) => T\n".repeat(40_000);

        List<JsToken> tokens =
                org.junit.jupiter.api.Assertions.assertTimeoutPreemptively(
                        java.time.Duration.ofSeconds(3), () -> file("src/Many.tsx", many));

        assertThat(tokens.getLast().line()).isEqualTo(40_000);
    }

    /** Codex P2 (PR #301 4차): 변수 이름 of 뒤의 {@code <}는 비교다. of·in 뒤에 JSX 요소가 오는 코드는 없다. */
    @Test
    void AC2_변수_이름_of_뒤의_꺾쇠는_비교_연산자다() {
        for (String path : List.of("src/a.js", "src/a.tsx")) {
            List<JsToken> tokens =
                    file(path, "const of = 1\nif(of<limit) fetch('/api/a')\nfor (x of<A/>) {}\n");

            assertThat(texts(tokens)).as(path).containsSubsequence("of", "<", "limit", ")");
        }
    }

    /** 리뷰 지적: 키워드 이름 멤버({@code stats.in}) 뒤의 {@code <}는 비교 연산자다 (기존 JS 결과 불변, spec 5.1). */
    @Test
    void AC2_키워드_이름_멤버_뒤의_꺾쇠는_비교_연산자다() {
        List<JsToken> tokens =
                file("src/a.js", "if (stats.in <max) { go() }\nconst ok = range.of<limit\n");

        assertThat(texts(tokens))
                .containsSubsequence("stats", ".", "in", "<", "max", ")")
                .containsSubsequence("range", ".", "of", "<", "limit");
    }
}
