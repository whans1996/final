package com.vibenote.concept.ncs.dto;

import com.vibenote.concept.ncs.NcsUnit;
import io.swagger.v3.oas.annotations.media.Schema;

/** 능력단위 목록 한 항목 (K-2a AC5). */
@Schema(description = "NCS 능력단위 요약")
public record NcsUnitSummaryResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 능력단위 코드",
                        example = "2001020211_23v6")
                String code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "능력단위 이름",
                        example = "서버프로그램 구현")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 수준 1~8",
                        example = "5")
                int level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "세분류 (개발 6종)",
                        example = "응용SW엔지니어링")
                String subClass,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 능력단위에 연결된 공개 카드 수",
                        example = "38")
                long conceptCount) {

    public static NcsUnitSummaryResponse from(NcsUnit u) {
        return new NcsUnitSummaryResponse(
                u.code(), u.name(), u.level(), u.subClass(), u.conceptCount());
    }
}
