package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.Schema;

/** 면접 질문에 보내는 내 답 (I-1b 3절). 길이는 앞뒤 공백을 뗀 뒤 서비스가 검사한다 (AC6). */
@Schema(description = "면접 답")
public record InterviewAnswerRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 답. 앞뒤 공백을 뗀 뒤 10~2,000자",
                        example = "ArticleService가 @Transactional로 글 저장과 태그 연결을 한 번에 처리합니다.")
                String answer) {}
