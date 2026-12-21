package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.quiz.QuizResponseParser.Drop;
import com.vibenote.quiz.domain.QuestionType;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * AU-1 AC1~AC3·AC11: 실제 응답처럼 일부 문항이 규칙을 어겨도 지킨 문항은 살리고, 버린 이유를 규칙별로 센다. 근거 인용은 공백·생략 표시를 정규화해 원문 줄
 * 순서대로 맞춘다.
 */
class QuizDropStatsTest {

    private static final String CODE =
            """
            package com.example;

            import java.util.List;

            @Service
            public class ArticleService {
                private final ArticleMapper mapper;

                public Article create(NewArticle param) {
                    Article article = Article.of(param);
                    mapper.insert(article);
                    return article;
                }
            }\
            """;

    private static final Map<Integer, QuizEvidence.Source> SOURCES =
            Map.of(
                    1,
                            new QuizEvidence.Source(
                                    "src/ArticleService.java", ExplainPrompts.numberLines(CODE)),
                    2,
                            new QuizEvidence.Source(
                                    "src/B.java", ExplainPrompts.numberLines("class Beta {}")),
                    3,
                            new QuizEvidence.Source(
                                    "src/C.java", ExplainPrompts.numberLines("class Gamma {}")));

    private static JsonNode json(String text) {
        return JsonMapper.builder().build().readTree(text);
    }

    private static String evidence(int fileNo, String quote) {
        return "{\"fileNo\": %d, \"quote\": %s}"
                .formatted(fileNo, JsonMapper.builder().build().writeValueAsString(quote));
    }

    private static String item(int n, String evidence, String correct) {
        return """
        {"conceptId": null, "question": "질문 %d", "choices": [%s, "오답 하나", "오답 둘", "오답 셋"],
         "answerIndex": 0, "explanation": "해설 %d", "evidence": %s}\
        """
                .formatted(
                        n, JsonMapper.builder().build().writeValueAsString(correct), n, evidence);
    }

    private static String item(int n, String evidence) {
        return item(n, evidence, "정답 " + n);
    }

    private static QuizResponseParser.Parsed parseAll(List<String> items, int max) {
        return QuizResponseParser.parseAll(
                json("{\"questions\": [" + String.join(",", items) + "]}"),
                Set.of(),
                SOURCES,
                42L,
                max);
    }

    @Test
    void AC1_규칙을_어긴_문항만_버리고_남은_문항은_살리며_이유를_규칙별로_센다() {
        String a = evidence(1, "mapper.insert(article);");
        List<String> items =
                List.of(
                        item(1, a),
                        item(2, evidence(2, "class Beta {}")),
                        item(3, evidence(1, "Article article = Article.of(param);")),
                        item(4, evidence(1, "return article;")), // 1번 파일 세 번째 → PER_FILE
                        item(5, evidence(1, "mapper.delete(article);")), // 지어낸 인용 → EVIDENCE
                        "{\"question\": \"q\"}", // 형식 → FORMAT
                        item(7, evidence(3, "class Gamma {}")));

        // 파일 3개·최대 5문항이면 파일당 2문항 (⌈5/3⌉ = 2)
        QuizResponseParser.Parsed parsed = parseAll(items, 5);

        assertThat(parsed.questions())
                .extracting(GeneratedQuestion::question)
                .containsExactly("질문 1", "질문 2", "질문 3", "질문 7");
        assertThat(parsed.dropped())
                .containsEntry(Drop.PER_FILE, 1)
                .containsEntry(Drop.EVIDENCE, 1)
                .containsEntry(Drop.FORMAT, 1);
        assertThat(parsed.summary())
                .contains("PER_FILE=1")
                .contains("EVIDENCE=1")
                .contains("FORMAT=1");
    }

