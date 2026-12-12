package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.Schema;

/** 면접 질문에 보내는 내 답 (I-1b 3절). 길이는 앞뒤 공백을 뗀 뒤 서비스가 검사한다 (AC6). */
@Schema(description = "면접 답")
public record InterviewAnswerRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 답. 앞뒤 공백을 뗀 뒤 10~2,000자",
                        example = "ArticleService가 @Transactional로 글 저장과 태그 연결을 한 번에 처리합니다.")
                String answer,
        @Schema(
                        description = "꼬리 질문에 답할 때 그 꼬리 질문을 낳은 내 답 ID (같은 질문의 DONE 답, 깊이 1)",
                        example = "901",
                        nullable = true)
                Long followUpOf,
        @Schema(description = "답을 쓰는 데 걸린 초 (0~3600, 타이머를 켰을 때)", example = "95", nullable = true)
                Integer elapsedSeconds) {}
