package com.vibenote.analysis.structure;

import static com.vibenote.analysis.structure.StructureFiles.file;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ApiEndpoint;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * F-26b AC1·AC2·AC5·AC14 TS·TSX 구조 계산 (docs/specs/F-26b-ts-react-structure.md). 입력은 테스트 안의 가짜
 * 프로젝트다.
 */
class StructureAnalyzerTsTest {

    private final StructureAnalyzer analyzer = new StructureAnalyzer(150, 100);

    private static AnalysisFile js(long id, String path, String content) {
        return file(id, path, path.endsWith(".vue") ? "vue" : "js", content);
    }

    private static ApiEndpoint api(String method, String path, long fileId) {
        return new ApiEndpoint(method, path, fileId);
    }

    private AnalysisStructureResponse run(List<ApiEndpoint> apis, AnalysisFile... files) {
        return analyzer.analyze(List.of(files), apis, null);
    }

    private static List<StructureEdge> edges(AnalysisStructureResponse response, EdgeType type) {
        return response.edges().stream().filter(e -> e.type() == type).toList();
    }

    private static List<UnresolvedLink> unresolved(
            AnalysisStructureResponse response, UnresolvedKind kind) {
        return response.unresolved().stream().filter(u -> u.kind() == kind).toList();
    }

    private static final List<ApiEndpoint> TODO_APIS =
            List.of(
                    api("GET", "/api/todos", 100),
                    api("POST", "/api/todos", 101),
                    api("DELETE", "/api/todos/{id}", 102),
                    api("GET", "/api/todos/done", 103));

    @Test
    void AC1_TS_문법이_가득한_파일도_PARSE_ERROR_없이_import_간선을_만든다() {
        AnalysisStructureResponse response =
                run(
                        null,
                        js(
                                1,
                                "src/api/todo.ts",
                                """
                                import type { Todo } from './types'
                                import { http } from '@/lib/http'
                                export interface Page<T> { items: T[]; total?: number }
                                type Id = string | number
                                enum Status { Open = 'open', Done = 'done' }
                                declare const VERSION: string
                                @Injectable()
                                export abstract class TodoApi<T> implements Api {
                                  private readonly cache = new Map<string, Todo[]>()
                                  constructor(protected base: string) {}
                                  list(page?: number): Promise<Page<Todo>> {
                                    const url = `/todos?page=${page ?? 1}` as const
                                    return http.get<Page<Todo>>(url)!.then(r => r.data satisfies Page<Todo>)
                                  }
                                }
                                """),
                        js(2, "src/api/types.ts", "export interface Todo { id: number }\n"),
                        js(
                                3,
                                "src/lib/http.ts",
                                "export const http = { get: (u: string) => u }\n"));

        assertThat(unresolved(response, UnresolvedKind.PARSE)).isEmpty();
        assertThat(edges(response, EdgeType.IMPORT))
                .containsExactly(new StructureEdge(1, 3, EdgeType.IMPORT, 2));
    }

    @Test
    void AC2_tsx_컴포넌트의_JSX_식_안_호출이_다른_파일_인스턴스로_HTTP_간선이_된다() {
        AnalysisStructureResponse response =
                run(
                        TODO_APIS,
                        js(
                                1,
                                "src/components/TodoForm.tsx",
                                """
                                import { useState } from 'react'
                                import { api } from '../api/client'
                                export function TodoForm({ onDone }: { onDone: () => void }) {
                                  const [title, setTitle] = useState<string>('')
                                  return (
                                    <form onSubmit={(e: FormEvent) => { e.preventDefault(); api.post('/todos', { title }).then(onDone) }}>
                                      <input value={title} onChange={e => setTitle(e.target.value)} placeholder="할 일 / don't" />
                                      <button type="submit">추가</button>
                                    </form>
                                  )
                                }
                                """),
                        js(
                                2,
                                "src/api/client.ts",
                                """
                                import axios from 'axios'
                                export const api = axios.create({ baseURL: '/api' })
                                """));

        assertThat(unresolved(response, UnresolvedKind.PARSE)).isEmpty();
        assertThat(edges(response, EdgeType.IMPORT))
                .containsExactly(new StructureEdge(1, 2, EdgeType.IMPORT, 2));
        assertThat(edges(response, EdgeType.HTTP))
                .containsExactly(new StructureEdge(1, 101, EdgeType.HTTP, 6));
    }

