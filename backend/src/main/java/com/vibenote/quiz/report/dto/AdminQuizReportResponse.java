package com.vibenote.quiz.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 관리자 퀴즈 신고 목록의 문항 한 행 (UC-2 AC9). */
@Schema(description = "신고된 퀴즈 문항")
public record AdminQuizReportResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 ID", example = "412")
                long questionId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "87")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "문항 유형",
                        allowableValues = {"MCQ", "OX", "CODE_BLANK", "PREDICT_NEXT"},
                        example = "OX")
                String type,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문",
                        example = "200을 반환한다.")
                String question,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "보기",
                        example = "[\"맞다\", \"아니다\"]")
                List<String> choices,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "정답 위치 (0부터)",
                        example = "1")
                int answerIndex,
        @Schema(nullable = true, description = "CODE_BLANK의 코드", example = "null") String code,
        @Schema(nullable = true, description = "해설", example = "status(201)로 201을 반환합니다.")
                String explanation,
        @Schema(nullable = true, description = "생성 때 확인한 근거 인용 (UC-2 전 문항은 null)")
                EvidenceResponse evidence,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 상태의 신고 수",
                        example = "2")
                int reportCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "사유별 신고 수",
                        example = "{\"WRONG_ANSWER\": 2}")
                Map<String, Integer> reasons,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "최근 설명 (최대 3개, 최근 순)",
                        example = "[\"ResponseEntity.ok()를 반환합니다.\"]")
                List<String> comments,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "최근 신고 시각",
                        example = "2026-12-15T10:21:00")
                LocalDateTime lastReportedAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "신고 상태",
                        allowableValues = {"OPEN", "ACCEPTED", "REJECTED"},
                        example = "OPEN")
                String status) {

    /** 근거 인용 (UC-2 Q9). */
    @Schema(description = "근거 인용")
    public record EvidenceResponse(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "파일 경로",
                            example = "src/main/java/io/spring/api/ArticlesApi.java")
                    String path,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "원문 인용",
                            example = "return ResponseEntity.ok(")
                    String quote) {}
}
