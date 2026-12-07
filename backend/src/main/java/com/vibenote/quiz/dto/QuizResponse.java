package com.vibenote.quiz.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 분석의 퀴즈 (F-14 AC5). */
@Schema(description = "분석의 퀴즈")
public record QuizResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "퀴즈 ID", example = "3")
                long quizId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "7")
                long analysisId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 5~10개 (no 순서)")
                List<QuizQuestionResponse> questions,
        @Schema(nullable = true, description = "내 가장 최근 풀이. 풀이가 없으면 null")
                LastAttemptResponse lastAttempt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "요청자가 분석 주인인지 (문항 숨김·다시 보이기를 할 수 있다, WP-7 AC19)",
                        example = "true")
                boolean owner,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "주인이 숨긴 문항 (주인에게만, 아니면 빈 배열, WP-7 AC19)")
                List<HiddenQuestionResponse> hiddenQuestions) {}