    @Test
    void AC5_타입을_뺀_JS와_같은_HTTP_간선과_확인하지_못한_연결이_나온다() {
        AnalysisStructureResponse ts =
                run(
                        TODO_APIS,
                        js(
                                10,
                                "src/api/todo.ts",
                                """
                                import axios, { type AxiosInstance } from 'axios'
                                import type { Todo } from './types'
                                const BASE = '/api' as const
                                const http: AxiosInstance = axios.create({ baseURL: BASE })
                                export const list = (): Promise<Todo[]> => http.get<Todo[]>('/todos').then(r => r.data)
                                export const create = (t: Todo) => http.post<Todo>('/todos', t)
                                export async function remove(id?: number): Promise<void> { await axios.delete(`${BASE}/todos/${id!}`) }
                                export const pick = (cond: boolean) => http.get(cond ? '/todos' : '/todos/done')
                                export const raw = (url: string) => fetch(url as string)
                                export const opt = { url: '/todos', method: 'get' } satisfies Record<string, string>
                                export const done = () => http.request({ url: '/todos/done', method: 'get' as Method })
                                """));
        AnalysisStructureResponse js =
                run(
                        TODO_APIS,
                        js(
                                10,
                                "src/api/todo.js",
                                """
                                import axios from 'axios'
                                // 타입 import 자리
                                const BASE = '/api'
                                const http = axios.create({ baseURL: BASE })
                                export const list = () => http.get('/todos').then(r => r.data)
                                export const create = (t) => http.post('/todos', t)
                                export async function remove(id) { await axios.delete(`${BASE}/todos/${id}`) }
                                export const pick = (cond) => http.get(cond ? '/todos' : '/todos/done')
                                export const raw = (url) => fetch(url)
                                export const opt = { url: '/todos', method: 'get' }
                                export const done = () => http.request({ url: '/todos/done', method: 'get' })
                                """));

        assertThat(edges(ts, EdgeType.HTTP))
                .isEqualTo(edges(js, EdgeType.HTTP))
                .contains(
                        new StructureEdge(10, 100, EdgeType.HTTP, 5),
                        new StructureEdge(10, 101, EdgeType.HTTP, 6),
                        new StructureEdge(10, 102, EdgeType.HTTP, 7),
                        new StructureEdge(10, 103, EdgeType.HTTP, 11));
        // detail은 원문 발췌라 TS 원문(fetch(url as string))이 그대로 보인다. 위치·사유가 같은지 본다
        assertThat(unresolved(ts, UnresolvedKind.HTTP_CALL))
                .extracting(UnresolvedLink::line, UnresolvedLink::reason)
                .isEqualTo(
                        unresolved(js, UnresolvedKind.HTTP_CALL).stream()
                                .map(u -> tuple(u.line(), u.reason()))
                                .toList())
                .isNotEmpty();
        assertThat(unresolved(ts, UnresolvedKind.PARSE)).isEmpty();
    }

    @Test
    void AC14_나눌_수_없는_TSX는_그_파일만_PARSE_ERROR이고_결과는_항상_같다() {
        AnalysisFile broken = js(1, "src/Broken.tsx", "export const A = () => <div><span></div>\n");
        AnalysisFile ok =
                js(
                        2,
                        "src/Ok.tsx",
                        "import { B } from './B'\nexport const A = () => <B x={1} />\n");
        AnalysisFile b =
                js(3, "src/B.tsx", "export const B = (p: { x: number }) => <i>{p.x}</i>\n");

        AnalysisStructureResponse first = run(TODO_APIS, broken, ok, b);
        AnalysisStructureResponse second = run(TODO_APIS, broken, ok, b);

        assertThat(unresolved(first, UnresolvedKind.PARSE))
                .extracting(UnresolvedLink::fileId)
                .containsExactly(1L);
        assertThat(edges(first, EdgeType.IMPORT))
                .containsExactly(new StructureEdge(2, 3, EdgeType.IMPORT, 1));
        assertThat(second).isEqualTo(first);
    }

