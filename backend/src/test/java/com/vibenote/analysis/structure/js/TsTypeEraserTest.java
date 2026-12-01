package com.vibenote.analysis.structure.js;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.structure.WorkBudget;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * F-26b AC5 타입 지우기 (docs/specs/F-26b-ts-react-structure.md 5.2절). TS 변형을 지운 토큰이 타입을 손으로 뺀 JS 원본의
 * 토큰과 같아야 하고, 삼항·객체·case·라벨의 {@code :}처럼 타입이 아닌 것은 그대로다. 합성 코드만 쓴다.
 */
class TsTypeEraserTest {

    /** 토큰 원문. 템플릿은 {@code ${}} 안 토큰까지 펼친다. */
    private static List<String> texts(List<JsToken> tokens) {
        List<String> out = new ArrayList<>();
        for (JsToken token : tokens) {
            out.add(token.text());
            if (token.kind() == JsToken.Kind.TEMPLATE) {
                for (List<JsToken> part : token.parts()) {
                    out.add("${");
                    out.addAll(texts(part));
                    out.add("}");
                }
            }
        }
        return out;
    }

    private static List<String> erased(String ts, JsTokenizer.Mode mode) {
        List<JsToken> tokens =
                JsTokenizer.tokenize(ts, WorkBudget.unlimited(), Integer.MAX_VALUE, mode);
        return texts(TsTypeEraser.erase(tokens, WorkBudget.unlimited()));
    }

    private static List<String> js(String js) {
        return texts(JsTokenizer.tokenize(js));
    }

    private static void same(String ts, String js) {
        assertThat(erased(ts, JsTokenizer.Mode.TS)).as(ts).isEqualTo(js(js));
    }

    @Test
    void AC5_선언_매개변수_반환_타입_표기를_지운다() {
        same(
                "const api: AxiosInstance = axios.create({ baseURL: '/api' })",
                "const api = axios.create({ baseURL: '/api' })");
        same("let y: number\ny = 3", "let y\ny = 3");
        same(
                "const { data }: { data: Todo[] } = await api.get(url)",
                "const { data } = await api.get(url)");
        same(
                "function list(page?: number, size: number = 10): Promise<Page<Todo>> {"
                        + " return http.get(url) }",
                "function list(page, size = 10) { return http.get(url) }");
        same(
                "const load = async (id: number): Promise<void> => { await api.get(id) }",
                "const load = async (id) => { await api.get(id) }");
        same("const pick = ({ todos }: Props) => todos", "const pick = ({ todos }) => todos");
        same(
                "const o = { get(url: string): Promise<R> { return f(url) } }",
                "const o = { get(url) { return f(url) } }");
        same("try { a() } catch (e: unknown) { b() }", "try { a() } catch (e) { b() }");
        same(
                "function isTodo(x: unknown): x is Todo { return !!x }",
                "function isTodo(x) { return !!x }");
    }

    /** Codex P1 (PR #301): 쉼표로 이어진 후속 선언자의 타입도 지운다. */
    @Test
    void AC5_쉼표로_이어진_후속_선언자의_타입도_지운다() {
        same(
                "const a: string = '/api/a', b: string = '/api/b'",
                "const a = '/api/a', b = '/api/b'");
        same("let x: number, { y }: P = p, [z]: Z = q, w!: W", "let x, { y } = p, [z] = q, w");
        same(
                "const f = (a: number, b: T) => g(a, b), h: H = (1, 2)",
                "const f = (a, b) => g(a, b), h = (1, 2)");
        // 다음 줄의 새 문장(쉼표 식)은 선언자가 아니다
        same("const a: A = 1\nfoo(b, c)", "const a = 1\nfoo(b, c)");
    }

