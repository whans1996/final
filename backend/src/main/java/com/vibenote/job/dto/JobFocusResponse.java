package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * 분석에서 내 직무와 이어지는 개념·파일 (WP-8 AC9~AC11). job이 null이면 units·files·concepts가 비어 있다. skills는 직무와 상관없이
 * 보는 회원의 목표 공고로 채운다 (FR-1f AC70).
 */
@Schema(description = "분석의 직무별 강조")
public record JobFocusResponse(
        @Schema(description = "본 직무. job 파라미터도 희망 직무도 없으면 null", nullable = true)
                JobRefResponse job,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "능력단위 (개념 수 내림차순 → 코드 순)")
                List<JobFocusUnitResponse> units,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 (개념 수 내림차순 → 경로 순)")
                List<JobFocusFileResponse> files,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "개념 (파일 경로 → 개념 이름 순, 파일 없는 개념은 뒤)")
                List<JobFocusConceptResponse> concepts,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "보는 회원이 목표 공고 본문을 넣었는지 (FR-1f AC70). 비회원은 false",
                        example = "true")
                boolean hasPosting,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "공고 요구 스킬 대조 (공고에 처음 나온 순서, FR-1f AC70). 공고가 없거나 찾은 키워드가 없으면 빈"
                                        + " 배열")
                List<JobFocusSkillResponse> skills) {}
