package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 브라우저가 잰 음성 답의 전달력 (FR-1e AC61). 음성 답({@code source=VOICE})에만 보낸다. 못 잰 값은 null.
 *
 * @param syllablesPerMinute 말 속도 (음절/분, 0~1,000)
 * @param longPauses 3초 이상 침묵 수 (0~100)
 * @param fillers 받아쓴 글의 군말 수 ("음·어·그·약간·이제", 0~500)
 */
@Schema(name = "InterviewAnswerDelivery", description = "음성 답의 전달력 (브라우저가 잰 값)")
public record AnswerDelivery(
        @Schema(description = "말 속도 (음절/분, 0~1000). 못 쟀으면 null", example = "310", nullable = true)
                Integer syllablesPerMinute,
        @Schema(description = "3초 이상 침묵 수 (0~100). 못 쟀으면 null", example = "1", nullable = true)
                Integer longPauses,
        @Schema(description = "군말 수 (음·어·그·약간·이제, 0~500)", example = "2", nullable = true)
                Integer fillers) {

    static final int MAX_SYLLABLES_PER_MINUTE = 1000;
    static final int MAX_LONG_PAUSES = 100;
    static final int MAX_FILLERS = 500;

    /** 범위 안인지 (null은 못 잰 값이라 통과). */
    boolean valid() {
        return within(syllablesPerMinute, MAX_SYLLABLES_PER_MINUTE)
                && within(longPauses, MAX_LONG_PAUSES)
                && within(fillers, MAX_FILLERS);
    }

    private static boolean within(Integer value, int max) {
        return value == null || (value >= 0 && value <= max);
    }
}
