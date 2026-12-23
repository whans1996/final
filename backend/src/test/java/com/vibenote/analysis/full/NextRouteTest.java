package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.vibenote.analysis.domain.AnalysisFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** AS-1 AC6: Next.js App Router의 route.ts에서 다른 파일의 확인된 함수까지. 입력은 직접 만든 예제다. */
class NextRouteTest {

    private static final String ROUTE =
            """
            import { NextResponse } from 'next/server'
            import { createPost } from '@/lib/posts'

            export async function POST(request: Request) {
              const body = await request.json()
              const post = await createPost(body.title)
              return NextResponse.json(post)
            }
            """;

    private static final String POSTS =
            """
            import { insertPost } from './db'

            export async function createPost(title: string) {
              if (!title) throw new Error('title')
              return insertPost(title)
            }
            """;

    private static final String DB =
            """
            export const insertPost = async (title: string) => {
              return { id: 1, title }
            }
            """;

    private static AnalysisFile file(long id, String path, String layer, String content) {
        return StaticRouteBuilderTest.file(id, path, layer, content);
    }

    private static List<AnalysisFile> project(String route, String posts, String db) {
        List<AnalysisFile> files = new ArrayList<>();
        files.add(file(1, "app/api/posts/route.ts", "controller", route));
        files.add(file(2, "lib/posts.ts", "js", posts));
        files.add(file(3, "lib/db.ts", "js", db));
        return files;
    }

    private static List<RouteStep> steps(List<AnalysisFile> files) {
        return StaticRouteBuilderTest.build(files).getFirst().steps();
    }

    private static List<Long> ids(String route, String posts, String db) {
        return steps(project(route, posts, db)).stream().map(RouteStep::fileId).toList();
    }

    @Test
    void AC6_라우트에서_가져온_함수와_그_다음_함수까지_잇는다() {
        assertThat(steps(project(ROUTE, POSTS, DB)))
                .extracting(
                        RouteStep::order,
                        RouteStep::layer,
                        RouteStep::fileId,
                        RouteStep::symbol,
                        RouteStep::startLine,
                        RouteStep::endLine)
                .containsExactly(
                        tuple(1, "controller", 1L, "POST", 4, 8),
                        tuple(2, "server", 2L, "createPost", 3, 6),
                        tuple(3, "server", 3L, "insertPost", 1, 3));
    }

    @Test
    void AC6_src_폴더_상대_경로_이름_바꾼_import도_잇는다() {
        List<AnalysisFile> files = new ArrayList<>();
        files.add(file(1, "src/app/api/posts/route.ts", "controller", ROUTE));
        files.add(file(2, "src/lib/posts.ts", "js", POSTS));
        assertThat(steps(files)).extracting(RouteStep::fileId).containsExactly(1L, 2L);

        assertThat(
                        ids(
                                ROUTE.replace("@/lib/posts", "../../../lib/posts")
                                        .replace("{ createPost }", "{ createPost as make }")
                                        .replace("await createPost(", "await make("),
                                POSTS,
                                DB))
                .containsExactly(1L, 2L, 3L);
    }

    @Test
    void AC6_default로_내보낸_함수와_묶음_import_객체의_메서드도_잇는다() {
        assertThat(
                        ids(
                                ROUTE.replace("{ createPost }", "makePost")
                                        .replace("await createPost(", "await makePost("),
                                POSTS.replace("export async", "export default async"),
                                DB))
                .containsExactly(1L, 2L, 3L);
        assertThat(
                        ids(
                                ROUTE.replace("{ createPost }", "* as posts")
                                        .replace("await createPost(", "await posts.createPost("),
                                POSTS,
                                DB))
                .containsExactly(1L, 2L, 3L);
        assertThat(
                        ids(
                                ROUTE.replace("{ createPost }", "{ postService }")
                                        .replace("await createPost(", "await postService.create("),
                                """
                                export const postService = {
                                  async create(title: string) {
                                    return { title }
                                  },
                                }
                                """,
                                DB))
                .containsExactly(1L, 2L);
    }

    @Test
    void AC6_확인되지_않는_호출에서는_라우트에서_멈춘다() {
        String db =
                "export function query(sql: string) {\n"
                        + "  return sql\n"
                        + "}\n"
                        + "export const db = makeDb()\n";
        for (String route :
                List.of(
                        // 패키지 함수
                        ROUTE.replace("@/lib/posts", "some-package"),
                        // 없는 파일
                        ROUTE.replace("@/lib/posts", "@/lib/missing"),
                        // 타입만 가져옴
                        ROUTE.replace("import { createPost }", "import type { createPost }"),
                        // 같은 이름을 안에서 다시 선언
                        ROUTE.replace(
                                "const body =",
                                "const createPost = (t: string) => t\n  const body ="),
                        // 주석 속 호출
                        ROUTE.replace("const post = await createPost", "// await createPost"),
                        // 객체가 아닌 것의 메서드: 같은 파일의 다른 함수로 잇지 않는다
                        ROUTE.replace("{ createPost } from '@/lib/posts'", "{ db } from '@/lib/db'")
                                .replace("await createPost(", "await db.query("))) {
            assertThat(ids(route, POSTS, db)).as(route).containsExactly(1L);
        }
    }

