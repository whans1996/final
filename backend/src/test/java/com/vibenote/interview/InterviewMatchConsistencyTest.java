package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** FR-1f AC68: 자소서 문장을 함께 보낸 대조만 {@code consistency}를 남긴다 (LLM 없이). */
class InterviewMatchConsistencyTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static InterviewMatch parse(String consistency, boolean withCoverLetter) {
        String body =
                "{\"verdicts\":[],\"why\":{\"score\":3,\"tip\":\"왜\"},\"tradeoff\":{\"score\":2,\"tip\":\"비교\"},"
                    + "\"followUp\":{\"question\":\"\",\"fileId\":null,\"startLine\":null,\"endLine\":null}"
                        + (consistency == null ? "" : ",\"consistency\":" + consistency)
                        + "}";
        return InterviewMatchService.parseMatch(
                JSON.readTree(body),
                List.of(),
                List.of(),
                AnswerSource.TEXT,
                null,
                withCoverLetter);
    }

    @Test
    void AC68_자소서_문장을_보냈으면_같은_이야기_일부_다름을_남긴다() {
        assertThat(parse("\"SAME\"", true).rubric().consistency())
                .isEqualTo(CoverLetterConsistency.SAME);
        assertThat(parse("\"PARTIAL\"", true).rubric().consistency())
                .isEqualTo(CoverLetterConsistency.PARTIAL);
        assertThat(parse("\"DIFFERENT\"", true).rubric().consistency())
                .isEqualTo(CoverLetterConsistency.DIFFERENT);
    }

    @Test
    void AC68_판단하지_못했거나_값이_틀려도_대조는_남기고_consistency만_비운다() {
        assertThat(parse("\"NONE\"", true).rubric().consistency()).isNull();
        assertThat(parse("\"같음\"", true).rubric().consistency()).isNull();
        assertThat(parse("3", true).rubric().consistency()).isNull();
        assertThat(parse(null, true).rubric().consistency()).isNull();
        assertThat(parse("\"NONE\"", true).rubric().why()).isEqualTo(3);
    }

    @Test
    void AC68_자소서_질문이_아니면_LLM이_무엇을_적든_consistency를_남기지_않는다() {
        assertThat(parse("\"SAME\"", false).rubric().consistency()).isNull();
        // FR-1e가 쓰던 5인자 호출은 그대로다
        String body =
                "{\"verdicts\":[],\"why\":{\"score\":1,\"tip\":\"\"},\"tradeoff\":{\"score\":1,\"tip\":\"\"},"
                    + "\"followUp\":null,\"consistency\":\"SAME\"}";
        assertThat(
                        InterviewMatchService.parseMatch(
                                        JSON.readTree(body),
                                        List.of(),
                                        List.of(),
                                        AnswerSource.TEXT,
                                        null)
                                .rubric()
                                .consistency())
                .isNull();
    }
}
