package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.vibenote.analysis.domain.AnalysisFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** AS-1 AC4: Service → Spring Data 상속 메서드 → 엔티티·테이블. 입력은 직접 만든 게시판 예제다 (eval 데이터 금지). */
class JpaRouteTest {

    private static final String ROOT = "src/main/java/com/example/board/";

    private static final String CONTROLLER =
            """
            package com.example.board.post;

            @RestController
            @RequestMapping("/posts")
            public class PostController {
                private final PostService postService;

                PostController(PostService postService) {
                    this.postService = postService;
                }

                @PostMapping
                public Long create(@RequestBody String title) {
                    return postService.create(title);
                }
            }
            """;

    private static final String REPOSITORY =
            """
            package com.example.board.post;

            import java.util.List;
            import org.springframework.data.jpa.repository.JpaRepository;

            public interface PostRepository extends JpaRepository<Post, Long> {
                List<Post> findByTitle(String title);
            }
            """;

    private static final String ENTITY =
            """
            package com.example.board.post;

            import jakarta.persistence.Entity;
            import jakarta.persistence.Id;
            import jakarta.persistence.Table;

            @Entity
            @Table(name = "posts")
            public class Post {
                @Id private Long id;
                private String title;
            }
            """;

    private static String service(String body) {
        return """
        package com.example.board.post;

        @Service
        public class PostService {
            private final PostRepository postRepository;

            PostService(PostRepository postRepository) {
                this.postRepository = postRepository;
            }

            public Long create(String title) {
                BODY
            }
        }
        """
                .replace("BODY", body);
    }

    private static List<RouteStep> steps(String body, String repository, String entity) {
        List<AnalysisFile> files = new ArrayList<>();
        files.add(file(1, "post/PostController.java", "controller", CONTROLLER));
        files.add(file(2, "post/PostService.java", "service", service(body)));
        files.add(file(3, "post/PostRepository.java", "mapper", repository));
        files.add(file(4, "post/Post.java", "domain", entity));
        return StaticRouteBuilderTest.build(files).getFirst().steps();
    }

    private static AnalysisFile file(long id, String path, String layer, String content) {
        return StaticRouteBuilderTest.file(id, ROOT + path, layer, content);
    }

    private static List<Long> ids(List<RouteStep> steps) {
        return steps.stream().map(RouteStep::fileId).toList();
    }

    @Test
    void AC4_상속_메서드_save를_리포지토리_선언과_엔티티_테이블까지_잇는다() {
        List<RouteStep> steps =
                steps("return postRepository.save(new Post(title)).getId();", REPOSITORY, ENTITY);

        assertThat(steps)
                .extracting(
                        RouteStep::order,
                        RouteStep::layer,
                        RouteStep::fileId,
                        RouteStep::symbol,
                        RouteStep::startLine,
                        RouteStep::endLine,
                        RouteStep::table)
                .containsExactly(
                        tuple(1, "controller", 1L, "create", 13, 15, null),
                        tuple(2, "service", 2L, "create", 11, 13, null),
                        tuple(3, "mapper", 3L, "save", 6, 6, null),
                        tuple(4, "domain", 4L, null, 7, 12, new EntityTable("posts")));
    }

    @Test
    void AC4_직접_선언한_파생_조회도_엔티티까지_잇는다() {
        List<RouteStep> steps =
                steps(
                        "return postRepository.findByTitle(title).get(0).getId();",
                        REPOSITORY,
                        ENTITY);

        assertThat(steps)
                .extracting(RouteStep::fileId, RouteStep::symbol)
                .endsWith(tuple(3L, "findByTitle"), tuple(4L, null));
    }

    @Test
    void AC4_컨트롤러가_리포지토리를_바로_불러도_잇는다() {
        List<AnalysisFile> files = new ArrayList<>();
        files.add(
                file(
                        1,
                        "post/PostController.java",
                        "controller",
                        CONTROLLER
                                .replace("PostService", "PostRepository")
                                .replace("postService", "postRepository")
                                .replace(".create(title)", ".count()")));
        files.add(file(3, "post/PostRepository.java", "mapper", REPOSITORY));
        files.add(file(4, "post/Post.java", "domain", ENTITY));

        assertThat(ids(StaticRouteBuilderTest.build(files).getFirst().steps()))
                .containsExactly(1L, 3L, 4L);
    }

    @Test
    void AC4_테이블_이름이_코드에_없으면_이름을_지어내지_않는다() {
        for (String entity :
                List.of(
                        ENTITY.replace("@Table(name = \"posts\")\n", ""),
                        ENTITY.replace("@Table(name = \"posts\")", "@Table"),
                        ENTITY.replace("\"posts\"", "Names.POSTS"),
                        ENTITY.replace("\"posts\"", "\"\""))) {
            List<RouteStep> steps =
                    steps(
                            "return postRepository.save(new Post(title)).getId();",
                            REPOSITORY,
                            entity);

            assertThat(steps.getLast().fileId()).isEqualTo(4L);
            assertThat(steps.getLast().table()).isEqualTo(new EntityTable(null));
        }
    }

