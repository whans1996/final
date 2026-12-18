package com.vibenote.analysis.usage;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** 오늘 AI 사용량 (F-28a AC1). */
@Schema(description = "오늘(Asia/Seoul) AI 기능별 사용량과 남은 횟수")
public record AiUsageResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기준 날짜 (Asia/Seoul)",
                        example = "2026-12-04")
                LocalDate date,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "횟수가 다시 채워지는 시각 (다음 날 0시)",
                        example = "2026-12-05T00:00:00+09:00")
                OffsetDateTime resetsAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "지금 AI 요청을 받는지. 비상 스위치·서비스 전체 하루 상한이면 false이고 요청 버튼을 끈다 (WP-2"
                                        + " AC22)",
                        example = "true")
                boolean aiAvailable,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "종류별 사용량 (분석 → 면접 피드백 → 파일 설명 순)")
                List<Item> items,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "한도 면제 계정(시연 계정, ai-limits.exempt-user-ids)인지. 화면은 사용량 절을 숨긴다 (AU-1"
                                        + " AC59)",
                        example = "false")
                boolean exempt) {

    @Schema(description = "한 종류의 하루 사용량")
    public record Item(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "종류",
                            example = "ANALYSIS")
                    AiLimitKind kind,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "하루 한도 (시연 계정은 늘어난 값)",
                            example = "5")
                    int limit,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "오늘 쓴 횟수 (실패한 요청 제외)",
                            example = "3")
                    long used,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "남은 횟수. max(0, limit − used)",
                            example = "2",
                            minimum = "0")
                    long remaining) {}
}
