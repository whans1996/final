package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 직무 지도의 역 하나 = 능력단위 하나와 내 학습 진척 (WP-8 AC5). 공개 카드만 센다. */
@Schema(description = "직무 역량 지도의 역 (능력단위)")
public record JobStationResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 능력단위 코드",
                        example = "2001020413_19v4")
                String code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "능력단위 이름",
                        example = "SQL활용")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "세분류",
                        example = "DB엔지니어링")
                String subClass,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 수준 1~8",
                        example = "3")
                int level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "환승역(다른 세분류에서 함께 쓰는 능력단위)인지",
                        example = "false")
                boolean related,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "연결된 공개 카드 수",
                        example = "4")
                long conceptCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그중 학습함인 카드 수",
                        example = "2")
                long learnedCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그중 읽음인 카드 수",
                        example = "1")
                long readCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "오답 노트에 있는 이 능력단위 카드의 문항 수",
                        example = "2")
                long wrongNoteCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "진척(%, 정수) = 학습함 ÷ 연결 카드",
                        example = "50")
                int progress,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "NO_CARDS 연결 카드 없음, DONE 모두 학습함, IN_PROGRESS 만났고 남음, NOT_STARTED"
                                        + " 카드는 있지만 만나지 않음",
                        example = "IN_PROGRESS")
                JobStationStatus status) {}
