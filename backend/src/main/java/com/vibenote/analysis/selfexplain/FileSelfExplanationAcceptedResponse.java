package com.vibenote.analysis.selfexplain;

import com.vibenote.concept.selfexplain.SelfExplanationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

/** 파일 단위 첨삭 접수 (202, AX-1 AC35). */
@Schema(description = "파일 단위 첨삭 접수")
public record FileSelfExplanationAcceptedResponse(
        @Schema(description = "설명 ID", example = "9") long id,
        @Schema(description = "처리 상태 (접수 직후 PENDING)", example = "PENDING")
                SelfExplanationStatus status) {}
