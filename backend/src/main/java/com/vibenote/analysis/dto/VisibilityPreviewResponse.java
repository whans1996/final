package com.vibenote.analysis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 공개 전 미리보기 (WP-1 AC7, 결정 9). 공개하면 남·비회원에게 보일 선별 파일과, 보이지 않는 선별 밖 파일 수. */
@Schema(description = "공개 전 미리보기")
public record VisibilityPreviewResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "남에게 보일 선별 파일 (선별 순서)")
                List<VisibilityPreviewFileResponse> files,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "남에게 보이지 않는 선별 밖 파일 수",
                        example = "5")
                int hiddenFileCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "보일 파일들에서 가린 값([REDACTED])의 합",
                        example = "2")
                int redactedCount) {}