    @Test
    void AC2_공백_줄바꿈_들여쓰기가_다르거나_생략_표시로_줄인_인용은_원문_줄_순서대로_있으면_통과한다() {
        List<String> quotes =
                List.of(
                        "Article article   =   Article.of(param);\n\n    mapper.insert(article);",
                        "public Article create(NewArticle param) {\n    ...\n    return article;",
                        "public Article create(NewArticle param) { … return article;",
                        "@Service\n// ...\npublic class ArticleService {",
                        "10:         Article article = Article.of(param);\n"
                                + "12:         return article;");
        for (String quote : quotes) {
            QuizResponseParser.Parsed parsed = parseAll(List.of(item(1, evidence(1, quote))), 10);
            assertThat(parsed.questions()).as(quote).hasSize(1);
        }
    }

    @Test
    void AC2_조각이_원문에_없거나_순서가_뒤바뀌면_버린다() {
        List<String> quotes =
                List.of(
                        "return article;\n...\npublic Article create(NewArticle param) {",
                        "public Article create(NewArticle param) {\n...\nmapper.update(article);",
                        "...\n...");
        for (String quote : quotes) {
            QuizResponseParser.Parsed parsed = parseAll(List.of(item(1, evidence(1, quote))), 10);
            assertThat(parsed.questions()).as(quote).isEmpty();
            assertThat(parsed.dropped()).as(quote).containsEntry(Drop.EVIDENCE, 1);
        }
    }

    @Test
    void AC3_정답이_가장_긴_오답의_1점3배를_넘어도_버리지_않고_경고로_센다() {
        String longCorrect = "정답이 다른 보기보다 훨씬 길고 자세하게 쓰인 문장";
        QuizResponseParser.Parsed parsed =
                parseAll(List.of(item(1, evidence(2, "class Beta {}"), longCorrect)), 10);

        assertThat(parsed.questions()).hasSize(1);
        assertThat(parsed.lengthWarnings()).isEqualTo(1);
        assertThat(parsed.dropped()).isEmpty();
        // #559: 1.3배 경고와 별개로 정답이 홀로 가장 긴 보기인 문항도 센다
        assertThat(parsed.longestAnswers()).isEqualTo(1);
        assertThat(parsed.summary()).contains("가장 긴 보기가 정답 1");
    }

    @Test
    void 이슈559_정답과_같거나_더_긴_오답이_있으면_가장_긴_보기로_세지_않는다() {
        GeneratedQuestion tie =
                new GeneratedQuestion(
                        null,
                        "질문",
                        List.of("가나다", "라마바", "사", "아"),
                        0,
                        "해설",
                        QuestionType.MCQ,
                        null,
                        null);
        GeneratedQuestion longest =
                new GeneratedQuestion(
                        null,
                        "질문",
                        List.of("가나다라", "라마바", "사", "아"),
                        0,
                        "해설",
                        QuestionType.MCQ,
                        null,
                        null);
        GeneratedQuestion ox =
                new GeneratedQuestion(
                        null,
                        "질문",
                        QuizResponseParser.OX_CHOICES,
                        1,
                        "해설",
                        QuestionType.OX,
                        null,
                        null);
        assertThat(QuizResponseParser.longestOnly(tie)).isFalse();
        assertThat(QuizResponseParser.longestOnly(longest)).isTrue();
        assertThat(QuizResponseParser.longestOnly(ox)).isFalse();
    }

    @Test
    void AC11_정답이_코드_이름_하나뿐인_객관식은_이름_맞히기로_버린다() {
        QuizResponseParser.Parsed parsed =
                parseAll(
                        List.of(
                                item(1, evidence(1, "mapper.insert(article);"), "createArticle"),
                                item(2, evidence(2, "class Beta {}"), "mapper.insert()"),
                                item(3, evidence(3, "class Gamma {}"), "@Transactional로 감싼다")),
                        10);

        assertThat(parsed.questions())
                .extracting(GeneratedQuestion::question)
                .containsExactly("질문 3");
        assertThat(parsed.dropped()).containsEntry(Drop.NAME_ONLY, 2);
    }

    @Test
    void AC2_근거_위치도_생략_인용의_첫_조각부터_끝_조각까지다() {
        EvidenceLocator.LineRange range =
                EvidenceLocator.find(
                        CODE, "public Article create(NewArticle param) {\n...\nreturn article;");

        assertThat(range).isEqualTo(new EvidenceLocator.LineRange(9, 12));
    }
}
