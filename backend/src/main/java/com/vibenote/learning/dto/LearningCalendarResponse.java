package com.vibenote.learning.dto;

import com.vibenote.learning.calendar.DayStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** 학습 달력 한 달 (WP-7 AC23·AC24). */
@Schema(description = "학습 달력 한 달과 연속 학습")
public record LearningCalendarResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "달 (yyyy-MM)",
                        example = "2026-12")
                String month,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "하루 목표량", example = "3")
                int dailyGoal,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "오늘 확인 수 (퀴즈 답 + 복습 평가)",
                        example = "2")
                int todayCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "연속 학습 일수. 오늘 미달이면 어제부터 센다. 쉬는 날은 잇기만 하고 세지 않는다",
                        example = "6")
                int streak,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이번 달 남은 쉬는 날 (달마다 2개)",
                        example = "1")
                int freezesLeft,
        @Schema(
                        description =
                                "오늘 연속 학습이 7일이 됐으면 7, 아니면 null (FR-1g AC83: 다른 마일스톤은 축하하지 않는다)",
                        example = "7",
                        nullable = true)
                Integer milestone,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이전 달을 볼 수 있는지 (가입한 달보다 뒤인 달)",
                        example = "true")
                boolean hasPrevious,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그달의 가입일~오늘 날짜순 (다른 날은 없다)")
                List<Day> days) {

    @Schema(name = "LearningCalendarDay", description = "달력 하루")
    public record Day(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-12-01")
                    LocalDate date,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "확인 수 (퀴즈 답 + 복습 평가)",
                            example = "3")
                    int count,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description =
                                    "MET 목표 채움, FREEZE 쉬는 날, READ 미달이지만 카드를 읽음, NONE 기록 없음·미달")
                    DayStatus status) {}
}
