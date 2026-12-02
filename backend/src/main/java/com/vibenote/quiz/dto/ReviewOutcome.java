package com.vibenote.quiz.dto;

import com.vibenote.reviewplan.ReviewPlanService;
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

    /**
     * 틀린(면접에서는 빠졌거나 잘못 이해한) 개념 하나의 복습 처리 (L-1c AC4~AC6, I-1b AC5). 퀴즈와 면접 피드백이 같은 판정을 쓴다.
     *
     * @param result 복습 추가 결과. 카드가 없거나 숨김이라 넣지 않았으면 null
     * @param published 카드가 공개(PUBLISHED)인지. 아니면 검수 중(DRAFT)
     */
    public static ReviewOutcome forWrong(ReviewPlanService.WrongResult result, boolean published) {
        if (result == null) {
            return new ReviewOutcome(ReviewAction.NO_CARD, null);
        }
        if (!published) {
            return new ReviewOutcome(ReviewAction.CARD_PENDING, result.planDate());
        }
        return new ReviewOutcome(
                result.added() ? ReviewAction.ADDED : ReviewAction.ALREADY_PLANNED,
                result.planDate());
    }
}
