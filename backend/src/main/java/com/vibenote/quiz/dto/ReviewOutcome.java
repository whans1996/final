package com.vibenote.quiz.dto;

import com.vibenote.reviewplan.AutoPlanOutcome;
import com.vibenote.reviewplan.ReviewAction;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** 제출한 문항 하나의 복습 처리 (L-1c AC3~AC7). */
@Schema(description = "이 문항의 복습 처리. 처리가 없으면(맞혔는데 완료할 TODO가 없음, 지난 풀이 상세) 필드 자체가 null")
public record ReviewOutcome(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "ADDED 복습에 새로 넣음, ALREADY_PLANNED 이미 TODO가 있음, CARD_PENDING 검수 중"
                                    + " 카드라 넣었고 공개되면 보임, NO_CARD 카드가 없거나 숨김이라 넣지 않음, COMPLETED 정답으로"
                                    + " 학습함이 되어 TODO를 완료함",
                        example = "ADDED")
                ReviewAction action,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "관련 복습 계획 날짜 (Asia/Seoul). NO_CARD면 null",
                        example = "2026-11-20")
                LocalDate planDate) {

    /** 자동 복습 판정({@link AutoPlanOutcome})을 응답으로 감싼다 (#321). */
    public static ReviewOutcome from(AutoPlanOutcome outcome) {
        return new ReviewOutcome(outcome.action(), outcome.planDate());
    }
}
