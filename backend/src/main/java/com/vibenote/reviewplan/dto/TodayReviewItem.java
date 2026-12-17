package com.vibenote.reviewplan.dto;

import com.vibenote.concept.dto.MyQuestionItem;
import com.vibenote.concept.dto.PrerequisiteItem;
import com.vibenote.reviewplan.ReviewGrade;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** 오늘 복습 한 장 (WP-7 AC9). */
@Schema(description = "오늘 복습 항목")
public record TodayReviewItem(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "복습 계획")
                ReviewPlanItemResponse plan,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "오늘 이전 날짜(밀린 복습)인지",
                        example = "true")
                boolean overdue,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 (내 수준의 요약·본문)")
                ReviewCardResponse concept,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "평가별 다음 복습 날짜 (AC3과 같음)")
                Map<ReviewGrade, LocalDate> gradePreview,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "선수 개념 (G9)")
                List<PrerequisiteItem> prerequisites,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "그 카드의 내 문항 (I5)")
                List<MyQuestionItem> myQuestions,
        @Schema(
                        nullable = true,
                        description =
                                "이 개념이 내 분석에 나온 가장 최근 위치 (NU-3 AC3, F-10 등장 위치와 같은 규칙). 내 분석에 나온 적이"
                                        + " 없으면 null")
                MyCodeResponse myCode) {}
