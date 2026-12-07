package com.vibenote.concept.myquestion;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 내 문항 만들기·고치기 (WP-7 AC13). 선지 수·정답 위치는 유형에 맞는지 서비스가 본다. */
@Schema(description = "내 문항")
public record MyQuestionRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "유형 (OX 선지 2, MCQ 선지 4)",
                        example = "OX")
                @NotNull(message = "유형을 골라 주세요.")
                MyQuestionType type,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문 (5~300자)",
                        example = "JWT는 서버에 세션을 저장한다.")
                @NotBlank(message = "질문을 써 주세요.")
                @Size(max = 300, message = "질문은 300자까지 쓸 수 있습니다.")
                String question,
        @ArraySchema(
                        schema = @Schema(description = "선지 (200자까지)", example = "맞다"),
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "선지 (OX 2개, MCQ 4개)"))
                @NotNull(message = "선지를 써 주세요.")
                List<
                                @NotBlank(message = "빈 선지가 있습니다.")
                                @Size(max = 200, message = "선지는 200자까지 쓸 수 있습니다.") String>
                        choices,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "정답 위치 (0부터)",
                        example = "1")
                @NotNull(message = "정답을 골라 주세요.")
                Integer answerIndex,
        @Schema(nullable = true, description = "해설 (500자까지)", example = "서명으로 검증하므로 저장하지 않는다.")
                @Size(max = 500, message = "해설은 500자까지 쓸 수 있습니다.")
                String explanation) {}
