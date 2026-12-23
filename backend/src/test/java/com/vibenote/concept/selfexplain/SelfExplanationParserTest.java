package com.vibenote.concept.selfexplain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.reviewplan.ReviewGrade;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** WP-7b AC32 설명 피드백 응답 검증 (spec 6절 스키마). */
class SelfExplanationParserTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static JsonNode json(String s) {
        return JSON.readTree(s);
    }

    @Test
    void WP7_AC32_정상_응답을_읽고_빈칸과_공백_항목은_버린다() {
        SelfExplanationResult r =
                SelfExplanationParser.parse(
                        json(
                                "{\"covered\":[\"서버가 상태를 저장하지 않는다\",\"  \"],\"missing\":[\"서명"
                                    + " 검증\"],"
                                    + "\"incorrect\":[],\"suggestedGrade\":\"hard\",\"feedback\":\""
                                    + "  서명을 어떻게 확인하는지 더 써 보세요.  \"}"));

        assertThat(r.covered()).containsExactly("서버가 상태를 저장하지 않는다");
        assertThat(r.missing()).containsExactly("서명 검증");
        assertThat(r.incorrect()).isEmpty();
        assertThat(r.suggestedGrade()).isEqualTo(ReviewGrade.HARD);
        assertThat(r.feedback()).isEqualTo("서명을 어떻게 확인하는지 더 써 보세요.");
    }

    @Test
    void WP7_AC32_항목은_5개_200자까지_피드백은_200자까지_자른다() {
        String many = "[" + "\"" + "가".repeat(250) + "\"," + "\"b\",".repeat(6) + "\"c\"]";
        SelfExplanationResult r =
                SelfExplanationParser.parse(
                        json(
                                "{\"covered\":"
                                        + many
                                        + ",\"missing\":[],\"incorrect\":[],\"suggestedGrade\":\"GOOD\","
                                        + "\"feedback\":\""
                                        + "나".repeat(300)
                                        + "\"}"));

        assertThat(r.covered()).hasSize(5);
        assertThat(r.covered().get(0)).hasSize(200);
        assertThat(r.feedback()).hasSize(200);
    }

    @Test
    void WP7_AC33_배열이_아니거나_등급이_틀리거나_피드백이_비면_형식_오류다() {
        String ok =
                "\"missing\":[],\"incorrect\":[],\"suggestedGrade\":\"GOOD\",\"feedback\":\"좋아요"
                        + " 다만\"";
        assertThatThrownBy(
                        () -> SelfExplanationParser.parse(json("{\"covered\":\"x\"," + ok + "}")))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(
                        () ->
                                SelfExplanationParser.parse(
                                        json(
                                                "{\"covered\":[],\"missing\":[],\"incorrect\":[],"
                                                    + "\"suggestedGrade\":\"PERFECT\",\"feedback\":\"a\"}")))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(
                        () ->
                                SelfExplanationParser.parse(
                                        json(
                                                "{\"covered\":[],\"missing\":[],\"incorrect\":[],\"suggestedGrade\":\"GOOD\",\"feedback\":\""
                                                    + "  \"}")))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> SelfExplanationParser.parse(json("[]")))
                .isInstanceOf(InvalidResponseException.class);
    }
}
