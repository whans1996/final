package com.vibenote.job.career.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 내 취업 목표 (UX-7 AC81·AC82). 본인에게만 준다. */
@Schema(description = "내 취업 목표. 정하지 않았으면 set=false이고 직무·회사·공고가 null")
public record CareerGoalResponse(
        @Schema(description = "목표를 정했는지 (첫 방문 시작 안내 AC84)", example = "true") boolean set,
        @Schema(
                        description = "희망 직무 (채용 직무명)",
                        example = "BACKEND",
                        nullable = true,
                        allowableValues = {"BACKEND", "FRONTEND", "FULLSTACK", "DATA", "UNDECIDED"})
                String jobRole,
        @Schema(description = "희망 직무 이름", example = "백엔드", nullable = true) String jobRoleName,
        @Schema(description = "뒤에서 매핑한 NCS 직무 (WP-8 희망 직무 코드)", example = "APP_SW", nullable = true)
                String ncsJob,
        @Schema(description = "목표 회사", example = "왜이코드", nullable = true) String company,
        @Schema(description = "채용 공고 본문 (본인만)", nullable = true) String postingText,
        @Schema(description = "면접일 (학습 목표의 면접일)", example = "2026-12-30", nullable = true)
                LocalDate interviewDate,
        @Schema(description = "마지막 저장 시각", nullable = true) LocalDateTime updatedAt) {

    @Override
    public String toString() {
        return "CareerGoalResponse[set=" + set + ", jobRole=" + jobRole + "]";
    }
}
