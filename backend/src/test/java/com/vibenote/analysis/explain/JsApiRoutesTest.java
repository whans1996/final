package com.vibenote.analysis.explain;

import static com.vibenote.analysis.explain.ApiDetectorTest.file;
import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.pipeline.FileSelector;
import com.vibenote.analysis.pipeline.Layer;
import java.util.List;
import org.junit.jupiter.api.Test;

/** WP-5 AC19: Express·Next 라우트를 API로 탐지하고 그 파일을 controller로 본다. 입력은 테스트 코드로 만든 합성 파일이다. */
class JsApiRoutesTest {

    private static final String EXPRESS_APP =
            """
            const express = require('express');
            const app = express();
            const router = express.Router();

            // app.get('/commented', h)
            app.get('/api/todos', (req, res) => res.json([]));
            router.post('/login', login);
            router.get("/me/:id", me);
            app.use('/api/auth', router);
            app.get('title');
            const s = "app.get('/in-string', h)";
            """;

    @Test
    void WP5_AC19_Express_app_router_라우트와_같은_파일_use_접두를_합친다() {
        List<ApiEndpoint> apis =
                ApiDetector.detect(List.of(file(3, "server/app.js", "controller", EXPRESS_APP)));

        assertThat(apis)
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("GET", "/api/todos", 3L),
                        new ApiEndpoint("POST", "/api/auth/login", 3L),
                        new ApiEndpoint("GET", "/api/auth/me/{id}", 3L));
    }

    @Test
    void WP5_AC19_다른_파일의_router는_접두를_모르면_접두_없이_잡는다() {
        String code =
                """
                import { Router } from 'express';
                const router = Router();
                router.post('/login', login);
                router.all('/ping', ping);
                export default router;
                """;

        assertThat(
                        ApiDetector.detect(
                                List.of(file(4, "server/routes/auth.ts", "controller", code))))
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("POST", "/login", 4L), new ApiEndpoint("ANY", "/ping", 4L));
    }

    // ---- #436: 다른 파일의 app.use 접두 ----

    private static final String TODOS_ROUTER =
            """
            const express = require('express');
            const router = express.Router();
            router.get('/', list);
            router.get('/:id', one);
            module.exports = router;
            """;

    private static final String AUTH_ROUTER =
            """
            import { Router } from 'express';
            const router = Router();
            router.post('/login', login);
            export default router;
            """;

    @Test
    void 이슈436_다른_파일의_app_use가_require_import한_라우터에_접두를_붙인다() {
        String app =
                """
                const express = require('express');
                const todosRouter = require('./routes/todos');
                const app = express();
                const api = express.Router();
                app.use('/api/todos', todosRouter);
                app.use('/api', api);
                api.use('/auth', require('./routes/auth'));
                app.listen(3000);
                """;

        ApiDetector.Detection detection =
                ApiDetector.scan(
                        List.of(
                                file(1, "server/app.js", "controller", app),
                                file(2, "server/routes/todos.js", "controller", TODOS_ROUTER),
                                file(3, "server/routes/auth.ts", "controller", AUTH_ROUTER)));

        assertThat(detection.apis())
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("GET", "/api/todos", 2L),
                        new ApiEndpoint("GET", "/api/todos/{id}", 2L),
                        new ApiEndpoint("POST", "/api/auth/login", 3L));
        assertThat(detection.unprefixed()).isEmpty();
        // 라우터를 붙이기만 하는 진입 파일도 라우트 파일(controller)이다: 그래야 API 탐지 입력에 들어온다
        assertThat(FileSelector.layer("server/app.js", app)).isEqualTo(Layer.CONTROLLER);
    }

    @Test
    void 이슈436_리뷰_경로_없이_붙인_라우터는_접두가_없는_것으로_정해진다() {
        String sameFile =
                """
                const express = require('express');
                const app = express();
                const router = express.Router();
                router.get('/api/health', health);
                app.use(express.json());
                app.use(router);
                """;
        String full =
                """
                const express = require('express');
                const router = express.Router();
                router.get('/api/todos', list);
                module.exports = router;
                """;
        String app =
                """
                const express = require('express');
                const todos = require('./routes/todos');
                const app = express();
                app.use(cors());
                app.use(todos);
                app.use(require('./routes/auth'));
                """;

        ApiDetector.Detection detection =
                ApiDetector.scan(
                        List.of(
                                file(1, "a/server.js", "controller", sameFile),
                                file(2, "server/app.js", "controller", app),
                                file(3, "server/routes/todos.js", "controller", full),
                                file(4, "server/routes/auth.ts", "controller", AUTH_ROUTER)));

        assertThat(detection.apis())
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("GET", "/api/health", 1L),
                        new ApiEndpoint("GET", "/api/todos", 3L),
                        new ApiEndpoint("POST", "/login", 4L));
        assertThat(detection.unprefixed()).isEmpty();
        // 라우터를 붙이기만 하는 진입 파일은 라우트 파일이다 (리뷰 권장 6)
        assertThat(JsApiRoutes.isRouteFile("server/app.js", app)).isTrue();
    }

    @Test
    void 이슈436_리뷰_같은_method_path면_접두를_아는_라우트가_목록에_남는다() {
        String app =
                """
                const express = require('express');
                const app = express();
                app.get('/api/x', x);
                """;
        String orphan =
                """
                const express = require('express');
                const router = express.Router();
                router.get('/api/x', y);
                """;

        ApiDetector.Detection detection =
                ApiDetector.scan(
                        List.of(
                                file(5, "server/app.js", "controller", app),
                                file(2, "server/routes/orphan.js", "controller", orphan)));

        assertThat(detection.apis()).containsExactly(new ApiEndpoint("GET", "/api/x", 5L));
        assertThat(detection.edgeCandidates())
                .containsExactly(new ApiEndpoint("GET", "/api/x", 5L));
        assertThat(detection.withoutUnprefixed(detection.duplicates())).isEmpty();
    }

    @Test
    void 이슈436_ESM_import와_index_파일도_따라간다() {
        String app =
                """
                import express from 'express';
                import todos from './routes';
                const app = express();
                app.use('/v1/todos', todos);
                """;

        assertThat(
                        ApiDetector.scan(
                                        List.of(
                                                file(1, "src/app.ts", "controller", app),
                                                file(
                                                        2,
                                                        "src/routes/index.js",
                                                        "controller",
                                                        TODOS_ROUTER)))
                                .apis())
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("GET", "/v1/todos", 2L),
                        new ApiEndpoint("GET", "/v1/todos/{id}", 2L));
    }

    @Test
    void 이슈436_접두를_정하지_못한_라우터_라우트는_접두_없이_남기고_따로_알린다() {
        // 두 곳에 다른 접두로 붙었다
        String app =
                """
                const express = require('express');
                const todos = require('./routes/todos');
                const app = express();
                app.use('/a', todos);
                app.use('/b', todos);
                app.get('/health', health);
                """;

        ApiDetector.Detection detection =
                ApiDetector.scan(
                        List.of(
                                file(1, "server/app.js", "controller", app),
                                file(2, "server/routes/todos.js", "controller", TODOS_ROUTER),
                                file(3, "server/routes/auth.ts", "controller", AUTH_ROUTER)));

        assertThat(detection.apis())
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("GET", "/health", 1L),
                        new ApiEndpoint("GET", "/", 2L),
                        new ApiEndpoint("GET", "/{id}", 2L),
                        new ApiEndpoint("POST", "/login", 3L));
        // 두 곳에 붙은 todos와 아무도 붙이지 않은 auth는 접두를 모른다. express() 앱의 라우트는 안다
        assertThat(detection.unprefixed())
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("GET", "/", 2L),
                        new ApiEndpoint("GET", "/{id}", 2L),
                        new ApiEndpoint("POST", "/login", 3L));
    }

    @Test
    void 이슈436_require한_이름이_라우터가_아니거나_경로가_없는_파일이면_접두를_붙이지_않는다() {
        String app =
                """
                const express = require('express');
                const todos = require('./routes/missing');
                const app = express();
                app.use('/api/todos', todos);
                """;

        ApiDetector.Detection detection =
                ApiDetector.scan(
                        List.of(
                                file(1, "server/app.js", "controller", app),
                                file(2, "server/routes/todos.js", "controller", TODOS_ROUTER)));

        assertThat(detection.apis())
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("GET", "/", 2L), new ApiEndpoint("GET", "/{id}", 2L));
        assertThat(detection.unprefixed()).hasSize(2);
    }

    @Test
    void WP5_AC19_express를_쓰지_않는_파일의_get_호출은_라우트가_아니다() {
        String code =
                """
                import axios from 'axios';
                const router = useRouter();
                axios.get('/api/todos');
                router.get('/x');
                """;

        assertThat(ApiDetector.detect(List.of(file(5, "src/api/todo.js", "controller", code))))
                .isEmpty();
        assertThat(FileSelector.layer("src/api/todo.js", code)).isEqualTo(Layer.JS);
    }

    @Test
    void WP5_AC19_Next_pages_api는_파일_경로로_method는_req_method_분기로() {
        String withBranches =
                """
                export default function handler(req, res) {
                  if (req.method === 'POST') { return create(req, res); }
                  if ('DELETE' == req.method) { return remove(req, res); }
                  res.json([]);
                }
                """;
        String plain = "export default function handler(req, res) { res.json({}) }";

        assertThat(
                        ApiDetector.detect(
                                List.of(
                                        file(6, "pages/api/todos/[id].ts", "controller", plain),
                                        file(
                                                7,
                                                "src/pages/api/todos/index.js",
                                                "controller",
                                                withBranches),
                                        file(
                                                8,
                                                "pages/api/files/[...slug].ts",
                                                "controller",
                                                plain))))
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("GET", "/api/todos/{id}", 6L),
                        new ApiEndpoint("POST", "/api/todos", 7L),
                        new ApiEndpoint("DELETE", "/api/todos", 7L),
                        new ApiEndpoint("GET", "/api/files/{*slug}", 8L));
    }

    @Test
    void WP5_AC19_Next_app_route는_export한_method_함수만() {
        String code =
                """
                import { NextResponse } from 'next/server';
                export async function GET(request) { return NextResponse.json([]); }
                export const POST = async (request) => NextResponse.json({});
                function PUT() {}
                """;

        assertThat(
                        ApiDetector.detect(
                                List.of(
                                        file(9, "app/api/todos/route.ts", "controller", code),
                                        file(
                                                10,
                                                "src/app/(shop)/api/items/[id]/route.js",
                                                "controller",
                                                "export function DELETE() {}"))))
                .containsExactlyInAnyOrder(
                        new ApiEndpoint("GET", "/api/todos", 9L),
                        new ApiEndpoint("POST", "/api/todos", 9L),
                        new ApiEndpoint("DELETE", "/api/items/{id}", 10L));
    }

    @Test
    void WP5_AC19_Next_pages_method_분기는_문자열_밖에서만_센다() {
        // Codex #438: 문자열에 적힌 예제가 GET을 POST로 바꾸면 안 된다
        String handler =
                """
                export default function handler(req, res) {
                  const help = "req.method === 'POST'";
                  const other = 'switch (req.method) { case "PUT": }';
                  res.json({ help })
                }
                """;
        assertThat(JsApiRoutes.detect("pages/api/todos.ts", handler))
                .containsExactly(new JsApiRoutes.Route("GET", "/api/todos"));

        String real =
                """
                export default function handler(req, res) {
                  if (req.method === 'POST') return res.status(201).end()
                  if ('DELETE' === req.method) return res.status(204).end()
                  res.json([])
                }
                """;
        assertThat(JsApiRoutes.detect("pages/api/todos.ts", real))
                .containsExactly(
                        new JsApiRoutes.Route("POST", "/api/todos"),
                        new JsApiRoutes.Route("DELETE", "/api/todos"));
    }

    @Test
    void WP5_AC19_Next_pages_switch는_req_method_switch의_직속_case만_센다() {
        // Codex #438: 다른 값을 가르는 switch·안쪽 switch의 case는 method가 아니다
        String handler =
                """
                function act(action) {
                  switch (action) { case 'DELETE': return 1 }
                }
                export default function handler(req, res) {
                  switch (req.method) {
                    case 'GET': {
                      switch (req.query.kind) { case 'PUT': break }
                      return res.json([])
                    }
                    case "POST":
                      return res.status(201).end()
                  }
                }
                """;
        assertThat(JsApiRoutes.detect("pages/api/todos.ts", handler))
                .containsExactly(
                        new JsApiRoutes.Route("GET", "/api/todos"),
                        new JsApiRoutes.Route("POST", "/api/todos"));
    }

    @Test
    void WP5_AC19_Next_catch_all은_여러_세그먼트를_받는_경로다() {
        // Codex #438: [...slug]·[[...slug]]는 한 세그먼트 {slug}가 아니다
        assertThat(JsApiRoutes.detect("pages/api/files/[...slug].ts", "export default h"))
                .containsExactly(new JsApiRoutes.Route("GET", "/api/files/{*slug}"));
        assertThat(
                        JsApiRoutes.detect(
                                "app/api/docs/[[...path]]/route.ts", "export function GET() {}"))
                .containsExactly(new JsApiRoutes.Route("GET", "/api/docs/{*path}"));
        assertThat(JsApiRoutes.detect("pages/api/todos/[id].ts", "export default h"))
                .containsExactly(new JsApiRoutes.Route("GET", "/api/todos/{id}"));
    }

    @Test
    void WP5_AC19_Next_index는_pages_파일만_빼고_app_index_폴더는_URL_조각이다() {
        assertThat(JsApiRoutes.detect("pages/api/index.ts", "export default function h() {}"))
                .containsExactly(new JsApiRoutes.Route("GET", "/api"));
        // Codex #438: app 라우터 폴더는 URL 조각 그대로
        assertThat(JsApiRoutes.detect("app/api/index/route.ts", "export function GET() {}"))
                .containsExactly(new JsApiRoutes.Route("GET", "/api/index"));
    }

    @Test
    void WP5_AC19_Next_app_라우터_루트_뒤의_app_폴더는_URL_조각이다() {
        // Codex #438: 라우터 루트(app/·src/app/)를 먼저 정하고 그 뒤 app 폴더는 그대로 둔다
        String get = "export function GET() {}";
        assertThat(JsApiRoutes.detect("src/app/api/app/users/route.ts", get))
                .containsExactly(new JsApiRoutes.Route("GET", "/api/app/users"));
        assertThat(JsApiRoutes.detect("app/api/app/route.ts", get))
                .containsExactly(new JsApiRoutes.Route("GET", "/api/app"));
        // 모노레포 패키지 이름이 app이어도 src/app이 라우터 루트다
        assertThat(JsApiRoutes.detect("packages/app/src/app/api/todos/route.ts", get))
                .containsExactly(new JsApiRoutes.Route("GET", "/api/todos"));
        assertThat(JsApiRoutes.detect("apps/web/app/api/todos/route.ts", get))
                .containsExactly(new JsApiRoutes.Route("GET", "/api/todos"));
    }

    @Test
    void WP5_AC19_라우트_파일은_controller_layer다() {
        assertThat(FileSelector.layer("server/app.js", EXPRESS_APP)).isEqualTo(Layer.CONTROLLER);
        assertThat(FileSelector.layer("pages/api/todos/[id].ts", "export default h"))
                .isEqualTo(Layer.CONTROLLER);
        assertThat(FileSelector.layer("app/api/todos/route.ts", "export function GET() {}"))
                .isEqualTo(Layer.CONTROLLER);
        // pages/api.js는 /api 페이지, pages/api 아래 .d.ts는 타입 선언이라 라우트가 아니다 (리뷰)
        assertThat(JsApiRoutes.isRouteFile("pages/api.js", "export default function P() {}"))
                .isFalse();
        assertThat(JsApiRoutes.isRouteFile("pages/api/types.d.ts", "export type T = string"))
                .isFalse();
        assertThat(JsApiRoutes.isRouteFile("pages/api/index.ts", "export default h")).isTrue();
        // app 아래라도 route 파일이 아니거나 api 페이지가 아니면 그대로
        assertThat(FileSelector.layer("app/todos/page.tsx", "export default function P() {}"))
                .isEqualTo(Layer.JS);
        assertThat(FileSelector.layer("pages/todos.tsx", "export default function P() {}"))
                .isEqualTo(Layer.JS);
        // 테스트 파일은 test 그대로
        assertThat(FileSelector.layer("server/app.test.js", EXPRESS_APP)).isEqualTo(Layer.TEST);
    }

    @Test
    void WP5_AC21_클래스_앞_어노테이션_문자열의_class_글자는_클래스_위치가_아니다() {
        String code =
                """
                @Tag(name = "todo", description = "this class handles todos")
                @RestController
                @RequestMapping("/api/todos")
                public class TodoController {
                    @GetMapping("/{id}") Todo get() { return null; }
                }
                """;

        assertThat(ApiDetector.detect(List.of(ApiDetectorTest.controller(11, code))))
                .containsExactly(new ApiEndpoint("GET", "/api/todos/{id}", 11L));
    }
}
