package com.vibenote.analysis.full.dto;

import com.vibenote.analysis.full.Evidence;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 파일 간단 해설 (AX-1 AC8·AC10·AC26·AC27·AC32). */
@Schema(description = "파일 간단 해설 (AI가 모든 파일에 쓴 짧은 요약)")
public record FileDigestResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "203") long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        allowableValues = {"CODE", "TEST", "MIGRATION", "CONFIG"},
                        example = "TEST")
                String kind,
        @Schema(nullable = true, description = "역할 한 줄", example = "할 일 서비스의 생성·완료 규칙을 확인하는 테스트")
                String role,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "요약 2~3문장")
                String summary,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정해진 목록의 태그 0~3개")
                List<String> tags,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "요약에 쓴 이름 (코드에 있는 것만)")
                List<String> symbols,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "근거 줄 범위 (실존하는 것만)")
                List<Evidence> evidence,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "false면 요약 속 이름 일부를 코드에서 찾지 못함 → 화면 \"추정\"")
                boolean grounded,
        @Schema(nullable = true, description = "테스트가 검증하는 것 (TEST만)") String verifies,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "테스트 대상 경로 (TEST만, 인덱스에 있는 것만)")
                List<String> targets,
        @Schema(nullable = true, description = "마이그레이션이 만들거나 바꾼 테이블·열 (MIGRATION만)")
                List<String> schemaChange,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 파일을 대상으로 확인하는 테스트 (주인이 아니면 선별 파일만, AC26)")
                List<TestedBy> testedBy,
        @Schema(nullable = true, description = "기준 분석에서 내용이 달랐던 같은 경로 파일의 요약 (주인만, 없으면 null, AC32)")
                Previous previous) {

    @Schema(description = "이 파일을 확인하는 테스트")
    public record TestedBy(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "203") long fileId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            example = "backend/src/test/java/com/example/todo/TodoServiceTest.java")
                    String path,
            @Schema(nullable = true, description = "테스트가 검증하는 것", example = "할 일 생성 검증과 완료 처리")
                    String verifies) {}

    @Schema(description = "기준 분석의 이전 요약")
    public record Previous(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            example = "TodoServiceTest는 생성 검증만 확인합니다.")
                    String summary,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "41") long analysisId) {}
}
