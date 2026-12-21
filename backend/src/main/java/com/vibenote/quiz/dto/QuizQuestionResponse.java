package com.vibenote.quiz.dto;

import com.vibenote.quiz.domain.QuestionType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 풀이 화면의 문항 하나 (F-14 AC5). 정답·해설·개념은 담지 않는다. 근거 코드 위치는 담는다 (AU-1 AC33). */
@Schema(description = "퀴즈 문항 (정답·해설 없음)")
public record QuizQuestionResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 ID", example = "21")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "문항 번호 (1부터)",
                        example = "1")
                int no,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문 (줄바꿈 포함 가능)",
                        example = "ArticleApi의 updateArticle()이 수정 전에 하는 일은 무엇인가요?")
                String question,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "선택지 (MCQ·CODE_BLANK 4개, OX 2개)",
                        example =
                                "[\"작성자인지 확인한다\", \"slug를 바꾼다\", \"토큰을 새로 발급한다\","
                                        + " \"글을 지우고 다시 만든다\"]")
                List<String> choices,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "문항 유형 (WP-7 AC18). OX는 선지 2개, CODE_BLANK는 code의 빈칸 ____에 들어갈 것",
                        example = "MCQ",
                        allowableValues = {"MCQ", "OX", "CODE_BLANK", "PREDICT_NEXT"})
                QuestionType type,
        @Schema(description = "CODE_BLANK의 코드 조각 (빈칸 ____ 1개). 그 밖에는 null", nullable = true)
                String code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "PIPELINE(분석 퀴즈)·EXPANDED(전체 파일에서 더 찾은 문항, AX-1 AC29)·FLOW(흐름 확인"
                                        + " 문항, UX-8a)",
                        example = "PIPELINE",
                        allowableValues = {"PIPELINE", "EXPANDED", "FLOW"})
                String origin,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description =
                                "근거 코드 위치 (AU-1 AC33, 풀기 전 \"이 코드 보기\"). 근거가 없거나 경로가 분석에 없거나"
                                        + " 분석을 열 수 없으면 null")
                QuizEvidenceResponse evidence,
        @Schema(
                        nullable = true,
                        description = "흐름 확인 문항이면 그 흐름 ID (UX-8a). 그 밖에는 null",
                        example = "42")
                Long flowUnitId,
        @Schema(
                        nullable = true,
                        description = "틀리면 돌아갈 흐름 단계 순서 (UX-8a). 그 밖에는 null",
                        example = "2")
                Integer stepOrder) {}