    @Test
    void AC5_제네릭_인자와_단언과_non_null을_지운다() {
        same("api.get<Todo[]>('/todos')", "api.get('/todos')");
        same("http.get<Page<Todo>>(url)", "http.get(url)");
        same("const m = new Map<string, Array<Todo>>()", "const m = new Map()");
        same("const id = <T>(x: T): T => x", "const id = (x) => x");
        same("const t = <Todo>raw", "const t = raw");
        same("fetch(url as string)", "fetch(url)");
        same("const BASE = '/api' as const", "const BASE = '/api'");
        same(
                "export const TODOS = `${BASE}/todos` satisfies string",
                "export const TODOS = `${BASE}/todos`");
        same("x = (a as any).b as Foo<Bar>", "x = (a).b");
        same("const n = total!.length\nfn!(a)", "const n = total.length\nfn(a)");
        same("const s = `${(page as number)!}`", "const s = `${(page)}`");
    }

    @Test
    void AC5_타입만_있는_문은_통째로_지운다() {
        same(
                """
                interface Page<T> extends Base { items: T[]; next(): void }
                export interface P { a: string }
                type Id = string | number
                export type Q = {
                  b: number
                }
                type Fn = (x: number) => void
                declare const VERSION: string
                declare function g(x: number): void
                declare module 'x' { const y: number }
                const a = 1
                """,
                "const a = 1");
    }

    /** Codex P1 (PR #301 3차): 제네릭 머리·extends 타입 인자 안의 객체 타입을 interface 본문으로 읽지 않는다. */
    @Test
    void AC5_interface_제네릭_제약의_객체_타입은_본문이_아니다() {
        same(
                "interface P<T extends { id: string }> { client: typeof import('./client') }\n"
                        + "const a = 1",
                "const a = 1");
        same(
                "interface A extends B<{ x: 1 }> { y: typeof import('./y') }\nconst a = 1",
                "const a = 1");
        same(
                "class C implements B<{ x: 1 }> { run() { api.get('/c') } }",
                "class C { run() { api.get('/c') } }");
    }

    /** Codex P1 (PR #301 6차): 세미콜론 없는 declare 변수 선언 뒤의 실행 문장은 남기고, 문자열 이름 메서드도 타입을 지운다. */
    @Test
    void AC5_declare_변수와_문자열_이름_메서드() {
        same("declare const VERSION: string\nfetch('/api/a')", "fetch('/api/a')");
        same("declare let a: Promise<void>, b: number\nfoo()", "foo()");
        same(
                "const o = { 'get'(url: string): Promise<R> { return f(url) } }",
                "const o = { 'get'(url) { return f(url) } }");
        same(
                "const o = { a: 1, \"load\"<T>(id: T) { return f(id) } }",
                "const o = { a: 1, \"load\"(id) { return f(id) } }");
    }

    /** Codex P1 (PR #301 5차): 객체 리터럴 제네릭 메서드도 매개변수·반환 타입을 지운다. */
    @Test
    void AC5_객체_리터럴_제네릭_메서드의_타입을_지운다() {
        same(
                "const client = { get<T>(url: import('./types').Url): Promise<Response> {"
                        + " return fetch(url) } }",
                "const client = { get(url) { return fetch(url) } }");
        same(
                "const o = { async load<T extends { id: string }>(id: T, n?: number) { return f(id)"
                        + " } }",
                "const o = { async load(id, n) { return f(id) } }");
    }

    /** Codex P1 (PR #301 4차): export default interface도 통째로, import 타입은 괄호·한정 이름·타입 인자까지 지운다. */
    @Test
    void AC5_export_default_interface와_import_타입을_지운다() {
        same(
                "export default interface Props { client: typeof import('./client') }\nconst a = 1",
                "const a = 1");
        same(
                "const URL: import('./client').Url = '/api/a'\nfetch(URL)",
                "const URL = '/api/a'\nfetch(URL)");
        same("let c: typeof import('./c').Api<T> = make()\nfetch(c)", "let c = make()\nfetch(c)");
    }

