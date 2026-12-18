package com.vibenote.reviewplan.dto;

import com.vibenote.concept.dto.ConceptAppearanceResponse;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 오늘 복습 카드의 "내 코드" 위치 (NU-3 AC3). 이 개념이 내 분석에 나온 가장 최근 분석의 첫 위치이고, 줄은 F-10 등장 위치와 같은 규칙(줄 범위가 파일 안일
 * 때만)으로 준다.
 */
@Schema(description = "이 개념이 내 코드에 나온 가장 최근 위치")
public record MyCodeResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "31")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 제목 (없으면 프로젝트 이름, 둘 다 없으면 \"제목 없는 분석\")",
                        example = "studymate")
                String analysisTitle,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "등장한 파일 ID (파일을 특정하지 못했으면 null)",
                        example = "412")
                Long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "등장한 파일 경로 (fileId가 null이면 null)",
                        example = "src/main/java/com/studymate/auth/JwtProvider.java")
                String filePath,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "첫 줄 (1부터). 줄 범위가 그 파일 안일 때만, 아니면 null",
                        example = "24")
                Integer startLine,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "끝 줄. startLine이 null이면 null",
                        example = "40")
                Integer endLine) {

    public static MyCodeResponse from(ConceptAppearanceResponse at) {
        return new MyCodeResponse(
                at.analysisId(),
                at.analysisTitle(),
                at.fileId(),
                at.filePath(),
                at.startLine(),
                at.endLine());
    }
}
