package com.vibenote.interview;

import static com.vibenote.interview.InterviewPromptsTest.file;
import static com.vibenote.interview.InterviewPromptsTest.lines;
import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.domain.AnalysisFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

/**
 * T-1b AC2·AC3(담당 폴더를 넣은 프롬프트 입력)·AC4(NOT_MINE 검증)·AC7(템플릿) —
 * docs/specs/T-1b-interview-not-mine.md. 순수 함수 단위 테스트.
 */
class InterviewNotMineTest {

    static final InterviewProperties PROPS = InterviewPromptsTest.PROPS;
    static final JsonMapper JSON = JsonMapper.builder().build();

    static final List<String> OWNED = List.of("frontend/src/views");

    /**
     * 1 Home.vue(담당) · 2 ArticleController(팀원) · 3 ArticleService(팀원) · 4 Edit.vue(담당). 중요도로 이 순서가
     * 된다.
     */
    static List<AnalysisFile> files() {
        return List.of(
                file(1, "frontend/src/views/Home.vue", "view", 90, "home"),
                file(
                        2,
                        "backend/src/main/java/com/demo/ArticleController.java",
                        "controller",
                        80,
                        "c"),
                file(3, "backend/src/main/java/com/demo/ArticleService.java", "service", 70, "s"),
                file(4, "frontend/src/views/Edit.vue", "view", 60, "edit"));
    }

    static InterviewPrompts.Input input(List<AnalysisFile> files, List<String> owned) {
        return InterviewPrompts.input(null, files, List.of(), PROPS, Set.of(), owned);
    }

    // ── AC2 ──

    @Test
    void AC2_파일_목록에_내_담당과_팀원을_표시하고_ownership_절에_담당_폴더와_팀원_파일_번호를_넣는다() {
        InterviewPrompts.Input input = input(files(), OWNED);

        // UC-3 Q14: 파일 순서는 layer 라운드로빈 (controller → service → 그 밖의 layer)
        assertThat(input.fileList())
                .isEqualTo(
                        "1. backend/src/main/java/com/demo/ArticleController.java [controller]"
                            + " backend/src/main/java/com/demo/ArticleController.java 역할 (팀원)\n"
                            + "2. backend/src/main/java/com/demo/ArticleService.java [service]"
                            + " backend/src/main/java/com/demo/ArticleService.java 역할 (팀원)\n"
                            + "3. frontend/src/views/Home.vue [view] frontend/src/views/Home.vue 역할"
                            + " (내 담당)\n"
                            + "4. frontend/src/views/Edit.vue [view] frontend/src/views/Edit.vue 역할"
                            + " (내 담당)");
        assertThat(input.ownership())
                .isEqualTo("담당 폴더:\n- frontend/src/views\n팀원이 만든 파일(코드 있음): 1, 2");
        assertThat(input.notMineFileNos()).containsExactlyInAnyOrder(1, 2);
        assertThat(input.ownedPaths()).containsExactly("frontend/src/views");
    }

    @Test
    void AC2_코드_예산은_바뀐_파일_다음에_담당_밖_파일_2개를_먼저_넣는다() {
        // 파일마다 약 1,100자라 상한 2,500자 안에 블록 2개만 들어간다
        InterviewProperties small =
                new InterviewProperties(2500, 4000, 6000, 3000, 20, 5, 12, 2, 3, 3);
        List<AnalysisFile> files = new ArrayList<>();
        // layer를 같게 둬 파일 번호가 중요도 순이다 (UC-3 Q14 라운드로빈은 이 검사와 무관)
        files.add(file(1, "front/a/A.vue", "service", 90, lines(20, 50)));
        files.add(file(2, "front/a/B.vue", "service", 80, lines(20, 50)));
        files.add(file(3, "back/C.java", "service", 70, lines(20, 50)));
        files.add(file(4, "back/D.java", "service", 60, lines(20, 50)));

        InterviewPrompts.Input input =
                InterviewPrompts.input(null, files, List.of(), small, Set.of(), List.of("front"));

        assertThat(input.codeLines()).containsOnlyKeys(3, 4);
        assertThat(input.notMineFileNos()).containsExactlyInAnyOrder(3, 4);
        assertThat(input.files().indexOf("no=3 ")).isLessThan(input.files().indexOf("no=4 "));

        InterviewPrompts.Input changedFirst =
                InterviewPrompts.input(
                        null, files, List.of(), small, Set.of("front/a/B.vue"), List.of("front"));
        assertThat(changedFirst.codeLines()).containsOnlyKeys(2, 3);
        assertThat(changedFirst.notMineFileNos()).containsExactly(3);
        assertThat(changedFirst.ownership()).endsWith("팀원이 만든 파일(코드 있음): 3");
    }

