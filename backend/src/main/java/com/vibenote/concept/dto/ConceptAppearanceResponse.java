package com.vibenote.concept.dto;

import com.vibenote.analysis.EvidenceGrade;
import com.vibenote.analysis.concept.ConceptLocation;
import com.vibenote.analysis.concept.ConceptLocationGrader;
import com.vibenote.concept.domain.ConceptAppearance;
import io.swagger.v3.oas.annotations.media.Schema;

/** 로그인 회원의 분석에서 이 카드가 나온 위치 (F-10 AC3). */
@Schema(description = "내 코드에서 이 개념이 등장한 위치")
public record ConceptAppearanceResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "31")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 제목 (없으면 프로젝트 이름, 둘 다 없으면 \"제목 없는 분석\")",
                        example = "쇼핑몰 과제")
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
                        example = "src/main/java/com/shop/security/JwtProvider.java")
                String filePath,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "줄 위치 힌트",
                        example = "L24-L40")
                String lineHint,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "이 코드에서 개념이 쓰인 맥락",
                        example = "로그인 성공 시 토큰을 만든다")
                String contextNote,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "lineHint 첫 줄 (WP-5 AC3). 줄 범위가 그 파일 안일 때만, 아니면 null",
                        example = "24")
                Integer startLine,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "lineHint 끝 줄. startLine이 null이면 null",
                        example = "40")
                Integer endLine,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "위치 근거 등급 (WP-5 AC3). 줄 범위가 파일 안이면 CODE, 그 밖은 AI",
                        example = "CODE")
                EvidenceGrade grade) {

    static final String UNTITLED = "제목 없는 분석";

    public static ConceptAppearanceResponse from(ConceptAppearance row) {
        String title = row.getAnalysisTitle();
        ConceptLocation at = ConceptLocationGrader.grade(row.getLineHint(), row.getLineCount());
        return new ConceptAppearanceResponse(
                row.getAnalysisId(),
                title == null || title.isBlank() ? UNTITLED : title,
                row.getFileId(),
                row.getFilePath(),
                row.getLineHint(),
                row.getContextNote(),
                at.startLine(),
                at.endLine(),
                at.grade());
    }
}
