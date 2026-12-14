package com.vibenote.showcase.dto;

import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.common.Level;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.showcase.domain.PublicAnalysisRow;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 공개 분석 목록 항목 (WP-13a AC16). 파일 원문·메모·커밋 SHA·비밀 링크는 담지 않는다. */
@Schema(description = "공개 분석 목록 항목")
public record PublicAnalysisItemResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "41")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "제목 (비었으면 프로젝트 이름)",
                        example = "RealWorld 블로그 백엔드")
                String title,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "프로젝트 이름",
                        example = "spring-boot-realworld")
                String projectName,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "설명 수준",
                        example = "JUNIOR")
                Level level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "개요 요약 앞 140자 (넘으면 잘라 … 를 붙인다). 개요가 없으면 null",
                        example = "RealWorld 명세를 따르는 블로그 플랫폼 백엔드로…")
                String summary,
        @ArraySchema(
                        maxItems = 3,
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "개요 기술 스택 앞 3개. 없으면 빈 배열"))
                List<String> techStack,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "개념 카드 수", example = "9")
                int conceptCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 요청 시각 (Asia/Seoul)",
                        example = "2026-12-05T21:10:00+09:00")
                OffsetDateTime createdAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "주인")
                PublicAnalysisOwnerResponse owner) {

    static final int SUMMARY_LIMIT = 140;
    static final int STACK_LIMIT = 3;

    public static PublicAnalysisItemResponse from(PublicAnalysisRow row) {
        AnalysisOverview overview = row.getOverview();
        String summary = overview == null ? null : cut(overview.summary());
        List<String> stack =
                overview == null || overview.techStack() == null
                        ? List.of()
                        : overview.techStack().stream().limit(STACK_LIMIT).toList();
        return new PublicAnalysisItemResponse(
                row.getId(),
                row.getTitle(),
                row.getProjectName(),
                row.getLevel(),
                summary,
                stack,
                row.getConceptCount(),
                row.getCreatedAt() == null
                        ? null
                        : row.getCreatedAt().atZone(ClockConfig.ZONE).toOffsetDateTime(),
                new PublicAnalysisOwnerResponse(row.getOwnerId(), row.getOwnerNickname()));
    }

    private static String cut(String text) {
        if (text == null) return null;
        int length = text.codePointCount(0, text.length());
        if (length <= SUMMARY_LIMIT) return text;
        return text.substring(0, text.offsetByCodePoints(0, SUMMARY_LIMIT)) + "…";
    }
}