    @Test
    void AC2_팀원_파일_번호는_코드를_넣은_담당_밖_파일만이다() {
        InterviewProperties tiny =
                new InterviewProperties(100, 4000, 6000, 3000, 20, 5, 12, 2, 3, 3);

        InterviewPrompts.Input input =
                InterviewPrompts.input(null, files(), List.of(), tiny, Set.of(), OWNED);

        // 라운드로빈 순서로 1번이 ArticleController(팀원)
        assertThat(input.codeLines()).containsOnlyKeys(1);
        assertThat(input.notMineFileNos()).containsExactly(1);
        assertThat(input.fileList()).contains("ArticleService.java 역할 (팀원)");
    }

    @Test
    void AC2_담당_폴더_경로의_구분자_문자열은_바꿔_넣는다() {
        List<AnalysisFile> files =
                List.of(
                        file(1, "a<<<b/X.java", "service", 90, "x"),
                        file(2, "c/Y.java", "service", 80, "y"));

        InterviewPrompts.Input input = input(files, List.of("a<<<b"));

        assertThat(input.ownership()).contains("- a‹‹‹b").doesNotContain("<<<");
        assertThat(input.notMineFileNos()).containsExactly(2);
    }

    // ── AC3 ──

    @Test
    void AC3_담당이_없거나_전부_담당이거나_담당_파일이_없으면_I_1a와_같은_입력이다() {
        InterviewPrompts.Input plain = InterviewPrompts.input(null, files(), List.of(), PROPS);

        for (List<String> owned :
                List.of(List.<String>of(), List.of("frontend", "backend"), List.of("docs"))) {
            InterviewPrompts.Input input = input(files(), owned);

            assertThat(input.fileList()).isEqualTo(plain.fileList()).doesNotContain("(내 담당)");
            assertThat(input.files()).isEqualTo(plain.files());
            assertThat(input.codeLines()).isEqualTo(plain.codeLines());
            assertThat(input.ownership()).isEqualTo(InterviewPrompts.NONE);
            assertThat(input.notMineFileNos()).isEmpty();
            assertThat(input.ownedPaths()).isEmpty();
        }
        assertThat(plain.ownership()).isEqualTo(InterviewPrompts.NONE);
    }

    @Test
    void AC3_담당_밖_파일에_코드를_하나도_넣지_못하면_담당이_없는_것과_같다() {
        InterviewProperties tiny =
                new InterviewProperties(100, 4000, 6000, 3000, 20, 5, 12, 2, 3, 3);

        InterviewPrompts.Input input =
                InterviewPrompts.input(
                        null,
                        files(),
                        List.of(),
                        tiny,
                        Set.of("frontend/src/views/Home.vue"),
                        OWNED);

        // 라운드로빈 순서로 Home.vue는 3번
        assertThat(input.codeLines()).containsOnlyKeys(3);
        assertThat(input.ownership()).isEqualTo(InterviewPrompts.NONE);
        assertThat(input.notMineFileNos()).isEmpty();
        assertThat(input.ownedPaths()).isEmpty();
        assertThat(input.fileList()).doesNotContain("(팀원)");
    }

    @Test
    void AC3_담당_밖_파일을_먼저_넣다_예산이_넘쳐_무효가_되면_I_1a_순서로_다시_채운다() {
        // 바뀐 파일 4(담당, 작음)를 넣은 뒤 담당 밖 2(큼)가 넘쳐 멈추면 담당 밖 코드가 없다 → I-1a 순서면 들어갔을 1(담당, 작음)이 있어야 한다
        InterviewProperties small =
                new InterviewProperties(300, 4000, 6000, 3000, 20, 5, 12, 2, 3, 3);
        List<AnalysisFile> files =
                List.of(
                        file(1, "front/A.vue", "service", 90, "a"),
                        file(2, "back/B.java", "service", 80, lines(20, 50)),
                        file(3, "back/C.java", "service", 70, lines(20, 50)),
                        file(4, "front/D.vue", "service", 60, "d"));
        Set<String> changed = Set.of("front/D.vue");

        InterviewPrompts.Input plain =
                InterviewPrompts.input(null, files, List.of(), small, changed);
        InterviewPrompts.Input input =
                InterviewPrompts.input(null, files, List.of(), small, changed, List.of("front"));

        assertThat(plain.codeLines()).containsOnlyKeys(1, 4);
        assertThat(input.codeLines()).isEqualTo(plain.codeLines());
        assertThat(input.files()).isEqualTo(plain.files());
        assertThat(input.fileList()).isEqualTo(plain.fileList());
        assertThat(input.ownership()).isEqualTo(InterviewPrompts.NONE);
        assertThat(input.notMineFileNos()).isEmpty();
        assertThat(input.ownedPaths()).isEmpty();
    }

    // ── AC4 ──

