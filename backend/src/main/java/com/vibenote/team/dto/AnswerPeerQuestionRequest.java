package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 받은 질문에 답하기·고치기 (WP-10 AC23). 검증은 멤버 확인 뒤 Service가 한다. */
@Schema(description = "피어 질문 답 요청")
public record AnswerPeerQuestionRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "답 (1~2000자)",
                        example = "동시에 가입하면 10명을 넘을 수 있어서 팀 행을 잠갔어요.")
                @NotBlank(message = "답을 입력해 주세요.")
                @Size(max = 2000, message = "답은 2000자 이하로 입력해 주세요.")
                String answer) {}
