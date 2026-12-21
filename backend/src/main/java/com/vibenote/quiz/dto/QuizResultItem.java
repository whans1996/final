package com.vibenote.quiz.dto;

import com.vibenote.concept.dto.ConceptSummaryResponse;
import com.vibenote.quiz.domain.QuestionType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 채점 결과의 문항 하나 (F-14 AC6). */
@Schema(description = "문항별 채점 결과")
public record QuizResultItem(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 ID", example = "22")
                long questionId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 번호", example = "2")
                int no,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문",
                        example = "JwtTokenFilter가 Authorization 헤더에서 토큰을 꺼낸 뒤 하는 일로 알맞은 것은?")
                String question,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "선택지 (MCQ·CODE_BLANK 4개, OX 2개)")
                List<String> choices,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내가 고른 위치",
                        example = "3")
                int selectedIndex,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정답 위치", example = "1")
                int answerIndex,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "맞혔는지",
                        example = "false")
                boolean correct,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "해설",
                        example =
                                "jwtService.getSubFromToken()으로 사용자 id를 꺼내 SecurityContextHolder에"
                                        + " 넣습니다.")
                String explanation,
        @Schema(nullable = true, description = "관련 개념 카드. 없거나 공개되지 않은 카드면 null")
                ConceptSummaryResponse concept,
        @Schema(
                        nullable = true,
                        description = "이 문항의 복습 처리 (L-1c). 제출 응답에서만 오고, 처리가 없거나 지난 풀이 상세면 null")
                ReviewOutcome review,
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
                        nullable = true,
                        description =
                                "문항 근거의 내 코드 위치 (NU-3 AC1). 근거가 없거나 경로가 분석 파일에 없으면 null, 인용을 원문에서"
                                        + " 못 찾으면 줄만 null")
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
