package com.vibenote.analysis.concept;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.concept.ExtractedConcept.NewConcept;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.common.Level;
import com.vibenote.concept.domain.Concept;
import java.util.List;
import org.junit.jupiter.api.Test;

/** AU-1 AC9 개념 위치를 카드 대표 토큰(애너테이션)으로 바로잡는다. */
class ConceptAnchorTest {

    private static final String JOB =
            """
            package com.x.job;

            public class CleanupJob {
                private final Repo repo;

                @Scheduled(cron = "0 0 3 * * *")
                public void run() {
                    repo.cleanup();
                }
            }
            """;
    private static final String CONFIG =
            """
            package com.x.config;

            @EnableAsync
            @Configuration
            public class AsyncConfig {
                @Async
                public void send() {}
            }
            """;

    private static AnalysisFile file(long id, String content) {
        AnalysisFile f = new AnalysisFile();
        f.setId(id);
        f.setPath("F" + id + ".java");
        f.setContent(content);
        return f;
    }

    private static Concept concept(long id, String name) {
        Concept c = new Concept();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private static final List<AnalysisFile> FILES = List.of(file(10, JOB), file(11, CONFIG));
    private static final List<Concept> CONCEPTS =
            List.of(
                    concept(1, "@Scheduled 스케줄링"),
                    concept(2, "@Async 비동기 실행"),
                    concept(3, "@ConfigurationProperties 설정 바인딩"),
                    concept(4, "의존성 주입 (DI)"));

    private static ExtractedConcept one(ExtractedConcept item) {
        return ConceptAnchor.realign(List.of(item), CONCEPTS, FILES).get(0);
    }

    @Test
    void AU1_AC9_대표_토큰은_카드_이름의_애너테이션이다() {
        assertThat(ConceptAnchor.tokens("@Scheduled 스케줄링")).containsExactly("@Scheduled");
        assertThat(ConceptAnchor.tokens("@Transactional과 @Async"))
                .containsExactly("@Transactional", "@Async");
        assertThat(ConceptAnchor.tokens("의존성 주입 (DI)")).isEmpty();
    }

    @Test
    void AU1_AC9_줄_범위에_토큰이_있으면_그대로_둔다() {
        ExtractedConcept item = new ExtractedConcept(1L, null, 10L, "L5-L8", "매일 정리");
        assertThat(one(item)).isEqualTo(item);
    }

    @Test
    void AU1_AC9_줄_범위에_토큰이_없으면_같은_파일에서_토큰이_나오는_줄로_옮긴다() {
        assertThat(one(new ExtractedConcept(1L, null, 10L, "L1-L3", "n")))
                .isEqualTo(new ExtractedConcept(1L, null, 10L, "L6", "n"));
    }

    @Test
    void AU1_AC9_같은_파일에_없으면_다른_선별_파일에서_찾고_뒤가_이름_글자인_토큰은_맞히지_않는다() {
        // CONFIG 3줄 @EnableAsync는 @Async가 아니고 6줄 @Async가 맞다
        assertThat(one(new ExtractedConcept(2L, null, 10L, "L6", "n")))
                .isEqualTo(new ExtractedConcept(2L, null, 11L, "L6", "n"));
    }

    @Test
    void AU1_AC9_어디에도_없으면_줄을_비워_AI_등급이_된다() {
        ExtractedConcept moved = one(new ExtractedConcept(3L, null, 11L, "L4", "n"));
        assertThat(moved).isEqualTo(new ExtractedConcept(3L, null, 11L, null, "n"));
        assertThat(ConceptLocationGrader.grade(moved.lineHint(), 8).grade())
                .isEqualTo(com.vibenote.analysis.EvidenceGrade.AI);
    }

    @Test
    void AU1_AC9_토큰이_없는_일반_개념과_새_초안도_규칙대로다() {
        ExtractedConcept general = new ExtractedConcept(4L, null, 10L, "L1", "n");
        assertThat(one(general)).isEqualTo(general);
        NewConcept draft = new NewConcept("@Async 이벤트", "Spring", Level.JUNIOR, "s", "b");
        assertThat(one(new ExtractedConcept(null, draft, 10L, null, "n")))
                .isEqualTo(new ExtractedConcept(null, draft, 11L, "L6", "n"));
    }

    @Test
    void UX7_B1_Java_문법_카드가_JS_파일에_붙으면_그_연결을_버리고_Java_파일이면_둔다() {
        Concept record = concept(40, "record");
        record.setCategory("java");
        Concept spring = concept(41, "빈 등록");
        spring.setCategory("spring");
        AnalysisFile client = new AnalysisFile();
        client.setId(20L);
        client.setPath("frontend/src/api/client.js");
        client.setContent("export const http = axios.create({})\n");
        AnalysisFile dto = file(21, "public record UserDto(String name) {}\n");
        List<ExtractedConcept> out =
                ConceptAnchor.realign(
                        List.of(
                                new ExtractedConcept(40L, null, 20L, "L1", "axios"),
                                new ExtractedConcept(40L, null, 21L, "L1", "DTO"),
                                new ExtractedConcept(41L, null, 20L, "L1", "분류가 언어가 아니면 그대로")),
                        List.of(record, spring),
                        List.of(client, dto));

        assertThat(out)
                .extracting(ExtractedConcept::fileId, ExtractedConcept::conceptId)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(21L, 40L),
                        org.assertj.core.groups.Tuple.tuple(20L, 41L));
    }

    @Test
    void UX7_B1_JS_초안_카드가_Java_파일에_붙어도_버린다() {
        AnalysisFile svc = file(22, "class A {}\n");
        List<ExtractedConcept> out =
                ConceptAnchor.realign(
                        List.of(
                                new ExtractedConcept(
                                        null,
                                        new NewConcept(
                                                "Promise", "javascript", Level.JUNIOR, "s", "b"),
                                        22L,
                                        "L1",
                                        null)),
                        List.of(),
                        List.of(svc));
        assertThat(out).isEmpty();
    }
}
