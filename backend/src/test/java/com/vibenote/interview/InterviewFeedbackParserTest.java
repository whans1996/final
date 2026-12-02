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
                        INPUT);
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
}
