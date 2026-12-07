package com.vibenote.quiz.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 풀이 제출 (F-14 AC6·AC8). 그 퀴즈의 문항마다 정확히 한 번씩 답한다 (어기면 QUIZ_400). {@code partial}이면 일부 문항만 답해도 되고 그
 * 문항들만 채점한 풀이가 된다 (WP-7 AC16, 틀린 문항만 다시 풀기).
 */
@Schema(description = "풀이 제출")
public record QuizAttemptRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항별 답 (문항마다 한 번씩)")
                @NotEmpty(message = "답을 보내 주세요.")
                List<@NotNull(message = "답을 보내 주세요.") @Valid QuizAnswerRequest> answers,
        @Schema(
                        description =
                                "일부 문항만 다시 풀기 (WP-7 AC16). true면 보낸 문항만 채점하고 total은 그 수다. 생략하면"
                                        + " false",
                        example = "true",
                        nullable = true)
                Boolean partial) {

    /** 일부 문항 풀이인지 (null이면 false). */
    public boolean isPartial() {
        return Boolean.TRUE.equals(partial);
    }
}
