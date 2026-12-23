package com.vibenote.quiz.dto;

import com.vibenote.quiz.domain.QuestionType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 오답 노트의 문항 하나 (L-1b AC5·AC6). 선택지·위치는 저장된 순서 기준이다. */
@Schema(description = "마지막 답이 틀린 문항")
public record WrongNoteItemResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 ID", example = "22")
                long questionId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "퀴즈 ID", example = "3")
                long quizId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "7")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 제목 (없으면 프로젝트 이름, 둘 다 없으면 \"제목 없는 분석\")",
                        example = "JWT 기반 인증")
                String analysisTitle,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문",
                        example = "JwtTokenFilter가 Authorization 헤더에서 토큰을 꺼낸 뒤 하는 일로 알맞은 것은?")
                String question,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "선택지 4개")
                List<String> choices,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "마지막으로 고른 위치",
                        example = "3")
                int selectedIndex,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정답 위치", example = "1")
                int answerIndex,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "해설",
                        example =
                                "jwtService.getSubFromToken()으로 사용자 id를 꺼내 SecurityContextHolder에"
                                        + " 넣습니다.")
                String explanation,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내가 이 문항을 틀린 횟수",
                        example = "2")
                int wrongCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "마지막으로 답한 시각",
                        example = "2026-11-30T21:14:03+09:00")
                OffsetDateTime lastAnsweredAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "문항 유형 (WP-7 AC18, #416). OX는 선지 2개, CODE_BLANK는 code의 빈칸 ____에 들어갈"
                                        + " 것",
                        example = "MCQ",
                        allowableValues = {"MCQ", "OX", "CODE_BLANK", "PREDICT_NEXT"})
                QuestionType type,
        @Schema(description = "CODE_BLANK의 코드 조각 (빈칸 ____ 1개). 그 밖에는 null", nullable = true)
                String code,
        @Schema(
                        nullable = true,
                        description =
                                "문항 근거의 내 코드 위치 (NU-3 AC2, 채점 결과와 같은 규칙). 근거가 없거나 경로가 분석 파일에 없으면"
                                        + " null, 인용을 원문에서 못 찾으면 줄만 null")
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
