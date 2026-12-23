package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** I-1b AC3·AC4 — 피드백 응답 검증·정리 (5.3절). */
class InterviewFeedbackParserTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** 핵심 포인트 3개, 관련 카드 7·8. */
    private static final InterviewFeedbackPrompts.Input INPUT =
            new InterviewFeedbackPrompts.Input("q", "p", "c", "e", "a", 3, Set.of(7L, 8L));

    private static JsonNode json(String text) {
        return JSON.readTree(text);
    }

    @Test
    void AC3_포인트_번호는_범위_안만_중복_없이_오름차순이고_빠진_번호는_서버가_계산한다() {
        InterviewFeedbackParser.Parsed p =
                InterviewFeedbackParser.parse(
                        json(
                                """
                                {"coveredPoints":[3,1,1,0,4,"2"],"conceptErrors":[],"missedConceptIds":[],
                                 "advice":"  보완하세요  "}
                                """),
                        INPUT);
        assertThat(p.coveredPoints()).containsExactly(1, 3);
        assertThat(p.missedPoints()).containsExactly(2);
        assertThat(p.advice()).isEqualTo("보완하세요");
        assertThat(p.grade()).isEqualTo(FeedbackGrade.PARTIAL);
    }

    @Test
    void AC3_개념_오류는_빈_바로잡기를_버리고_3개까지_길이를_자르고_집합_밖_카드는_null이다() {
        String quote = "q".repeat(250);
        String correction = "c".repeat(350);
        InterviewFeedbackParser.Parsed p =
                InterviewFeedbackParser.parse(
                        json(
                                """
                                {"coveredPoints":[1,2,3],
                                 "conceptErrors":[
                                   {"quote":"a","correction":"  ","conceptId":7},
                                   {"quote":"%s","correction":"%s","conceptId":7},
                                   {"quote":"b","correction":"바로잡기","conceptId":99},
                                   {"quote":"c","correction":"바로잡기","conceptId":null},
                                   {"quote":"d","correction":"넷째","conceptId":8}],
                                 "missedConceptIds":[8,8,99,"7"],"advice":"a"}
                                """
                                        .formatted(quote, correction)),
                        // 인용은 답 원문에 있어야 남는다 (#460 I-2)
                        new InterviewFeedbackPrompts.Input(
                                "q", "p", "c", "e", "a", 3, Set.of(7L, 8L), quote + " b c d"));
        assertThat(p.conceptErrors()).hasSize(3);
        assertThat(p.conceptErrors().get(0).quote()).hasSize(200);
        assertThat(p.conceptErrors().get(0).correction()).hasSize(300);
        assertThat(p.conceptErrors().get(0).conceptId()).isEqualTo(7L);
        assertThat(p.conceptErrors().get(1).conceptId()).isNull();
        assertThat(p.conceptErrors().get(2).conceptId()).isNull();
        assertThat(p.missedConceptIds()).containsExactly(8L);
        assertThat(p.reviewConceptIds()).containsExactly(7L, 8L);
        // 모든 포인트를 짚었어도 개념 오류가 있으면 GOOD이 아니다
        assertThat(p.grade()).isEqualTo(FeedbackGrade.PARTIAL);
    }

    @Test
    void AC3_등급은_모든_포인트와_오류_0이면_GOOD_짚은_포인트가_없으면_WEAK이다() {
        assertThat(
                        InterviewFeedbackParser.parse(
                                        json(
                                                "{\"coveredPoints\":[1,2,3],\"conceptErrors\":[],"
                                                    + "\"missedConceptIds\":[],\"advice\":\"좋아요\"}"),
                                        INPUT)
                                .grade())
                .isEqualTo(FeedbackGrade.GOOD);
        InterviewFeedbackParser.Parsed weak =
                InterviewFeedbackParser.parse(json("{\"advice\":\"다시\"}"), INPUT);
        assertThat(weak.grade()).isEqualTo(FeedbackGrade.WEAK);
        assertThat(weak.coveredPoints()).isEmpty();
        assertThat(weak.missedPoints()).containsExactly(1, 2, 3);
        assertThat(weak.conceptErrors()).isEmpty();
        assertThat(weak.missedConceptIds()).isEmpty();
    }

    @Test
    void UX17_AC19_맞는_말에_덧붙인_설명은_개념_오류로_세지_않는다() {
        InterviewFeedbackParser.Parsed p =
                InterviewFeedbackParser.parse(
                        json(
                                """
                                {"coveredPoints":[1,2,3],"advice":"a","conceptErrors":[
                                  {"quote":"a","correction":"정확히는 이렇다","kind":"INCOMPLETE"},
                                  {"quote":"b","correction":"배경부터 말했다","kind":"STYLE"}]}
                                """),
                        INPUT);
        assertThat(p.conceptErrors()).isEmpty();
        assertThat(p.grade()).isEqualTo(FeedbackGrade.GOOD);

        InterviewFeedbackParser.Parsed wrong =
                InterviewFeedbackParser.parse(
                        json(
                                """
                                {"coveredPoints":[1,2,3],"advice":"a","conceptErrors":[
                                  {"quote":"a","correction":"정확히는 이렇다","kind":"INCOMPLETE"},
                                  {"quote":"b","correction":"반대다","kind":"WRONG"}]}
                                """),
                        INPUT);
        assertThat(wrong.conceptErrors())
                .extracting(StoredFeedback.ConceptError::correction)
                .containsExactly("반대다");
        assertThat(wrong.grade()).isEqualTo(FeedbackGrade.PARTIAL);
    }

    @Test
    void UX17_AC19_코드에_대해_말한_것이_없는_답에는_꼬리_질문을_하지_않는다() {
        String template =
                """
                {"coveredPoints":%s,"conceptErrors":%s,"advice":"a","followUp":"왜 그런가요?",
                 "followUpKeyPoints":["롤백"],
                 "elements":{"evidence":%s,"alternative":false,"result":false}}
                """;
        InterviewFeedbackParser.Parsed nothing =
                InterviewFeedbackParser.parse(json(template.formatted("[]", "[]", false)), INPUT);
        assertThat(nothing.saidNothing()).isTrue();
        assertThat(nothing.followUp()).isNull();
        assertThat(nothing.followUpKeyPoints()).isEmpty();

        // 짚은 포인트·오류·근거 중 하나라도 있으면 이어서 묻는다
        for (String said :
                new String[] {
                    template.formatted("[1]", "[]", false),
                    template.formatted("[]", "[{\"correction\":\"c\"}]", false),
                    template.formatted("[]", "[]", true)
                }) {
            InterviewFeedbackParser.Parsed p = InterviewFeedbackParser.parse(json(said), INPUT);
            assertThat(p.saidNothing()).isFalse();
            assertThat(p.followUp()).isEqualTo("왜 그런가요?");
        }
    }

    @Test
    void UX17_AC20_결론부터_말했는지는_첫_문장의_종류로_정한다() {
        String template = "{\"advice\":\"a\",\"opening\":\"%s\"}";
        // 틀린 내용이라도 물은 것에 바로 답했으면 결론부터 말한 것이다
        for (String kind : new String[] {"ANSWER", "WRONG_ANSWER"}) {
            assertThat(
                            InterviewFeedbackParser.parse(json(template.formatted(kind)), INPUT)
                                    .conclusionFirst())
                    .isTrue();
        }
        assertThat(
                        InterviewFeedbackParser.parse(json(template.formatted("BACKGROUND")), INPUT)
                                .conclusionFirst())
                .isFalse();
        assertThat(
                        InterviewFeedbackParser.parse(json(template.formatted("OTHER")), INPUT)
                                .conclusionFirst())
                .isNull();
    }

    @Test
    void AC3_보완_방향은_600자로_자른다() {
        String advice = "a".repeat(700);
        assertThat(
                        InterviewFeedbackParser.parse(
                                        json("{\"advice\":\"" + advice + "\"}"), INPUT)
                                .advice())
                .hasSize(600);
    }

    @Test
    void AC4_advice가_없거나_비었거나_문자열이_아니면_형식_오류다() {
        assertThatThrownBy(() -> InterviewFeedbackParser.parse(json("{}"), INPUT))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> InterviewFeedbackParser.parse(json("{\"advice\":\"  \"}"), INPUT))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> InterviewFeedbackParser.parse(json("{\"advice\":3}"), INPUT))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> InterviewFeedbackParser.parse(json("[]"), INPUT))
                .isInstanceOf(InvalidResponseException.class);
    }

    @Test
    void WP9_AC34_hint와_followUp은_있으면_담고_없거나_너무_길면_그_칸만_null이다() {
        InterviewFeedbackParser.Parsed parsed =
                InterviewFeedbackParser.parse(
                        json(
                                "{\"advice\":\"보완\",\"hint\":\"  저장 순서를 떠올려 보세요  \","
                                        + "\"followUp\":\"중간에 실패하면 어떻게 되나요?\"}"),
                        INPUT);
        assertThat(parsed.hint()).isEqualTo("저장 순서를 떠올려 보세요");
        assertThat(parsed.followUp()).isEqualTo("중간에 실패하면 어떻게 되나요?");

        InterviewFeedbackParser.Parsed missing =
                InterviewFeedbackParser.parse(
                        json("{\"advice\":\"보완\",\"hint\":null,\"followUp\":\" \"}"), INPUT);
        assertThat(missing.hint()).isNull();
        assertThat(missing.followUp()).isNull();

        InterviewFeedbackParser.Parsed tooLong =
                InterviewFeedbackParser.parse(
                        json(
                                "{\"advice\":\"보완\",\"hint\":\""
                                        + "가".repeat(151)
                                        + "\",\"followUp\":\""
                                        + "나".repeat(201)
                                        + "\"}"),
                        INPUT);
        assertThat(tooLong.hint()).isNull();
        assertThat(tooLong.followUp()).isNull();
        assertThat(tooLong.advice()).isEqualTo("보완");

        InterviewFeedbackParser.Parsed edge =
                InterviewFeedbackParser.parse(
                        json(
                                "{\"advice\":\"보완\",\"hint\":\""
                                        + "가".repeat(150)
                                        + "\",\"followUp\":\""
                                        + "나".repeat(200)
                                        + "\"}"),
                        INPUT);
        assertThat(edge.hint()).hasSize(150);
        assertThat(edge.followUp()).hasSize(200);
    }

    @Test
    void AC3_이슈460_답에_없는_인용은_버리고_바로잡기만_남긴다_공백은_하나로_본다() {
        InterviewFeedbackPrompts.Input input =
                new InterviewFeedbackPrompts.Input(
                        "q",
                        "p",
                        "c",
                        "e",
                        "escaped",
                        3,
                        Set.of(7L),
                        "트랜잭션이   걸려 있으면\n어떤 예외든 모두 되돌아갑니다. 그래서 안전합니다.");
        InterviewFeedbackParser.Parsed p =
                InterviewFeedbackParser.parse(
                        json(
                                """
                                {"advice":"보완","conceptErrors":[
                                  {"quote":"트랜잭션이 걸려 있으면 어떤 예외든 모두 되돌아갑니다","correction":"체크 예외는 아니다"},
                                  {"quote":"롤백은 항상 된다","correction":"바꿔 쓴 문장"},
                                  {"quote":"  ","correction":"인용 없음"}]}
                                """),
                        input);
        assertThat(p.conceptErrors())
                .extracting(StoredFeedback.ConceptError::quote)
                .containsExactly("트랜잭션이 걸려 있으면 어떤 예외든 모두 되돌아갑니다", null, null);
        assertThat(p.conceptErrors())
                .extracting(StoredFeedback.ConceptError::correction)
                .containsExactly("체크 예외는 아니다", "바꿔 쓴 문장", "인용 없음");
    }

    @Test
    void AC35_이슈460_꼬리_질문이_있으면_꼬리_질문_포인트를_3개까지_담고_없으면_비운다() {
        InterviewFeedbackParser.Parsed p =
                InterviewFeedbackParser.parse(
                        json(
                                """
                                {"advice":"보완","followUp":"체크 예외면?",
                                 "followUpKeyPoints":[" 롤백 규칙 ",1,"","rollbackFor","세 번째","네 번째"]}
                                """),
                        INPUT);
        assertThat(p.followUpKeyPoints()).containsExactly("롤백 규칙", "rollbackFor", "세 번째");

        InterviewFeedbackParser.Parsed noFollowUp =
                InterviewFeedbackParser.parse(
                        json("{\"advice\":\"보완\",\"followUpKeyPoints\":[\"a\"]}"), INPUT);
        assertThat(noFollowUp.followUpKeyPoints()).isEmpty();
    }

    @Test
    void AC35_이슈460_포인트가_없는_꼬리_답은_개념_오류로만_등급을_매긴다() {
        assertThat(InterviewFeedbackParser.grade(0, 0, 0)).isEqualTo(FeedbackGrade.GOOD);
        assertThat(InterviewFeedbackParser.grade(0, 0, 1)).isEqualTo(FeedbackGrade.PARTIAL);
    }

    @Test
    void AU1_AC44_3요소와_결론_먼저를_담고_빠진_요소의_보충_예시만_남긴다() {
        InterviewFeedbackParser.Parsed p =
                InterviewFeedbackParser.parse(
                        json(
                                """
                                {"advice":"보완",
                                 "elements":{"evidence":true,"alternative":false,"result":false},
                                 "conclusionFirst":false,
                                 "elementTips":{"evidence":"들어간 요소라 버림","alternative":"대안을 말해 보세요","result":""}}
                                """),
                        INPUT);
        assertThat(p.elements()).isEqualTo(new StoredFeedback.Elements(true, false, false));
        assertThat(p.conclusionFirst()).isFalse();
        assertThat(p.elementTips())
                .isEqualTo(new StoredFeedback.ElementTips(null, "대안을 말해 보세요", null));
    }

    @Test
    void AU1_AC44_3요소가_없거나_불완전하면_그_칸만_null이고_형식_오류가_아니다() {
        InterviewFeedbackParser.Parsed none =
                InterviewFeedbackParser.parse(json("{\"advice\":\"보완\"}"), INPUT);
        assertThat(none.elements()).isNull();
        assertThat(none.conclusionFirst()).isNull();
        assertThat(none.elementTips()).isNull();

        InterviewFeedbackParser.Parsed partial =
                InterviewFeedbackParser.parse(
                        json(
                                "{\"advice\":\"보완\",\"elements\":{\"evidence\":true},"
                                        + "\"conclusionFirst\":\"yes\"}"),
                        INPUT);
        assertThat(partial.elements()).isNull();
        assertThat(partial.conclusionFirst()).isNull();
    }
}
