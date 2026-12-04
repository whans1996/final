package com.vibenote.team.dto;

import com.vibenote.team.ShareLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 내 팀 공개 수준 바꾸기 (WP-1 T1 AC12). */
@Schema(description = "팀 공개 수준 변경 요청")
public record ShareLevelRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "DETAIL(자세히: 내 점수가 팀원에게 보임) · SUMMARY(합계만: 팀 합계에만 들어감) · HIDDEN(숨김:"
                                        + " 합계에서도 빠짐)",
                        example = "SUMMARY")
                @NotNull(message = "공개 수준을 골라 주세요.")
                ShareLevel shareLevel) {}
