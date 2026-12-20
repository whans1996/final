package com.vibenote.job.career.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** 목표 직무 준비도 (UX-7 AC83·AC86·AC87). 공고 본문은 담지 않는다. */
@Schema(description = "목표 직무 준비도. 목표를 정하지 않았으면 set=false, 빈 트랙·빈 키워드")
public record CareerReadinessResponse(
        @Schema(description = "목표를 정했는지", example = "true") boolean set,
        @Schema(
                        description = "희망 직무 (채용 직무명)",
                        example = "BACKEND",
                        nullable = true,
                        allowableValues = {"BACKEND", "FRONTEND", "FULLSTACK", "DATA", "UNDECIDED"})
                String jobRole,
        @Schema(description = "희망 직무 이름", example = "백엔드", nullable = true) String jobRoleName,
        @Schema(description = "목표 회사", example = "왜이코드", nullable = true) String company,
        @Schema(description = "면접일 (학습 목표의 면접일, AC87 D-day)", nullable = true)
                LocalDate interviewDate,
        @Schema(description = "공고 키워드 대조") PostingMatchResponse posting,
        @Schema(description = "직무 트랙 준비도 (직무마다 정한 순서)") List<CareerTrackResponse> tracks) {}
