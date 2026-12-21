package com.vibenote.analysis.flow.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class FlowSelfExplanationParserTest {

    private static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final String TEXT = "컨트롤러가 @Valid로 검사한 다음 서비스가 저장을 맡겨요.";
    private static final Map<Integer, int[]> RANGES =
            Map.of(1, new int[] {10, 20}, 2, new int[] {30, 40});

    private static FlowSelfExplanationResult parse(String json) {
        return FlowSelfExplanationParser.parse(JSON.readTree(json), TEXT, RANGES);
    }

    private static FlowSelfExplanationResult.Item item(String verdict) {
        return new FlowSelfExplanationResult.Item(verdict, null, "c", null, null, null);
    }

    private static boolean passed(String... verdicts) {
        return new FlowSelfExplanationResult(
                        List.of(verdicts).stream()
                                .map(FlowSelfExplanationParserTest::item)
                                .toList(),
                        "f")
                .passed();
    }

    @Test
    void AC15_통과는_WRONG_0_MISSING_1_이하_CORRECT_2_이상이다() {
        assertThat(passed("CORRECT", "CORRECT")).isTrue();
        assertThat(passed("CORRECT", "CORRECT", "MISSING", "PARTIAL")).isTrue();
        assertThat(passed("CORRECT", "CORRECT", "WRONG")).isFalse();
        assertThat(passed("CORRECT", "CORRECT", "MISSING", "MISSING")).isFalse();
        assertThat(passed("CORRECT", "PARTIAL", "PARTIAL")).isFalse();
    }

    @Test
    void AC15_단계와_근거_줄은_흐름_단계_범위_안만_남긴다() {
        FlowSelfExplanationResult r =
                parse(
                        """
                        {"items": [
                          {"verdict": "CORRECT", "quote": "@Valid로 검사한 다음", "comment": "맞아요", "stepOrder": 1, "startLine": 12, "endLine": 13},
                          {"verdict": "correct", "quote": "글에 없는 말", "comment": "범위 밖", "stepOrder": 2, "startLine": 41, "endLine": 42},
                          {"verdict": "MISSING", "quote": "무시", "comment": "없는 단계", "stepOrder": 9, "startLine": 1, "endLine": 1},
                          {"verdict": "GOOD", "quote": null, "comment": "판정 밖", "stepOrder": 1, "startLine": null, "endLine": null}
                        ], "feedback": "응답까지 말해 보세요."}
                        """);

        assertThat(r.items()).hasSize(3);
        assertThat(r.items().get(0))
                .isEqualTo(
                        new FlowSelfExplanationResult.Item(
                                "CORRECT", "@Valid로 검사한 다음", "맞아요", 1, 12, 13));
        // 글에 없는 구절은 지우고, 범위 밖 줄은 지우되 단계는 남긴다
        assertThat(r.items().get(1).quote()).isNull();
        assertThat(r.items().get(1).verdict()).isEqualTo("CORRECT");
        assertThat(r.items().get(1).stepOrder()).isEqualTo(2);
        assertThat(r.items().get(1).startLine()).isNull();
        // 없는 단계는 단계·줄 모두 지우고, MISSING은 구절을 두지 않는다
        assertThat(r.items().get(2).stepOrder()).isNull();
        assertThat(r.items().get(2).startLine()).isNull();
        assertThat(r.items().get(2).quote()).isNull();
    }

    @Test
    void AC15_feedback이나_남은_항목이_없으면_형식_오류다() {
        assertThatThrownBy(() -> parse("{\"items\": [], \"feedback\": \"f\"}"))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(
                        () ->
                                parse(
                                        "{\"items\": [{\"verdict\": \"CORRECT\", \"comment\":"
                                                + " \"c\"}], \"feedback\": \" \"}"))
                .isInstanceOf(InvalidResponseException.class);
    }
}
