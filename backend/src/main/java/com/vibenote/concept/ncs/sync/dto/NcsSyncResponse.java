package com.vibenote.concept.ncs.sync.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 관리자 NCS 동기화 결과 (K-2a AC10). {@code created + updated + unchanged = fetched}. */
@Schema(description = "NCS 능력단위 동기화 결과")
public record NcsSyncResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "받은 능력단위 수 (개발 6종 세분류·구버전 제외로 거른 뒤)",
                        example = "91")
                int fetched,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "새로 넣은 수", example = "0")
                int created,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내용이 바뀐 수",
                        example = "2")
                int updated,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "그대로인 수", example = "89")
                int unchanged) {}
