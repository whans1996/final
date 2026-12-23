package com.vibenote.analysis.selfexplain;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 그 파일의 내 설명 (지운 것 빼고 최근 순 5개, AX-1 AC39). */
@Schema(description = "그 파일의 내 설명 목록")
public record FileSelfExplanationListResponse(
        @Schema(description = "최근 요청 순, 최대 5개") List<FileSelfExplanationResponse> items) {}
