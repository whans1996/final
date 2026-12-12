package com.vibenote.quiz.dto;

import com.vibenote.quiz.QuizDifficulty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/**
 * 퀴즈 다시 만들기·문항 더 만들기 옵션 (WP-7 AC20). 본문을 생략해도 된다. READY 퀴즈에 덧붙일 때만 쓰고, FAILED 퀴즈를 다시 만들 때는 지금처럼 같은
 * 입력으로 만든다.
 */
@Schema(description = "문항 더 만들기 옵션")
public record QuizMoreRequest(
        @Schema(description = "더 만들 문항 수 3~10 (기본 5)", example = "5", nullable = true)
                @Min(value = 3, message = COUNT_MESSAGE)
                @Max(value = 10, message = COUNT_MESSAGE)
                Integer count,
        @Schema(
                        description = "난이도 (기본 NORMAL)",
                        example = "HARD",
                        nullable = true,
                        allowableValues = {"EASY", "NORMAL", "HARD"})
                @Pattern(regexp = "EASY|NORMAL|HARD", message = "난이도는 EASY·NORMAL·HARD 중 하나입니다.")
                String difficulty) {

    public static final int DEFAULT_COUNT = 5;
    public static final String COUNT_MESSAGE = "문항 수는 3~10 사이로 입력하세요.";

    public int countValue() {
        return count == null ? DEFAULT_COUNT : count;
    }

    public QuizDifficulty difficultyValue() {
        return difficulty == null ? QuizDifficulty.NORMAL : QuizDifficulty.valueOf(difficulty);
    }
}
