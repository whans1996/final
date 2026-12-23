package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.analysis.qa.CodeChunk;
import com.vibenote.analysis.qa.QaFile;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** FR-1e AC53·AC55 응답 검증 (LLM 없이). 흐름 전체는 {@link InterviewFeedbackGeneratorTest}. */
class InterviewMatchServiceTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static JsonNode json(String s) {
        return JSON.readTree(s);
    }

    @Test
    void AC53_주장은_최대_5개_같은_주장과_빈_주장은_뺀다() {
        StringBuilder many = new StringBuilder("{\"claims\":[");
        for (int i = 1; i <= 7; i++) {
            many.append(i == 1 ? "" : ",")
                    .append("{\"text\":\"주장 ")
                    .append(i == 2 ? 1 : i)
                    .append("\",\"query\":\"q\"}");
        }
        many.append(",{\"text\":\" \",\"query\":\"q\"}]}");

        List<InterviewMatchService.Claim> claims =
                InterviewMatchService.parseClaims(json(many.toString()));

        assertThat(claims)
                .extracting(InterviewMatchService.Claim::text)
                .containsExactly("주장 1", "주장 3", "주장 4", "주장 5", "주장 6");
        assertThatThrownBy(() -> InterviewMatchService.parseClaims(json("{\"claims\":{}}")))
                .isInstanceOf(InvalidResponseException.class);
    }

    @Test
    void AC53_주장마다_조각을_2개까지_찾는다() {
        QaFile a =
                new QaFile(1, "src/TodoService.java", true, "class TodoService { void save() {} }");
        QaFile b =
                new QaFile(
                        2, "src/UserService.java", true, "class UserService { void login() {} }");

        List<List<CodeChunk>> found =
                InterviewMatchService.search(
                        List.of(
                                new InterviewMatchService.Claim("할 일을 저장", "TodoService save"),
                                new InterviewMatchService.Claim("결제", "PaymentGateway")),
                        List.of(a, b));

        assertThat(found.get(0)).extracting(CodeChunk::fileId).first().isEqualTo(1L);
        assertThat(found.get(0)).hasSizeLessThanOrEqualTo(2);
        assertThat(found.get(1)).isEmpty();
        assertThat(InterviewMatchService.claimsBlock(List.of(), List.of())).isEqualTo("(뽑은 주장 없음)");
    }

    @Test
    void AC55_SUPPORTED는_그_주장의_조각_안_줄일_때만_근거가_남는다() {
        List<InterviewMatchService.Claim> claims =
                List.of(
                        new InterviewMatchService.Claim("하나", "q"),
                        new InterviewMatchService.Claim("둘", "q"),
                        new InterviewMatchService.Claim("셋", "q"));
        CodeChunk one = new CodeChunk(10, "A.java", 1, 60, "x");
        CodeChunk two = new CodeChunk(20, "B.java", 51, 110, "y");
        String body =
                "{\"verdicts\":["
                    + "{\"claim\":1,\"verdict\":\"SUPPORTED\",\"fileId\":10,\"startLine\":5,\"endLine\":9,\"reason\":\"r\"},"
                        // 다른 주장의 조각을 가리키면 밖이다
                        + "{\"claim\":2,\"verdict\":\"SUPPORTED\",\"fileId\":10,\"startLine\":5,\"endLine\":9,\"reason\":\"r\"},"
                        + "{\"claim\":3,\"verdict\":\"SUPPORTED\",\"fileId\":null,\"startLine\":null,\"endLine\":null,\"reason\":\"r\"},"
                        + "{\"claim\":9,\"verdict\":\"SUPPORTED\",\"fileId\":10,\"startLine\":5,\"endLine\":9,\"reason\":\"r\"}],"
                        + "\"why\":{\"score\":5,\"tip\":\"t\"},\"tradeoff\":{\"score\":5,\"tip\":\"t\"},"
                        + "\"followUp\":{\"question\":\"q\",\"fileId\":20,\"startLine\":100,\"endLine\":110},"
                        + "\"consistency\":\"NONE\"}";

        InterviewMatch match =
                InterviewMatchService.parseMatch(
                        json(body),
                        claims,
                        List.of(List.of(one), List.of(two), List.of()),
                        AnswerSource.TEXT,
                        null);

        assertThat(match.claims())
                .extracting(AnswerClaim::verdict)
                .containsExactly(
                        ClaimVerdict.SUPPORTED, ClaimVerdict.NOT_FOUND, ClaimVerdict.NOT_FOUND);
        assertThat(match.claims().get(0).evidence())
                .isEqualTo(new InterviewEvidence(10, "A.java", 5, 9));
        assertThat(match.followUpEvidence())
                .isEqualTo(new InterviewEvidence(20, "B.java", 100, 110));
        assertThat(match.rubric().evidence()).isEqualTo(3.3);
    }

    @Test
    void UX17_AC19_까닭을_말하지_않았거나_주장이_모두_틀리면_왜_점수는_2를_넘지_않는다() {
        assertThat(why("null", "SUPPORTED", 4)).isEqualTo(2);
        assertThat(why("\" \"", "SUPPORTED", 1)).isEqualTo(1);
        assertThat(why("\"팔리면 안 되기 때문에\"", "SUPPORTED", 4)).isEqualTo(4);
        assertThat(why("\"잠기기 때문에\"", "CONTRADICTED", 4)).isEqualTo(2);
    }

    @Test
    void UX17_AC19_트레이드오프_점수는_다른_방법과_고르지_않은_이유를_말했는지로_구간이_정해진다() {
        assertThat(tradeoff("null", "null", 3)).isEqualTo(1);
        assertThat(tradeoff("\"컨트롤러\"", "null", 3)).isEqualTo(3);
        assertThat(tradeoff("\"컨트롤러\"", "\"먼저 나가서\"", 3)).isEqualTo(4);
        assertThat(tradeoff("\"컨트롤러\"", "\"먼저 나가서\"", 5)).isEqualTo(5);
    }

    private static int tradeoff(String otherWay, String whyNot, int score) {
        String body =
                """
                {"verdicts":[],"why":{"score":1,"tip":"t"},
                 "tradeoff":{"otherWay":%s,"whyNot":%s,"score":%d,"tip":"t"}}
                """
                        .formatted(otherWay, whyNot, score);
        return InterviewMatchService.parseMatch(
                        json(body), List.of(), List.of(), AnswerSource.TEXT, null)
                .rubric()
                .tradeoff();
    }

    private static int why(String quote, String verdict, int score) {
        String body =
                """
                {"verdicts":[{"claim":1,"verdict":"%s","fileId":10,"startLine":5,"endLine":9,"reason":"r"}],
                 "why":{"reasonQuote":%s,"score":%d,"tip":"t"},"tradeoff":{"score":1,"tip":"t"},
                 "followUp":{"question":"q","fileId":null,"startLine":null,"endLine":null},"consistency":"NONE"}
                """
                        .formatted(verdict, quote, score);
        return InterviewMatchService.parseMatch(
                        json(body),
                        List.of(new InterviewMatchService.Claim("하나", "q")),
                        List.of(List.of(new CodeChunk(10, "A.java", 1, 60, "x"))),
                        AnswerSource.TEXT,
                        null)
                .rubric()
                .why();
    }

    @Test
    void AC56_점수가_0_5_정수가_아니거나_판정이_틀리면_형식_오류다() {
        List<InterviewMatchService.Claim> claims =
                List.of(new InterviewMatchService.Claim("하나", "q"));
        String tail =
                ",\"tradeoff\":{\"score\":1,\"tip\":\"t\"},\"followUp\":{\"question\":\"q\",\"fileId\":null,"
                    + "\"startLine\":null,\"endLine\":null},\"consistency\":\"NONE\"}";
        assertThatThrownBy(
                        () ->
                                InterviewMatchService.parseMatch(
                                        json(
                                                "{\"verdicts\":[],\"why\":{\"score\":6,\"tip\":\"t\"}"
                                                        + tail),
                                        claims,
                                        List.of(List.of()),
                                        AnswerSource.TEXT,
                                        null))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(
                        () ->
                                InterviewMatchService.parseMatch(
                                        json(
                                                "{\"verdicts\":[{\"claim\":1,\"verdict\":\"MAYBE\",\"fileId\":null,"
                                                    + "\"startLine\":null,\"endLine\":null,\"reason\":\"r\"}],"
                                                    + "\"why\":{\"score\":1,\"tip\":\"t\"}"
                                                        + tail),
                                        claims,
                                        List.of(List.of()),
                                        AnswerSource.TEXT,
                                        null))
                .isInstanceOf(InvalidResponseException.class);
    }
}
