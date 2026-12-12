package com.vibenote.analysis.version;

import com.vibenote.common.Level;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 이번 버전에서 바뀐 부분 (P-1b AC8·AC9). 기준 분석이 없으면 base는 null, 개수는 0, 목록은 비어 있다. */
@Schema(description = "이번 버전에서 바뀐 부분")
public record AnalysisChangesResponse(
        @Schema(nullable = true, description = "비교한 기준 버전. 기준 분석이 없으면(첫 분석·다른 수준만 있음) null")
                Base base,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "개수 요약") Summary summary,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "새 파일·바뀐 파일. 선별 파일 먼저 중요도 내림차순, 그다음 경로 오름차순")
                List<ChangedFile> files,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기준에만 있던(지워진) 경로. 경로 오름차순 최대 200개")
                List<String> removedPaths,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "지워진 경로가 200개를 넘어 잘렸는지",
                        example = "false")
                boolean removedPathsTruncated,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이번 버전에서 새로 연결된 개념 카드 (숨긴 카드 제외)")
                List<NewConcept> newConcepts,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "비교 기준으로 고를 수 있는 이전 분석: 같은 프로젝트에서 이 분석보다 먼저 요청한 내 DONE 분석, 최신순"
                                        + " (WP-11 AC16)")
                List<BaseOption> bases) {

    static AnalysisChangesResponse empty(List<BaseOption> bases) {
        return new AnalysisChangesResponse(
                null, new Summary(0, 0, 0, 0, 0, 0), List.of(), List.of(), false, List.of(), bases);
    }

    @Schema(description = "고를 수 있는 이전 분석")
    public record BaseOption(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "분석 ID",
                            example = "31")
                    long analysisId,
            @Schema(description = "버전 번호", example = "1", nullable = true) Integer versionNumber,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "수준",
                            example = "JUNIOR")
                    Level level,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "요청 시각",
                            example = "2026-12-05T09:30:00+09:00")
                    OffsetDateTime createdAt) {}

    @Schema(description = "비교한 기준 버전")
    public record Base(
            @Schema(
                            description = "기준 분석 ID. 기준 분석을 지금 삭제했으면 null",
                            example = "120",
                            nullable = true)
                    Long analysisId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "기준 버전 ID",
                            example = "30")
                    long versionId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "기준 버전 번호",
                            example = "1")
                    int versionNumber,
            @Schema(
                            description = "커밋 SHA (40자)",
                            example = "9f2c4e1a7b3d5f60812c9e4a1b2c3d4e5f607182",
                            nullable = true)
                    String commitSha,
            @Schema(description = "커밋 메시지 첫 줄", example = "feat: 할 일 목록", nullable = true)
                    String commitMessage,
            @Schema(description = "커밋 시각", example = "2026-11-27T09:40:00+09:00", nullable = true)
                    OffsetDateTime committedAt) {}

    @Schema(description = "개수 요약 (파일 수는 인덱스 전체 기준, 설명 수는 선별 파일 기준)")
    public record Summary(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "새 파일 수",
                            example = "3")
                    int added,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "바뀐 파일 수",
                            example = "2")
                    int modified,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "지워진 파일 수",
                            example = "1")
                    int removed,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "안 바뀐 파일 수",
                            example = "112")
                    int unchanged,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "기준 분석에서 이어받은 설명 수",
                            example = "25")
                    int reusedExplanations,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "이번에 새로 만든 설명 수",
                            example = "5")
                    int newExplanations) {}

    @Schema(description = "새 파일·바뀐 파일")
    public record ChangedFile(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "파일 ID",
                            example = "9012")
                    long fileId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "경로",
                            example = "src/main/java/com/octo/todo/auth/JwtProvider.java")
                    String path,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "ADDED 새 파일, MODIFIED 바뀐 파일 (UNCHANGED는 목록에 없다)",
                            allowableValues = {"ADDED", "MODIFIED"},
                            example = "ADDED")
                    ChangeType change,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "설명 대상으로 선별됨",
                            example = "true")
                    boolean selected,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "기준 분석의 설명을 이어받음 (새·바뀐 파일은 늘 false)",
                            example = "false")
                    boolean explanationReused,
            @Schema(
                            description = "한 줄 역할. 선별되지 않았거나 설명이 없으면 null",
                            example = "JWT 발급·검증",
                            nullable = true)
                    String role) {}

    @Schema(description = "이번 버전에서 새로 연결된 개념 카드")
    public record NewConcept(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "카드 ID",
                            example = "41")
                    long conceptId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "카드 이름",
                            example = "JWT")
                    String name,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "카테고리",
                            example = "security")
                    String category,
            @Schema(description = "개념이 쓰인 파일 ID", example = "9012", nullable = true) Long fileId,
            @Schema(description = "줄 범위", example = "L12-L40", nullable = true) String lineHint,
            @Schema(description = "그 코드에서 쓰인 방식", example = "로그인 성공 시 토큰을 발급한다", nullable = true)
                    String contextNote) {}
}
