package com.vibenote.job.dto;

import com.vibenote.job.JobRole;
import io.swagger.v3.oas.annotations.media.Schema;

/** 직무 추천 한 행 (WP-8 AC12·AC13). */
@Schema(description = "직무 추천 (학습 기록·내 코드)")
public record JobRecommendationResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "직무 코드",
                        example = "DB",
                        allowableValues = {
                            "APP_SW",
                            "DB",
                            "SECURITY",
                            "UI_UX",
                            "ARCHITECTURE",
                            "TEST"
                        })
                JobRole code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "직무 이름",
                        example = "DB 엔지니어")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "점수 = 학습함×2 + 읽음 + 내 코드 개념",
                        example = "8")
                long score,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 직무 능력단위에 연결된 공개 카드 중 학습함인 서로 다른 카드 수",
                        example = "3")
                long learnedCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그중 읽음인 서로 다른 카드 수",
                        example = "1")
                long readCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "삭제하지 않은 내 완료 분석들에서 이 직무 능력단위에 걸린 서로 다른 공개 카드 수",
                        example = "1")
                long codeConceptCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "추천 (점수가 가장 높고 0보다 큰 직무 하나만 true)",
                        example = "true")
                boolean recommended) {}
