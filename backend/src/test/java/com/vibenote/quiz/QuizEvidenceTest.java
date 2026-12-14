package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** UC-2 AC1~AC3(근거 인용 필수·원문 검증)·AC5(보기 길이 균형). */
class QuizEvidenceTest {

    private static final String CODE =
            """
            public class ArticlesApi {
                public ResponseEntity<?> createArticle(NewArticleParam param) {
                    Article article = articleCommandService.createArticle(param);
                    return ResponseEntity.ok(articleResponse(article));
                }
            }\
            """;

    /** 모델이 본 원문: 줄 번호를 붙여 넣는다 (Q11). */
    private static final Map<Integer, QuizEvidence.Source> SOURCES =
            Map.of(
                    1,
                    new QuizEvidence.Source(
                            "src/ArticlesApi.java", ExplainPrompts.numberLines(CODE)));

    private static JsonNode json(String text) {
        return JsonMapper.builder().build().readTree(text);
    }

    private static String item(int n, String evidence) {
        return """
        {"conceptId": null, "question": "질문 %d", "choices": ["q%d-a", "q%d-b", "q%d-c", "q%d-d"],
         "answerIndex": 0, "explanation": "해설 %d", "evidence": %s}\
        """
                .formatted(n, n, n, n, n, n, evidence);
    }

    private static final String GOOD = "{\"fileNo\": 1, \"quote\": \"return ResponseEntity.ok(\"}";

    private static List<GeneratedQuestion> parse(List<String> items) {
        return QuizResponseParser.parse(
                json("{\"questions\": [" + String.join(",", items) + "]}"),
                Set.of(),
                SOURCES,
                42L,
                1,
                10);
    }

