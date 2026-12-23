package com.vibenote.concept.ncs.dto;

import com.vibenote.concept.ncs.NcsUnit;
import io.swagger.v3.oas.annotations.media.Schema;

/** 능력단위 상세 (K-2a AC6). */
@Schema(description = "NCS 능력단위 상세")
public record NcsUnitResponse(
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
                        description = "능력단위 정의",
                        example = "서버프로그램 구현이란 애플리케이션 설계를 기반으로 개발에 필요한 환경을 구성하고 … 구현하는 능력이다.")
                String definition,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "대분류", example = "정보통신")
                String largeClass,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "중분류", example = "정보기술")
                String middleClass,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "소분류",
                        example = "정보기술개발")
                String smallClass,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "세분류",
                        example = "응용SW엔지니어링")
                String subClass,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 능력단위에 연결된 공개 카드 수",
                        example = "38")
                long conceptCount,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "출처")
                NcsSourceResponse source) {

    public static NcsUnitResponse from(NcsUnit u) {
        return new NcsUnitResponse(
                u.code(),
                u.name(),
                u.level(),
                u.definition(),
                u.largeClass(),
                u.middleClass(),
                u.smallClass(),
                u.subClass(),
                u.conceptCount(),
                NcsSourceResponse.of(u.syncedAt()));
    }
}
