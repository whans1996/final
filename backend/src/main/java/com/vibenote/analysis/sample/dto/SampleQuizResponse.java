package com.vibenote.analysis.sample.dto;

import com.vibenote.analysis.sample.SampleQuestion;
import com.vibenote.quiz.domain.QuestionType;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 샘플 퀴즈 (WP-4 AC15). 화면에서 채점하므로 정답·해설을 함께 준다. */
@Schema(description = "샘플 퀴즈 (정답 포함, 화면에서 채점)")
public record SampleQuizResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "7")
                long analysisId,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "문항 (id 순, unitId를 주면 단계 순)"))
                List<Question> questions) {

    @Schema(name = "SampleQuizQuestion", description = "샘플 퀴즈 문항")
    public record Question(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "문항 ID",
                            example = "301")
                    long id,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "질문",
                            example = "CityMapper.xml의 <select id=\"findByState\">는 어느 메서드와 연결되나요?")
                    String question,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "선택지 (OX 2개, 그 밖에는 4개)"),
                            schema = @Schema(example = "CityMapper.findByState"))
                    List<String> choices,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "정답 선택지 번호 (0부터)",
                            example = "0")
                    int answerIndex,
            @Schema(
                            description = "해설",
                            example = "MyBatis는 namespace + id로 매퍼 인터페이스 메서드와 연결합니다.",
                            nullable = true)
                    String explanation,
            @Schema(description = "연결된 개념 카드 ID. 카드가 지워졌으면 null", example = "31", nullable = true)
                    Long conceptId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description =
                                    "문항 유형 (WP-7 AC18). OX는 선지 2개, CODE_BLANK는 code의 빈칸 ____에 들어갈"
                                            + " 것",
                            example = "MCQ",
                            allowableValues = {"MCQ", "OX", "CODE_BLANK", "PREDICT_NEXT"})
                    QuestionType type,
            @Schema(
                            description =
                                    "CODE_BLANK의 코드 조각 (빈칸 ____ 1개), PREDICT_NEXT의 지금 코드. 그 밖에는"
                                            + " null",
                            nullable = true)
                    String code) {

        static Question from(SampleQuestion q) {
            return new Question(
                    q.id(),
                    q.question(),
                    List.of(q.choices()),
                    q.answerIndex(),
                    q.explanation(),
                    q.conceptId(),
                    q.type(),
                    q.code());
        }
    }

    public static SampleQuizResponse of(long analysisId, List<SampleQuestion> questions) {
        return new SampleQuizResponse(analysisId, questions.stream().map(Question::from).toList());
    }
}
