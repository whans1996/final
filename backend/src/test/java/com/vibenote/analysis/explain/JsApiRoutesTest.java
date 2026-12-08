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
