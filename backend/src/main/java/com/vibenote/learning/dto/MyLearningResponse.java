package com.vibenote.learning.dto;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.learning.domain.ConceptLearningTime;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** 카드 하나에 대한 내 학습 시각 (WP-7 AC8). 카드 상세·복습 계획 항목에 온다. */
@Schema(description = "내 학습 시각 (학습함이 된 때, 다음 복습)")
public record MyLearningResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description =
                                "학습함이 된 마지막 확인 시각. 퀴즈 필요 카드면 문항 마지막 답들 중 가장 늦은 풀이 시각, 아니면 가장 늦은"
                                        + " 복습 완료·정답 시각. 학습함이 아니면 null (L-1c)",
                        example = "2026-12-03T21:15:00+09:00")
                OffsetDateTime learnedAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "그 카드의 TODO 복습 계획 ID (날짜 바꾸기용, 없으면 null)",
                        example = "88")
                Long nextPlanId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "그 카드의 TODO 복습 날짜 (없으면 null)",
                        example = "2026-12-21")
                LocalDate nextPlanDate) {

    /** 기록이 없는 카드. */
    public static final MyLearningResponse NONE = new MyLearningResponse(null, null, null);

    public static MyLearningResponse from(ConceptLearningTime time) {
        if (time == null) {
            return NONE;
        }
        return new MyLearningResponse(
                time.learnedAt() == null
                        ? null
                        : time.learnedAt().atZone(ClockConfig.ZONE).toOffsetDateTime(),
                time.nextPlanId(),
                time.nextPlanDate());
    }
}