    @Test
    void AC6_서로_부르는_함수는_돌지_않고_끝난다() {
        assertThat(
                        ids(
                                ROUTE,
                                POSTS,
                                """
                                import { createPost } from './posts'
                                export async function insertPost(title: string) {
                                  return createPost(title)
                                }
                                """))
                .containsExactly(1L, 2L, 3L);
    }

    @Test
    void AC6_루트가_여럿이라_어느_파일인지_모르면_잇지_않는다() {
        List<AnalysisFile> files = new ArrayList<>();
        files.add(file(1, "web/app/api/posts/route.ts", "controller", ROUTE));
        files.add(file(2, "web/lib/posts.ts", "js", POSTS));
        files.add(file(3, "lib/posts.ts", "js", POSTS));

        assertThat(steps(files)).extracting(RouteStep::fileId).containsExactly(1L);
    }

    @Test
    void AC6_연결이나_로그인_확인보다_실제_일을_하는_함수로_잇는다() {
        List<AnalysisFile> files =
                project(
                        ROUTE.replace(
                                        "import { createPost }",
                                        "import { connectDB } from '@/lib/connect'\n"
                                                + "import { createPost }")
                                .replace("  const body", "  await connectDB()\n  const body"),
                        POSTS,
                        DB);
        files.add(
                file(
                        4,
                        "lib/connect.ts",
                        "js",
                        "export async function connectDB() {\n  return true\n}\n"));
        assertThat(steps(files)).extracting(RouteStep::fileId).containsExactly(1L, 2L, 3L);

        // 준비 함수뿐이면 그것이라도 보인다
        files.get(0)
                .setContent(files.get(0).getContent().replace("await createPost(body.title)", "1"));
        assertThat(steps(files)).extracting(RouteStep::fileId).containsExactly(1L, 4L);
    }

    @Test
    void AC6_안쪽에_선언된_같은_이름의_함수로_잇지_않는다() {
        String route =
                ROUTE.replace("{ createPost }", "{ postService }")
                        .replace("await createPost(", "await postService.create(");
        assertThat(
                        ids(
                                route,
                                """
                                export const postService = {
                                  hooks: {
                                    create(title: string) {
                                      return title
                                    },
                                  },
                                  create: makeCreate(),
                                }
                                """,
                                DB))
                .containsExactly(1L);
        assertThat(
                        ids(
                                ROUTE,
                                """
                                export const createPost = wrap(() => {
                                  function createPost(title: string) {
                                    return title
                                  }
                                  return createPost
                                })
                                """,
                                DB))
                .containsExactly(1L);
        assertThat(
                        ids(
                                route,
                                """
                                export const postService: Service = {
                                  list: () => [1, 2],
                                  create: async (title: string) => {
                                    return title
                                  },
                                }
                                """,
                                DB))
                .containsExactly(1L, 2L);
    }

    @Test
    void AC6_큰_파일의_함수를_여러_번_불러도_금방_끝난다() {
        StringBuilder lib = new StringBuilder();
        StringBuilder calls = new StringBuilder();
        for (int i = 0; i < 3_000; i++) {
            lib.append("export function f").append(i).append("() {\n  return 1\n}\n");
            calls.append("  lib.missing").append(i).append("()\n");
        }
        String route =
                "import * as lib from '@/lib/posts'\nexport async function POST() {\n"
                        + calls
                        + "}\n";
        long start = System.nanoTime();
        assertThat(ids(route, lib.toString(), DB)).containsExactly(1L);
        assertThat(java.time.Duration.ofNanos(System.nanoTime() - start))
                .isLessThan(java.time.Duration.ofSeconds(8));
    }

    @Test
    void AC6_선언만_하고_부르지_않은_안쪽_함수의_호출로_잇지_않는다() {
        String imports =
                "import { insertPost } from '@/lib/db'\nimport { createPost } from '@/lib/posts'\n";
        for (String body :
                List.of(
                        "  const later = () => insertPost('a')\n  return createPost('b')\n",
                        "  function later() {\n"
                                + "    return insertPost('a')\n"
                                + "  }\n"
                                + "  return createPost('b')\n",
                        "  const o = { later: () => insertPost('a') }\n  return createPost('b')\n",
                        "  const o = { later() { return insertPost('a') } }\n"
                                + "  return createPost('b')\n",
                        "  const later = () => insertPost('a')\n"
                                + "  const r = createPost('b')\n"
                                + "  later()\n"
                                + "  return r\n")) {
            for (String head :
                    List.of(
                            "export async function POST() {\n",
                            "export const POST = async () => {\n")) {
                assertThat(ids(imports + head + body + "}\n", POSTS, DB))
                        .as(head + body)
                        .startsWith(1L, 2L);
            }
        }
        // 부른 안쪽 함수와, 다른 호출에 바로 넘긴 함수는 실행된다
        for (String body :
                List.of(
                        "  const now = () => insertPost('a')\n"
                                + "  await now()\n"
                                + "  return createPost('b')\n",
                        "  await db.run(async () => {\n"
                                + "    await insertPost('a')\n"
                                + "  })\n"
                                + "  return createPost('b')\n",
                        "  await db.run(async function work() {\n"
                                + "    await insertPost('a')\n"
                                + "  })\n"
                                + "  return createPost('b')\n")) {
            assertThat(ids(imports + "export async function POST() {\n" + body + "}\n", POSTS, DB))
                    .as(body)
                    .containsExactly(1L, 3L);
        }
    }
}
