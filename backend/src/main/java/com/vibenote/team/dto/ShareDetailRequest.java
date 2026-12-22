package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** "자세히 공유" 켜기·끄기 (FR-1h AC91). */
@Schema(description = "자세히 공유 설정")
public record ShareDetailRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "true면 팀원별 비교에 내 값이 보인다 (공개 수준 DETAIL). false면 합계만(SUMMARY, 숨김이면"
                                        + " 그대로)",
                        example = "true")
                @NotNull(message = "켤지 끌지 골라 주세요.")
                Boolean enabled) {}
