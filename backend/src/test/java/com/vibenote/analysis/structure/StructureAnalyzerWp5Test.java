package com.vibenote.analysis.structure;

import static com.vibenote.analysis.structure.StructureFiles.file;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ApiEndpoint;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * WP-5 AC21 (#121, docs/specs/WP-5-code-map.md 2.2절): F-21a 구조 그래프의 드문 경우. 경우마다 간선(또는 정확한 줄)이 생기는
 * 예와 틀린 간선이 생기면 안 되는 예를 한 쌍으로 둔다. 입력은 테스트 안의 가짜 프로젝트다.
 */
class StructureAnalyzerWp5Test {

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

    private static List<StructureEdge> http(AnalysisStructureResponse response) {
        return response.edges().stream().filter(e -> e.type() == EdgeType.HTTP).toList();
    }

    private static List<UnresolvedLink> httpUnresolved(AnalysisStructureResponse response) {
        return response.unresolved().stream()
                .filter(u -> u.kind() == UnresolvedKind.HTTP_CALL)
                .toList();
    }

    private static StructureEdge edge(long from, long to, int line) {
        return new StructureEdge(from, to, EdgeType.HTTP, line);
    }

    // ---- #436 Express 라우터 접두 ----

    private static final String TODOS_ROUTER =
            """
            const express = require('express');
            const router = express.Router();
            router.get('/:id', one);
            module.exports = router;
            """;

    private static final String HEALTH_CALL =
            """
            import axios from 'axios'
            axios.get('/health')
            axios.get('/api/todos/7')
            """;

    @Test
    void 이슈436_접두를_모르는_라우터의_라우트는_HTTP_간선_후보가_아니다() {
        AnalysisFile router = file(4, "server/routes/todos.js", "controller", TODOS_ROUTER);
        AnalysisFile fe = js(1, "src/a.js", HEALTH_CALL);
        // 개요는 접두 없이 GET /{id}를 저장한다 (API 목록에는 남는다)
        List<ApiEndpoint> apis = List.of(api("GET", "/{id}", 4));

        AnalysisStructureResponse response =
                StructureService.analyze(
                        analyzer, List.of(fe, router), List.of(router), apis, analyzer.newBudget());

        assertThat(http(response)).isEmpty();
    }

    @Test
    void 이슈436_다른_파일에서_접두를_정한_라우터는_간선이_된다() {
        AnalysisFile app =
                file(
                        3,
                        "server/app.js",
                        "controller",
                        """
                        const express = require('express');
                        const todos = require('./routes/todos');
                        const app = express();
                        app.use('/api/todos', todos);
                        """);
        AnalysisFile router = file(4, "server/routes/todos.js", "controller", TODOS_ROUTER);
        AnalysisFile fe = js(1, "src/a.js", HEALTH_CALL);
        List<ApiEndpoint> apis = List.of(api("GET", "/api/todos/{id}", 4));

        AnalysisStructureResponse response =
                StructureService.analyze(
                        analyzer,
                        List.of(fe, app, router),
                        List.of(app, router),
                        apis,
                        analyzer.newBudget());

        assertThat(http(response)).containsExactly(edge(1, 4, 3));
    }

    // ---- 3. 간선이 빠지는 쪽만인 HTTP 경우 ----

    @Test
    void WP5_AC21_3_HEAD_요청은_GET_매핑과_이어진다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("GET", "/api/items", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                axios.head('/api/todos')
                                fetch('/api/items', { method: 'HEAD' })
                                """));

        assertThat(http(response)).containsExactly(edge(1, 100, 2), edge(1, 101, 3));
    }

    @Test
    void WP5_AC21_3_HEAD는_POST_매핑과_잇지_않는다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("POST", "/api/todos", 100)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                axios.head('/api/todos')
                                """));

        assertThat(http(response)).isEmpty();
        assertThat(httpUnresolved(response))
                .extracting(UnresolvedLink::line, UnresolvedLink::reason)
                .containsExactly(tuple(2, UnresolvedReason.NO_MATCHING_API));
    }

    @Test
    void WP5_AC21_3_끝_슬래시는_같은_경로의_매핑과_이어진다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos/", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                axios.get('/api/todos/')
                                axios.post('/api/todos', {})
                                """));

        assertThat(http(response)).containsExactly(edge(1, 100, 2), edge(1, 101, 3));
    }

    @Test
    void WP5_AC21_3_끝_슬래시는_경로_변수_매핑과_잇지_않는다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos/{id}", 100)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                axios.get('/api/todos/')
                                """));

        assertThat(http(response)).isEmpty();
        assertThat(httpUnresolved(response))
                .extracting(UnresolvedLink::line, UnresolvedLink::reason)
                .containsExactly(tuple(2, UnresolvedReason.NO_MATCHING_API));
    }

    @Test
    void WP5_AC21_3_axios_url_config_직접_호출은_config의_method로_잇는다() {
        AnalysisStructureResponse response =
                run(
                        List.of(
                                api("GET", "/api/todos", 100),
                                api("POST", "/api/todos", 101),
                                api("GET", "/api/items", 102),
                                api("POST", "/api/items", 103),
                                api("GET", "/api/tags/{id}", 104)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                const http = axios.create({ baseURL: '/api' })
                                const ITEMS = '/api/items'
                                axios('/api/todos', { method: 'post' })
                                axios(ITEMS)
                                http('/items', { method: 'POST' })
                                axios(`/api/tags/${id}`)
                                """));

        assertThat(http(response))
                .containsExactly(
                        edge(1, 101, 4), edge(1, 102, 5), edge(1, 103, 6), edge(1, 104, 7));
    }

    @Test
    void WP5_AC21_3_axios_url_config의_method를_모르면_확정하지_않는다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                import { opts } from './opts'
                                axios('/api/todos', { method: pick() })
                                axios({ url: '/api/todos', method: 'post' }, '/api/other')
                                axios(getUrl(), { method: 'post' })
                                axios('/api/todos', opts)
                                """));

        // config가 첫 인자면 둘째 인자는 무시된다 (axios는 첫 인자가 문자열일 때만 url로 본다)
        assertThat(http(response)).containsExactly(edge(1, 101, 4));
        // 계산하지 못한 config에는 baseURL이 있을 수 있다 (axios.get(url, opts)와 같다)
        assertThat(httpUnresolved(response))
                .extracting(UnresolvedLink::line, UnresolvedLink::reason)
                .containsExactly(
                        tuple(3, UnresolvedReason.AMBIGUOUS),
                        tuple(5, UnresolvedReason.URL_UNKNOWN),
                        tuple(6, UnresolvedReason.BASE_URL_UNKNOWN));
    }

    @Test
    void WP5_AC21_3_postForm_putForm_patchForm은_POST_PUT_PATCH다() {
        AnalysisStructureResponse response =
                run(
                        List.of(
                                api("GET", "/api/files", 100),
                                api("POST", "/api/files", 101),
                                api("PUT", "/api/files/{id}", 102),
                                api("PATCH", "/api/files/{id}", 103)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                const http = axios.create({ baseURL: '/api' })
                                axios.postForm('/api/files', form)
                                http.putForm('/files/1', form)
                                http.patchForm('/files/1', form, { headers: {} })
                                """));

        assertThat(http(response))
                .containsExactly(edge(1, 101, 3), edge(1, 102, 4), edge(1, 103, 5));
    }

    @Test
    void WP5_AC21_3_postForm은_GET_매핑과_잇지_않고_없는_getForm은_HTTP_호출이_아니다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/files", 100)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                axios.postForm('/api/files', form)
                                axios.getForm('/api/files')
                                """));

        assertThat(http(response)).isEmpty();
        assertThat(httpUnresolved(response))
                .extracting(UnresolvedLink::line, UnresolvedLink::reason)
                .containsExactly(tuple(2, UnresolvedReason.NO_MATCHING_API));
    }

    // ---- 5. config 별칭 뒤 변경 추적 ----

    @Test
    void WP5_AC21_5_별칭으로_config_속성을_바꾸면_원래_config를_확정하지_않는다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("GET", "/api/other", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                const cfg = { url: '/api/todos' }
                                const c2 = cfg
                                c2.url = '/api/other'
                                axios(cfg)
                                const base = { url: '/api/todos' }
                                let c3
                                c3 = base
                                c3.method = 'POST'
                                axios(base)
                                const opts = { url: '/api/todos' }
                                const pick = flag ? opts : null
                                pick.url = '/api/other'
                                axios(opts)
                                function send(cfg) { const c = cfg; c.url = '/api/other'; return axios(cfg) }
                                send({ url: '/api/todos' })
                                """));

        assertThat(http(response)).isEmpty();
        assertThat(httpUnresolved(response))
                .extracting(UnresolvedLink::line, UnresolvedLink::reason)
                .containsExactly(
                        tuple(5, UnresolvedReason.URL_UNKNOWN),
                        tuple(10, UnresolvedReason.URL_UNKNOWN),
                        tuple(14, UnresolvedReason.URL_UNKNOWN),
                        tuple(15, UnresolvedReason.URL_UNKNOWN));
    }

    @Test
    void WP5_AC21_5_바꾸지_않은_별칭과_전개_복사본의_변경은_config를_그대로_둔다() {
        AnalysisStructureResponse response =
                run(
                        List.of(
                                api("GET", "/api/todos", 100),
                                api("GET", "/api/items", 101),
                                api("GET", "/api/other", 102)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                const cfg = { url: '/api/todos' }
                                const c2 = cfg
                                axios(c2)
                                const items = { url: '/api/items' }
                                const copy = { ...items }
                                copy.url = '/api/other'
                                axios(items)
                                const named = { url: c2.url }
                                named.url = '/api/other'
                                """));

        assertThat(http(response)).containsExactly(edge(1, 100, 4), edge(1, 101, 8));
        assertThat(httpUnresolved(response)).isEmpty();
    }

    @Test
    void WP5_AC21_5_함수에_넘긴_인자는_반환값의_별칭이_아니다() {
        // Codex #438: structuredClone(cfg)의 반환값을 바꿔도 cfg는 그대로다
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("GET", "/other", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                const cfg = { url: '/api/todos' }
                                const copy = structuredClone(cfg)
                                copy.url = '/other'
                                axios(cfg)
                                const kept = { url: '/api/todos' }
                                const same = (kept)
                                same.url = '/other'
                                axios(kept)
                                """));

        // 괄호로 감싼 같은 객체((kept))는 여전히 별칭이라 확정하지 않는다
        assertThat(http(response)).containsExactly(edge(1, 100, 5));
        assertThat(httpUnresolved(response)).hasSize(1);
    }

    @Test
    void WP5_AC19_Next_catch_all_라우트는_여러_세그먼트_호출과_이어진다() {
        // Codex #438: {*slug}는 0개 이상 세그먼트 (ApiPathMatcher)
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/files/{*slug}", 100)),
                        js(
                                1,
                                "src/a.js",
                                """
                                fetch('/api/files/a/b')
                                """));

        assertThat(http(response)).containsExactly(edge(1, 100, 1));
    }

    // ---- 4. 여러 줄 토큰의 끝 줄 ----

    @Test
    void WP5_AC21_4_여러_줄_템플릿_바로_뒤_TS_non_null은_지워_간선이_된다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos/{id}", 100), api("GET", "/api/items", 101)),
                        js(
                                1,
                                "src/api.ts",
                                """
                                import axios from 'axios'
                                export const get = (id: number) => axios.get(`/api/todos/${
                                  id
                                }`!)
                                /* 여러 줄
                                   주석 */ axios.get('/api/items')
                                """));

        assertThat(http(response)).containsExactly(edge(1, 100, 2), edge(1, 101, 6));
        assertThat(httpUnresolved(response)).isEmpty();
    }

    @Test
    void WP5_AC21_4_여러_줄_템플릿_다음_줄은_앞_식에_이어_붙이지_않는다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("GET", "/api/items", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                const url = `/api/${
                                  'todos'
                                }`
                                function items() { return axios.get('/api/items') }
                                axios.get(url)
                                items()
                                """));

        assertThat(http(response)).containsExactly(edge(1, 100, 6), edge(1, 101, 5));
        assertThat(httpUnresolved(response)).isEmpty();
    }

    // ---- 1. 템플릿 ${} 안의 함수·const 범위 ----

    @Test
    void WP5_AC21_1_템플릿_안_화살표_함수의_const와_래퍼는_제_범위에서_URL로_쓴다() {
        AnalysisStructureResponse response =
                run(
                        List.of(
                                api("GET", "/api/todos", 100),
                                api("GET", "/api/items", 101),
                                api("GET", "/api/tags", 102)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                const url = '/api/items'
                                const a = `${(() => { const url = '/api/todos'; return axios.get(url) })()}`
                                const b = `${(() => { const load = (p) => axios.get(p); return load('/api/tags') })()}`
                                axios.get(url)
                                """));

        assertThat(http(response))
                .containsExactlyInAnyOrder(edge(1, 100, 3), edge(1, 102, 4), edge(1, 101, 5));
        assertThat(httpUnresolved(response)).isEmpty();
    }

    @Test
    void WP5_AC21_1_템플릿_안_선언은_밖을_가리지_않고_안에서_바꾼_매개변수는_인라인하지_않는다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                import axios from 'axios'
                                function req(u) { return axios.post(u) }
                                const s = `${function req(u) { return axios.get(u) }}`
                                const k = `${class axios { get() {} }}`
                                const t = `${(() => { const f = (u) => { u = '/api/other'; return axios.get(u) }; return f('/api/todos') })()}`
                                req('/api/todos')
                                """));

        assertThat(http(response)).containsExactly(edge(1, 101, 6));
        assertThat(httpUnresolved(response))
                .extracting(UnresolvedLink::line, UnresolvedLink::reason)
                .containsExactly(
                        tuple(3, UnresolvedReason.URL_UNKNOWN),
                        tuple(5, UnresolvedReason.URL_UNKNOWN));
    }

    // ---- 2. 비엄격 모드 블록 함수 선언 (Annex B) ----

    @Test
    void WP5_AC21_2_CommonJS_비엄격_스크립트의_블록_함수는_둘러싼_함수에서도_보인다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                const axios = require('axios')
                                function load(ok) {
                                  if (ok) {
                                    function get(u) { return axios.get(u) }
                                  }
                                  return get('/api/todos')
                                }
                                module.exports = { load }
                                """));

        assertThat(http(response)).containsExactly(edge(1, 100, 6));
        assertThat(httpUnresolved(response)).isEmpty();
    }

    @Test
    void WP5_AC21_2_같은_범위에_같은_이름_함수가_또_있으면_블록_뒤는_모름이고_틀린_간선을_만들지_않는다() {
        // 리뷰 지적: 블록이 실행되지 않으면 바깥 get(POST)이 남는다. 블록 함수로 확정하면 GET 간선이 틀린다
        AnalysisStructureResponse outer =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                const axios = require('axios')
                                function get(u) { return axios.post(u) }
                                if (x) { function get(u) { return axios.get(u) } }
                                get('/api/todos')
                                """));
        assertThat(http(outer)).isEmpty();

        // if/else 두 블록의 같은 이름 함수: 뒤 블록으로 확정하지 않는다
        AnalysisStructureResponse branches =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos", 101)),
                        js(
                                1,
                                "src/b.js",
                                """
                                const axios = require('axios')
                                function load(a) {
                                  if (a) { function g(u) { return axios.post(u) } }
                                  else { function g(u) { return axios.get(u) } }
                                  return g('/api/todos')
                                }
                                module.exports = { load }
                                """));
        assertThat(http(branches)).isEmpty();

        // 블록 앞은 바깥 함수 그대로 (호이스팅), 블록 안은 블록 함수
        AnalysisStructureResponse around =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos", 101)),
                        js(
                                1,
                                "src/c.js",
                                """
                                const axios = require('axios')
                                function get(u) { return axios.post(u) }
                                get('/api/todos')
                                if (x) {
                                  function get(u) { return axios.get(u) }
                                  get('/api/todos')
                                }
                                """));
        assertThat(http(around)).containsExactlyInAnyOrder(edge(1, 101, 3), edge(1, 100, 6));

        // 엄격 여부를 모르는 스크립트도 블록 뒤를 바깥 함수로 확정하지 않는다
        AnalysisStructureResponse script =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos", 101)),
                        js(
                                1,
                                "src/d.js",
                                """
                                function get(u) { return fetch(u, { method: 'POST' }) }
                                if (x) { function get(u) { return fetch(u) } }
                                get('/api/todos')
                                """));
        assertThat(http(script)).isEmpty();
    }

    @Test
    void WP5_AC21_2_use_strict와_ES_모듈의_블록_함수는_블록_밖에서_보이지_않는다() {
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                'use strict'
                                const axios = require('axios')
                                function get(u) { return axios.post(u) }
                                function load(ok) {
                                  if (ok) {
                                    function get(u) { return axios.get(u) }
                                  }
                                  return get('/api/todos')
                                }
                                """),
                        js(
                                2,
                                "src/b.js",
                                """
                                import axios from 'axios'
                                function get(u) { return axios.post(u) }
                                export function load(ok) {
                                  if (ok) {
                                    function get(u) { return axios.get(u) }
                                  }
                                  return get('/api/todos')
                                }
                                """),
                        js(
                                3,
                                "src/c.js",
                                """
                                const axios = require('axios')
                                function get(u) { return axios.post(u) }
                                function load(ok) {
                                  'use strict'
                                  if (ok) {
                                    function get(u) { return axios.get(u) }
                                  }
                                  return get('/api/todos')
                                }
                                class A { m(ok) { if (ok) { function get(u) { return axios.get(u) } } return get('/api/todos') } }
                                """));

        assertThat(http(response))
                .containsExactlyInAnyOrder(edge(1, 101, 8), edge(2, 101, 7), edge(3, 101, 8));
        assertThat(httpUnresolved(response))
                .extracting(UnresolvedLink::fileId, UnresolvedLink::line, UnresolvedLink::reason)
                .containsExactlyInAnyOrder(
                        tuple(1L, 6, UnresolvedReason.URL_UNKNOWN),
                        tuple(2L, 5, UnresolvedReason.URL_UNKNOWN),
                        tuple(3L, 6, UnresolvedReason.URL_UNKNOWN),
                        tuple(3L, 10, UnresolvedReason.URL_UNKNOWN));
    }

    @Test
    void WP5_AC21_2_엄격한지_모르는_스크립트는_블록_밖_이름을_모름으로_둔다() {
        // import·export·require가 없는 .js는 번들러가 ES 모듈(엄격)로 읽을 수도, 고전 스크립트(비엄격)로 읽을 수도 있다
        AnalysisStructureResponse response =
                run(
                        List.of(api("GET", "/api/todos", 100), api("POST", "/api/todos", 101)),
                        js(
                                1,
                                "src/a.js",
                                """
                                function get(u) { return fetch(u, { method: 'POST' }) }
                                function load(ok) {
                                  if (ok) {
                                    function get(u) { return fetch(u) }
                                  }
                                  return get('/api/todos')
                                }
                                """));

        assertThat(http(response)).isEmpty();
        assertThat(httpUnresolved(response))
                .extracting(UnresolvedLink::line, UnresolvedLink::reason)
                .containsExactlyInAnyOrder(
                        tuple(4, UnresolvedReason.URL_UNKNOWN),
                        tuple(6, UnresolvedReason.URL_UNKNOWN));
    }
}
