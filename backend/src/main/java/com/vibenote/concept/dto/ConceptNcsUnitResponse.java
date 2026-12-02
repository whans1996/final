package com.vibenote.concept.dto;

import com.vibenote.concept.ncs.NcsUnitRef;
import io.swagger.v3.oas.annotations.media.Schema;

/** 카드 상세의 능력단위 칩 한 개 (K-2a AC9). 정의·출처는 능력단위 상세 API가 준다. */
@Schema(description = "카드에 연결된 NCS 능력단위")
public record ConceptNcsUnitResponse(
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
                        description = "세분류",
                        example = "응용SW엔지니어링")
                String subClass) {

    public static ConceptNcsUnitResponse from(NcsUnitRef u) {
        return new ConceptNcsUnitResponse(u.code(), u.name(), u.level(), u.subClass());
    }
}
