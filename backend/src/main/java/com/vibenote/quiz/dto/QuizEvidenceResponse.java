package com.vibenote.quiz.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 문항 근거의 내 코드 위치 (NU-3 AC1·AC2). 저장된 근거 인용({@code quiz_questions.evidence})을 그 분석의 같은 경로 파일 원문에서 찾은
 * 결과다. 경로가 분석 파일에 없으면 이 객체 대신 null이 온다.
 */
@Schema(description = "문항 근거 코드 위치")
public record QuizEvidenceResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "근거 파일 경로",
                        example = "src/main/java/com/studymate/study/StudyService.java")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "근거 인용 (원문 1~5줄, 줄 앞 번호를 뗀 것)",
                        example = "studyMapper.insert(study);")
                String quote,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그 분석에서 같은 경로의 파일 ID",
                        example = "412")
                long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "원문에서 인용을 찾은 첫 줄 (1부터). 원문에서 못 찾으면 null",
                        example = "31")
                Integer startLine,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "인용의 끝 줄. startLine이 null이면 null",
                        example = "31")
                Integer endLine) {}
