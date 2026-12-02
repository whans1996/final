package com.vibenote.reviewplan.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 능력단위로 복습 담기 결과 (K-2b AC5·AC6). */
@Schema(description = "능력단위로 복습 담기 결과")
public record NcsPlanAddResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "새로 담은 계획 (내 수준 난이도 먼저, 그 안은 인기순). 최대 5개")
                List<ReviewPlanItemResponse> added,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "학습함이라 건너뛴 연결 카드 수",
                        example = "1")
                int skippedLearned,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "TODO가 이미 있거나 그 날짜에 계획이 있어 건너뛴 연결 카드 수",
                        example = "1")
                int skippedPlanned,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "담을 수 있었지만 5장 상한으로 남은 카드 수. 다시 보내면 이어서 담는다",
                        example = "2")
                int remaining) {}
