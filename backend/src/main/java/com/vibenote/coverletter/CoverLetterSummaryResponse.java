package com.vibenote.coverletter;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.Map;

/** 확인 기록 목록 항목 (AC9). 원문·주장 요약은 없다. */
@Schema(description = "자소서 확인 기록 항목")
public record CoverLetterSummaryResponse(
        @Schema(description = "검증 ID", example = "31") long id,
        @Schema(description = "종류", example = "CHECK") CoverLetterMode mode,
        @Schema(description = "처리 상태", example = "DONE") CoverLetterStatus status,
        @Schema(description = "나눈 문장 수 (MATERIAL은 0)", example = "3") int sentenceCount,
        @Schema(
                        description = "라벨별 문장 수 (CONFIRMED·PARTIAL·NOT_FOUND·NOT_CODE 키가 늘 있다)",
                        example = "{\"CONFIRMED\":1,\"PARTIAL\":1,\"NOT_FOUND\":0,\"NOT_CODE\":1}")
                Map<CoverLetterLabel, Integer> labelCounts,
        @Schema(description = "원문을 저장했는지", example = "false") boolean originalSaved,
        @Schema(description = "요청 시각 (Asia/Seoul)", example = "2026-12-08T10:12:00+09:00")
                OffsetDateTime requestedAt) {}