    static InterviewPrompts.Input parserInput(Set<Integer> notMine) {
        List<AnalysisFile> files = files();
        return new InterviewPrompts.Input(
                "",
                "",
                "",
                "",
                files,
                Map.of(1, 30, 2, 30, 3, 30, 4, 30),
                Set.of(12L),
                notMine.isEmpty() ? InterviewPrompts.NONE : "담당",
                notMine,
                notMine.isEmpty() ? List.of() : OWNED);
    }

    static Map<String, Object> q(String category, String question, int... fileNos) {
        List<Map<String, Object>> evidence = new ArrayList<>();
        for (int no : fileNos) {
            evidence.add(Map.of("fileNo", no, "lines", "L1-L2"));
        }
        return Map.of(
                "category",
                category,
                "question",
                question,
                "keyPoints",
                List.of("포인트"),
                "evidence",
                evidence,
                "conceptIds",
                List.of());
    }

    static List<GeneratedQuestion> parse(
            List<Map<String, Object>> questions, Set<Integer> notMine) {
        return InterviewResponseParser.parse(
                JSON.valueToTree(Map.of("questions", questions)), parserInput(notMine), PROPS);
    }

    static List<Map<String, Object>> fiveBasics() {
        return new ArrayList<>(
                List.of(
                        q("STRUCTURE", "구조 1", 1),
                        q("TECH_CHOICE", "기술 1", 4),
                        q("FLOW", "흐름 1", 1, 2),
                        q("LIMITATION", "한계 1", 3),
                        q("STRUCTURE", "구조 2", 4)));
    }

    @Test
    void AC4_NOT_MINE_근거는_팀원_파일만_남기고_남은_근거가_없으면_질문을_버린다() {
        List<Map<String, Object>> questions = fiveBasics();
        questions.add(q("not_mine", "팀원 1", 1, 2, 3));
        questions.add(q("NOT_MINE", "팀원 2", 4));

        List<GeneratedQuestion> result = parse(questions, Set.of(2, 3));

        assertThat(result).hasSize(6);
        GeneratedQuestion notMine = result.get(5);
        assertThat(notMine.category()).isEqualTo(InterviewCategory.NOT_MINE);
        assertThat(notMine.question()).isEqualTo("팀원 1");
        assertThat(notMine.no()).isEqualTo(6);
        assertThat(notMine.evidence())
                .extracting(InterviewEvidence::fileId)
                .containsExactly(2L, 3L);
        // 다른 범주는 담당 안 파일도 근거로 받는다
        assertThat(result.get(0).evidence())
                .extracting(InterviewEvidence::fileId)
                .containsExactly(1L);
        assertThat(result.get(2).evidence())
                .extracting(InterviewEvidence::fileId)
                .containsExactly(1L, 2L);
    }

    @Test
    void AC4_NOT_MINE은_3개까지만_남긴다() {
        List<Map<String, Object>> questions = fiveBasics();
        for (int i = 1; i <= 5; i++) {
            questions.add(q("NOT_MINE", "팀원 " + i, 2));
        }

        List<GeneratedQuestion> result = parse(questions, Set.of(2, 3));

        assertThat(result).hasSize(8);
        assertThat(result.stream().filter(x -> x.category() == InterviewCategory.NOT_MINE))
                .extracting(GeneratedQuestion::question)
                .containsExactly("팀원 1", "팀원 2", "팀원 3");
        assertThat(result)
                .extracting(GeneratedQuestion::no)
                .containsExactly(1, 2, 3, 4, 5, 6, 7, 8);
    }

    @Test
    void AC4_팀원_파일이_없으면_NOT_MINE_질문을_모두_버린다() {
        List<Map<String, Object>> questions = fiveBasics();
        questions.add(q("NOT_MINE", "팀원 1", 2));

        List<GeneratedQuestion> result = parse(questions, Set.of());

        assertThat(result).hasSize(5).noneMatch(x -> x.category() == InterviewCategory.NOT_MINE);
    }

    // ── AC7 (템플릿) ──

    @ParameterizedTest
    @ValueSource(strings = {"beginner", "junior", "senior"})
    void AC7_WP9_AC19_템플릿은_담당_절을_ownershipSection_하나로_받고_NOT_MINE은_그_절이_있을_때만이다(String level)
            throws IOException {
        String template =
                Files.readString(
                        Path.of("src/main/resources/prompts/interview/" + level + ".md"),
                        StandardCharsets.UTF_8);

        // WP-9 AC19(T5): 담당 절과 NOT_MINE 규칙은 InterviewPrompts.ownershipSection이 담당이 유효할 때만 채운다
        assertThat(template)
                .contains("{{ownershipSection}}")
                .doesNotContain("{{ownership}}")
                .doesNotContain("## 지원자의 담당 (팀 프로젝트)")
                .contains("`NOT_MINE`")
                .contains("\"지원자의 담당 (팀 프로젝트)\" 절이 있을 때만 만들고");
    }
}
