package com.vibenote.analysis.dto;

import com.vibenote.analysis.domain.AnalysisFile;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 분석 파일 하나 (F-06 AC11, F-27b AC5 학습 필드). 키·비밀 설정값은 저장 전에 [REDACTED]로 가려져 있다. */
@Schema(description = "분석 파일 (코드 포함)")
public record AnalysisFileResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 ID", example = "101")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "프로젝트 루트 기준 경로",
                        example = "src/main/java/com/example/todo/TodoController.java")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "레이어",
                        example = "controller",
                        allowableValues = {
                            "controller",
                            "service",
                            "mapper",
                            "vue",
                            "js",
                            "config",
                            "domain",
                            "other",
                            "test",
                            "migration",
                            "deploy",
                            "doc"
                        })
                String layer,
        @Schema(description = "한 줄 역할. 설명을 만들지 못했으면 null", nullable = true) String role,
        @Schema(description = "파일 설명. 설명을 만들지 못했으면 null", nullable = true) String summary,
        @Schema(
                        description =
                                "왜 이렇게 썼나 (수준별 난이도, F-27b). 설명을 만들지 못했거나 근거가 없거나 V21 이전 분석이면 null",
                        nullable = true,
                        example =
                                "쓰기와 읽기를 서로 다른 서비스로 나눠 조회 쪽은 화면에 맞는 형태를 MyBatis로 바로 만들고, 쓰기 쪽은 도메인"
                                        + " 규칙에 집중하게 했습니다.")
                String whyThisWay,
        @Schema(
                        description = "이 파일을 읽을 때 흔한 오해 한 가지 (F-27b). 근거가 없거나 V21 이전 분석이면 null",
                        nullable = true,
                        example =
                                "@AuthenticationPrincipal이 붙은 매개변수가 항상 채워진다고 생각하기 쉽지만, 로그인하지 않은"
                                        + " 요청이면 null이 들어옵니다.")
                String commonMisconception,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "코드 내용",
                        example = "package com.example.todo;\n")
                String content,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 때 설명 대상으로 선별됨 (F-26a). false면 인덱스에만 있는 파일 (F-28b)",
                        example = "true")
                boolean selected,
        @Schema(
                        description = "요청 시 설명 상태 (F-28b). 요청한 적 없거나 분석 파이프라인이 만든 설명이면 null",
                        nullable = true,
                        allowableValues = {"PENDING", "DONE", "FAILED"})
                String explainStatus,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "AI가 앞부분만 읽고 설명했는지 (WP-4 C3). 선별 파일의 원문이 파일당 프롬프트 상한(6,000자)보다 길면"
                                        + " true. 선별 밖 파일은 항상 false",
                        example = "false")
                boolean truncated,
        @Schema(
                        description = "AI가 읽은 앞부분 글자 수 (WP-4 C3). truncated가 아니면 null",
                        example = "6000",
                        nullable = true)
                Integer aiReadChars,
        @Schema(
                        description =
                                "해설 출처 (UX-8a AC19). 전체 실행이 만든 선별 밖 파일 해설이면 FULL_RUN, 그 밖에는 null",
                        nullable = true,
                        allowableValues = {"FULL_RUN"})
                String explanationSource,
        @ArraySchema(
                        schema = @Schema(example = "sendMail"),
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description =
                                                "설명(다른 수준 포함)의 백틱 이름 가운데 프로젝트 코드에서 찾지 못한 것 (TR-1"
                                                        + " AC7). 화면은 \"추정\"을 붙인다. 없으면 빈 배열"))
                List<String> unverifiedNames) {

    /**
     * @param maxFileChars 파일당 프롬프트 상한 ({@code explain.max-file-chars}, WP-4 AC18)
     * @param unverifiedNames 설명 속 이름 가운데 코드에 없는 것 (TR-1 AC7)
     */
    public static AnalysisFileResponse from(
            AnalysisFile f, int maxFileChars, List<String> unverifiedNames) {
        boolean truncated = AnalysisFileSummaryResponse.isTruncated(f, maxFileChars);
        return new AnalysisFileResponse(
                f.getId(),
                f.getPath(),
                f.getLayer(),
                f.getRole(),
                f.getSummary(),
                f.getWhyThisWay(),
                f.getCommonMisconception(),
                f.getContent(),
                f.isSelected(),
                f.getExplainStatus(),
                truncated,
                truncated ? maxFileChars : null,
                f.getExplainSource(),
                unverifiedNames);
    }
}