    private static AnalysisFile importer(long id, String path) {
        return js(id, path, "import { B } from './B'\nexport const A = 1\n");
    }

    /** 리뷰 지적: AC14의 중첩 상한·예산 소진을 TS·TSX 경로로도 본다 (토큰 상한은 JsModuleReaderTsTest). */
    @Test
    void AC14_JSX가_너무_깊게_중첩되면_그_파일만_PARSE_ERROR다() {
        String deep = "<a>".repeat(100) + "</a>".repeat(100);
        AnalysisFile nested = js(1, "src/Deep.tsx", "export const A = () => " + deep + "\n");

        AnalysisStructureResponse response =
                run(
                        null,
                        nested,
                        importer(2, "src/Ok.ts"),
                        js(3, "src/B.ts", "export const B = 1\n"));

        assertThat(unresolved(response, UnresolvedKind.PARSE))
                .extracting(UnresolvedLink::fileId, UnresolvedLink::detail)
                .containsExactly(tuple(1L, "JSX가 너무 깊게 중첩되었습니다."));
        assertThat(edges(response, EdgeType.IMPORT))
                .containsExactly(new StructureEdge(2, 3, EdgeType.IMPORT, 1));
    }

    @Test
    void AC14_TS_파일을_읽다가_예산을_다_쓰면_예산_소진으로_남기고_멈추지_않는다() {
        StructureAnalyzer tight =
                new StructureAnalyzer(150, 100, 2_000, java.time.Duration.ofSeconds(5));
        String body =
                "const f = (a: number, b: string): Promise<void> => g(a as any, b!)\n".repeat(200);

        AnalysisStructureResponse response =
                tight.analyze(List.of(js(1, "src/Big.ts", body)), null, null);

        assertThat(unresolved(response, UnresolvedKind.PARSE))
                .extracting(UnresolvedLink::fileId, UnresolvedLink::detail)
                .containsExactly(tuple(1L, WorkBudget.EXHAUSTED_DETAIL));
        assertThat(response.edgesTruncated()).isTrue();
    }

    /** Codex P1 (PR #301 3차): JSX 요소 값은 모른다. 합성 토큰이 숫자로 계산돼 /api/0 같은 틀린 간선을 만들지 않는다. */
    @Test
    void AC5_JSX_요소를_넣은_URL은_모름이다() {
        AnalysisStructureResponse response =
                run(
                        // 후보가 둘이라, 값이 0으로 확정되면 /api/0 간선이 생기고 모르면 간선이 없다
                        List.of(api("GET", "/api/0", 100), api("GET", "/api/1", 101)),
                        js(1, "src/a.tsx", "const element = <div />\nfetch(`/api/${element}`)\n"));

        assertThat(edges(response, EdgeType.HTTP)).isEmpty();
        assertThat(unresolved(response, UnresolvedKind.HTTP_CALL))
                .extracting(UnresolvedLink::line)
                .containsExactly(2);
        assertThat(unresolved(response, UnresolvedKind.PARSE)).isEmpty();
    }

    /** Codex P1 (PR #301): enum을 지워도 같은 이름의 바깥 const를 가리므로 바깥 URL로 틀린 간선을 만들지 않는다. */
    @Test
    void AC5_바깥_const를_가리는_enum은_바깥_URL로_읽지_않는다() {
        AnalysisStructureResponse response =
                run(
                        TODO_APIS,
                        js(
                                1,
                                "src/api/a.ts",
                                """
                                import axios from 'axios'
                                const API = '/api/todos'
                                export function f() {
                                  enum API { A = 'x' }
                                  return axios.get(API)
                                }
                                """));

        assertThat(edges(response, EdgeType.HTTP)).isEmpty();
        assertThat(unresolved(response, UnresolvedKind.HTTP_CALL))
                .extracting(UnresolvedLink::line)
                .containsExactly(5);
    }
}