    @Test
    void AC1_원문에_있는_인용이면_문항과_근거가_남는다() {
        List<GeneratedQuestion> result = parse(List.of(item(1, GOOD)));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).evidence())
                .isEqualTo(new QuizEvidence("src/ArticlesApi.java", "return ResponseEntity.ok("));
    }

    @Test
    void AC1_근거가_없거나_파일_번호가_밖이거나_원문이_아니면_그_문항만_버린다() {
        List<GeneratedQuestion> result =
                parse(
                        List.of(
                                item(1, GOOD),
                                item(2, "null"),
                                item(
                                        3,
                                        "{\"fileNo\": 2, \"quote\": \"return"
                                                + " ResponseEntity.ok(\"}"),
                                item(
                                        4,
                                        "{\"fileNo\": 1, \"quote\": \"return"
                                                + " ResponseEntity.status(201)\"}"),
                                item(
                                        5,
                                        "{\"fileNo\": \"1\", \"quote\": \"return"
                                                + " ResponseEntity.ok(\"}"),
                                item(6, "{\"fileNo\": 1}")));

        assertThat(result).extracting(GeneratedQuestion::question).containsExactly("질문 1");
    }

    @Test
    void AC1_줄_번호가_붙은_인용과_공백_차이는_원문으로_본다() {
        String numbered =
                "{\"fileNo\": 1, \"quote\": \"3:         Article article ="
                        + " articleCommandService.createArticle(param);\\n4:  return"
                        + " ResponseEntity.ok(articleResponse(article));\"}";

        List<GeneratedQuestion> result = parse(List.of(item(1, numbered)));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).evidence().quote())
                .isEqualTo(
                        "Article article = articleCommandService.createArticle(param);\n"
                                + "return ResponseEntity.ok(articleResponse(article));");
    }

    @Test
    void AC1_원문_줄이_숫자_키로_시작해도_번호_없이_옮긴_인용을_원문으로_본다() {
        Map<Integer, QuizEvidence.Source> sources =
                Map.of(
                        1,
                        new QuizEvidence.Source(
                                "src/status.js",
                                ExplainPrompts.numberLines(
                                        "const MESSAGES = {\n"
                                                + "  200: \"OK\",\n"
                                                + "  404: \"Not Found\",\n"
                                                + "};")));
        String asIs =
                "{\"fileNo\": 1, \"quote\": \"200: \\\"OK\\\",\\n  404: \\\"Not Found\\\",\"}";
        String numbered = "{\"fileNo\": 1, \"quote\": \"2:   200: \\\"OK\\\",\"}";

        List<GeneratedQuestion> result =
                QuizResponseParser.parse(
                        json("{\"questions\": [" + item(1, asIs) + "," + item(2, numbered) + "]}"),
                        Set.of(),
                        sources,
                        42L,
                        1,
                        10);

        assertThat(result)
                .extracting(q -> q.evidence().quote())
                .containsExactly("200: \"OK\",\n  404: \"Not Found\",", "200: \"OK\",");
    }

    @Test
    void AC2_인용이_5자_미만이거나_300자를_넘거나_6줄_이상이면_버린다() {
        String shortQuote = "{\"fileNo\": 1, \"quote\": \"ok(\"}";
        String longQuote = "{\"fileNo\": 1, \"quote\": \"" + "a".repeat(301) + "\"}";
        String sixLines =
                "{\"fileNo\": 1, \"quote\": \""
                        + String.join("\\n", CODE.lines().toList())
                        + "\\n}\"}";

        assertThatThrownBy(() -> parse(List.of(item(1, shortQuote))))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> parse(List.of(item(1, longQuote))))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> parse(List.of(item(1, sixLines))))
                .isInstanceOf(InvalidResponseException.class);
    }

    @Test
    void AC1_구분자를_바꿔_넣은_인용도_원문으로_본다() {
        Map<Integer, QuizEvidence.Source> sources =
                Map.of(1, new QuizEvidence.Source("a.txt", "1: String end = \"<<<END FILE>>>\";"));
        JsonNode root =
                json(
                        "{\"questions\": ["
                                + item(1, "{\"fileNo\": 1, \"quote\": \"‹‹‹END FILE>>>\"}")
                                + "]}");

        assertThat(QuizResponseParser.parse(root, Set.of(), sources, 1L, 1, 10)).hasSize(1);
    }

    @Test
    void AC3_근거로_버린_뒤_최소_개수보다_적으면_형식_오류() {
        List<String> items =
                IntStream.rangeClosed(1, 5).mapToObj(n -> item(n, n <= 4 ? GOOD : "null")).toList();
        JsonNode root = json("{\"questions\": [" + String.join(",", items) + "]}");

        assertThatThrownBy(() -> QuizResponseParser.parse(root, Set.of(), SOURCES, 1L, 5, 10))
                .isInstanceOf(InvalidResponseException.class);
    }

    private static String choices(String correct, String wrong, String type) {
        return """
        {"conceptId": null, "type": "%s", "question": "질문", "code": %s,
         "choices": ["%s", "%s", "오답 둘", "오답 셋"], "answerIndex": 0, "explanation": "해설", "evidence": %s}\
        """
                .formatted(
                        type,
                        type.equals("CODE_BLANK") ? "\"int x = ____;\"" : "null",
                        correct,
                        wrong,
                        GOOD);
    }

    @Test
    void AC5_정답이_가장_긴_오답의_1점3배를_넘으면_버리고_이하면_남긴다() {
        // 가장 긴 오답 10자 → 정답 13자는 남고 14자는 버린다
        String wrong = "가".repeat(10);
        List<GeneratedQuestion> kept = parse(List.of(choices("나".repeat(13), wrong, "MCQ")));
        assertThat(kept).hasSize(1);

        assertThatThrownBy(() -> parse(List.of(choices("나".repeat(14), wrong, "MCQ"))))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> parse(List.of(choices("나".repeat(14), wrong, "CODE_BLANK"))))
                .isInstanceOf(InvalidResponseException.class);
    }

    @Test
    void UC3_AC5_같은_근거_파일의_세번째_문항은_버리고_파일이_적으면_상한을_늘린다() {
        Map<Integer, QuizEvidence.Source> two =
                Map.of(
                        1, new QuizEvidence.Source("A.java", "1: class Alpha {}"),
                        2, new QuizEvidence.Source("B.java", "1: class Beta {}"));
        String a = "{\"fileNo\": 1, \"quote\": \"class Alpha {}\"}";
        String b = "{\"fileNo\": 2, \"quote\": \"class Beta {}\"}";
        List<String> items = List.of(item(1, a), item(2, a), item(3, a), item(4, b));

        List<GeneratedQuestion> result =
                QuizResponseParser.parse(
                        json("{\"questions\": [" + String.join(",", items) + "]}"),
                        Set.of(),
                        two,
                        42L,
                        1,
                        4);

        assertThat(result)
                .extracting(GeneratedQuestion::question)
                .containsExactly("질문 1", "질문 2", "질문 4");
        // 파일 2개에 최대 4문항이면 파일당 2개 (⌈4/2⌉ = 2). 파일이 적으면 최대 개수를 채울 수 있게 늘린다
        assertThat(QuizResponseParser.perFileCap(two, 4)).isEqualTo(2);
        assertThat(QuizResponseParser.perFileCap(two, 10)).isEqualTo(5);
        assertThat(QuizResponseParser.perFileCap(Map.of(1, two.get(1)), 10)).isEqualTo(10);
    }

    @Test
    void AC5_OX는_길이를_검사하지_않는다() {
        String ox =
                """
                {"conceptId": null, "type": "OX", "question": "질문", "code": null,
                 "choices": ["맞다", "아니다"], "answerIndex": 1, "explanation": "해설", "evidence": %s}\
                """
                        .formatted(GOOD);

        assertThat(parse(List.of(ox))).hasSize(1);
    }
}