    @Test
    void AC4_테이블_이름의_인용_부호는_뺀다() {
        List<RouteStep> steps =
                steps(
                        "return postRepository.save(new Post(title)).getId();",
                        REPOSITORY,
                        ENTITY.replace("\"posts\"", "\"`order`\""));

        assertThat(steps.getLast().table()).isEqualTo(new EntityTable("order"));
    }

    @Test
    void AC4_직접_쓴_쿼리와_default_메서드는_엔티티를_단정하지_않는다() {
        String call = "return postRepository.findByTitle(title).get(0).getId();";
        String declared = "    List<Post> findByTitle(String title);";
        for (String repository :
                List.of(
                        REPOSITORY.replace(
                                declared, "    @Query(\"select c from Comment c\")\n" + declared),
                        REPOSITORY.replace(
                                declared,
                                "    default List<Post> findByTitle(String t) {\n"
                                        + "        return List.of();\n"
                                        + "    }"))) {
            assertThat(ids(steps(call, repository, ENTITY))).containsExactly(1L, 2L, 3L);
        }
    }

    @Test
    void AC4_Spring_Data_상속이_확인되지_않으면_서비스에서_멈춘다() {
        String call = "return postRepository.save(new Post(title)).getId();";
        for (String repository :
                List.of(
                        // 같은 이름의 자기 인터페이스
                        REPOSITORY.replace(
                                "import org.springframework.data.jpa.repository.JpaRepository;\n",
                                ""),
                        REPOSITORY.replace(" extends JpaRepository<Post, Long>", ""),
                        REPOSITORY.replace(
                                "import org.springframework", "// import org.springframework"))) {
            assertThat(ids(steps(call, repository, ENTITY))).containsExactly(1L, 2L);
        }
    }

    @Test
    void AC4_리포지토리가_아닌_이름의_save는_잇지_않는다() {
        assertThat(ids(steps("return storage.save(title);", REPOSITORY, ENTITY)))
                .containsExactly(1L, 2L);
        assertThat(ids(steps("return postRepository.saveAnd(title);", REPOSITORY, ENTITY)))
                .containsExactly(1L, 2L);
    }

    @Test
    void AC4_엔티티가_아닌_도메인_클래스는_단계로_넣지_않는다() {
        assertThat(
                        ids(
                                steps(
                                        "return postRepository.save(new Post(title)).getId();",
                                        REPOSITORY,
                                        ENTITY.replace("@Entity\n", ""))))
                .containsExactly(1L, 2L, 3L);
    }

    @Test
    void AC4_같은_이름의_변수가_다른_타입이면_리포지토리로_잇지_않는다() {
        List<RouteStep> steps =
                steps(
                        """
                        AuditLog log = new AuditLog();
                                log.save(title);
                                return 1L;
                            }

                            void other(PostRepository log) {\
                        """,
                        REPOSITORY,
                        ENTITY);
        assertThat(ids(steps)).containsExactly(1L, 2L);
    }

    @Test
    void AC4_쓰는_요청은_먼저_조회한_엔티티보다_저장하는_엔티티로_잇는다() {
        List<AnalysisFile> files = new ArrayList<>();
        files.add(file(1, "post/PostController.java", "controller", CONTROLLER));
        files.add(
                file(
                        2,
                        "post/PostService.java",
                        "service",
                        service(
                                        "Author a = authorRepository.findById(1L).get();\n"
                                            + "        return postRepository.save(new Post(title,"
                                            + " a)).getId();")
                                .replace(
                                        "private final PostRepository postRepository;",
                                        "private final PostRepository postRepository;\n"
                                                + "    private final AuthorRepository"
                                                + " authorRepository;")));
        files.add(file(3, "post/PostRepository.java", "mapper", REPOSITORY));
        files.add(file(4, "post/Post.java", "domain", ENTITY));
        files.add(
                file(
                        5,
                        "post/AuthorRepository.java",
                        "mapper",
                        REPOSITORY.replace("Post", "Author")));
        assertThat(ids(StaticRouteBuilderTest.build(files).getFirst().steps()))
                .containsExactly(1L, 2L, 3L, 4L);

        // 조회 요청은 처음 부른 것을 그대로 잇는다
        AnalysisFile controller = files.getFirst();
        controller.setContent(controller.getContent().replace("@PostMapping", "@GetMapping"));
        assertThat(ids(StaticRouteBuilderTest.build(files).getFirst().steps()))
                .startsWith(1L, 2L, 5L);
    }

    @Test
    void AC4_선별_밖_엔티티는_비주인에게_그_단계만_빼고_준다() {
        List<RouteStep> steps =
                steps("return postRepository.save(new Post(title)).getId();", REPOSITORY, ENTITY);
        assertThat(ids(RouteStep.withoutHiddenTail(steps, java.util.Set.of(1L, 2L, 3L))))
                .containsExactly(1L, 2L, 3L);
        assertThat(RouteStep.withoutHiddenTail(steps, java.util.Set.of(1L, 2L, 3L, 4L)))
                .isEqualTo(steps);
        // 확장 단계가 아닌 곳이 선별 밖이면 그대로 두고, 부르는 쪽이 경로를 숨긴다
        assertThat(ids(RouteStep.withoutHiddenTail(steps, java.util.Set.of(1L, 2L))))
                .containsExactly(1L, 2L, 3L);
    }
}
