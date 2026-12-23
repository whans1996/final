package com.vibenote.concept.ncs.dto;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.concept.ncs.NcsSource;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/** 능력단위의 출처 표기 (DS-10). 화면은 이 값으로 "출처: 한국산업인력공단 NCS, 공공데이터포털"을 보인다. */
@Schema(description = "NCS 능력단위 출처")
public record NcsSourceResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "제공 기관",
                        example = NcsSource.PROVIDER)
                String provider,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "데이터셋",
                        example = NcsSource.DATASET)
                String dataset,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "데이터셋 주소",
                        example = NcsSource.URL)
                String url,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이용 허락 범위",
                        example = NcsSource.LICENSE)
                String license,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 능력단위를 받은 시각 (스냅샷 또는 관리자 동기화)",
                        example = "2026-12-02T16:50:07+09:00")
                OffsetDateTime syncedAt) {

    public static NcsSourceResponse of(LocalDateTime syncedAt) {
        return new NcsSourceResponse(
                NcsSource.PROVIDER,
                NcsSource.DATASET,
                NcsSource.URL,
                NcsSource.LICENSE,
                syncedAt == null ? null : syncedAt.atZone(ClockConfig.ZONE).toOffsetDateTime());
    }
}
