package com.vibenote.coverletter;

import io.swagger.v3.oas.annotations.media.Schema;

/** 자소서 면접 질문 만들기 접수 (202, FR-1f AC67). */
@Schema(description = "자소서 면접 질문 만들기 접수")
public record CoverLetterQuestionsAcceptedResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "검증 ID", example = "31")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문 만들기 상태 (접수 직후 PENDING)",
                        example = "PENDING")
                CoverLetterQuestionStatus questionStatus) {}
