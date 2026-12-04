package com.vibenote.analysis.dto;

import com.vibenote.analysis.AnalysisMapper.PreviewFileRow;
import io.swagger.v3.oas.annotations.media.Schema;

/** 공개하면 남에게 보일 선별 파일 하나 (WP-1 AC7). */
@Schema(description = "공개 전 미리보기의 파일 한 줄")
public record VisibilityPreviewFileResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 ID", example = "101")
                long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "저장소 안 경로",
                        example = "src/main/resources/application.yml")
                String path,
        @Schema(nullable = true, description = "레이어", example = "config") String layer,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내용에서 가린 값([REDACTED]) 수",
                        example = "2")
                int redactedCount) {

    public static VisibilityPreviewFileResponse from(PreviewFileRow row) {
        return new VisibilityPreviewFileResponse(
                row.id(), row.path(), row.layer(), row.redactedCount());
    }
}