    /** Codex P1 (PR #301 3차): 세미콜론 없는 declare 함수는 반환 타입에서 끝나고 다음 줄 실행 코드는 남는다. */
    @Test
    void AC5_세미콜론_없는_declare_함수_뒤의_코드는_남긴다() {
        same("declare function debug(): void\nfetch('/api/a')", "fetch('/api/a')");
        same("declare function load<T>(id: T): Promise<void>\nfetch('/api/b')", "fetch('/api/b')");
        same("declare function f(x: number)\nfoo()", "foo()");
    }

    /** Codex P1 (PR #301): enum은 값을 읽지 않되, 같은 이름의 바깥 선언을 가리도록 값 없는 바인딩으로 남긴다. */
    @Test
    void AC5_enum은_값_없는_let_바인딩으로_남긴다() {
        same(
                "enum Status { Open = 'open', Done = 'done' }\n"
                        + "const enum E { A }\n"
                        + "export enum F { B } foo()",
                "let Status ;\nlet E ;\nexport let F ; foo()");
    }

    @Test
    void AC5_클래스의_TS_전용_표기를_지운다() {
        same(
                """
                @Injectable()
                export abstract class TodoApi<T> extends Base<T> implements Api, Other {
                  @Input() private readonly cache = new Map<string, Todo[]>()
                  name?: string
                  count!: number
                  static total: number = 0
                  constructor(private readonly http: Http, public base: string) { super() }
                  async list(page?: number): Promise<T[]> { return this.http.get<T[]>(this.base) }
                  abstract remove(id: number): void
                }
                """,
                """
                export class TodoApi extends Base {
                  cache = new Map()
                  name
                  count
                  static total = 0
                  constructor(http, base) { super() }
                  async list(page) { return this.http.get(this.base) }
                  remove(id)
                }
                """);
    }

    @Test
    void AC5_타입이_아닌_콜론과_비교와_이름은_지우지_않는다() {
        List<String> untouched =
                List.of(
                        "const url = cond ? '/a' : '/b'",
                        "const o = { url: '/x', method: 'get', as: 1, satisfies: 2 }",
                        "switch (k) { case 'x': go(); break; default: stop() }",
                        "outer: for (const a of b) { continue outer }",
                        "const v = a ? (b) : c => d",
                        "const w = a ? f(x) : y",
                        "const z = a < b && c > (d)",
                        "if (a < b) { c() }",
                        "const neg = !flag\nreturn !x",
                        "s.as(1); s.satisfies; o.type = 2",
                        "import { a as b } from './x'\nimport * as ns from './y'",
                        "export { c as d }",
                        "const type = 1\nconst t2 = type",
                        "const r = a > b ? c : d");
        for (String code : untouched) {
            assertThat(erased(code, JsTokenizer.Mode.TS)).as(code).isEqualTo(js(code));
        }
    }

    @Test
    void AC5_tsx의_제네릭_화살표와_JSX_식도_지운다() {
        assertThat(
                        erased(
                                "const id = <T,>(x: T) => x\n"
                                    + "const el = <A onClick={(e: Event) => api.post<R>('/x')} />",
                                JsTokenizer.Mode.TSX))
                .isEqualTo(
                        js(
                                "const id = (x) => x\n"
                                        + "const el = <A onClick={(e) => api.post('/x')} />"));
    }

    /** 리뷰 지적: { 없는 interface·implements 머리가 반복되면 다음 {를 찾느라 분석 공용 예산을 제곱으로 쓰지 않는다 (AC14). */
    @Test
    void AC14_본문_없는_interface_implements가_반복돼도_예산을_선형으로_쓴다() {
        String ts =
                "interface X\n".repeat(10_000) + "class A implements B\n".repeat(10_000) + "f()\n";
        List<JsToken> tokens =
                JsTokenizer.tokenize(
                        ts, WorkBudget.unlimited(), Integer.MAX_VALUE, JsTokenizer.Mode.TS);
        WorkBudget budget = new WorkBudget(20_000_000, java.time.Duration.ofSeconds(30));

        List<String> out = texts(TsTypeEraser.erase(tokens, budget));

        assertThat(budget.exhausted()).isFalse();
        assertThat(out).endsWith("f", "(", ")");
    }
}
