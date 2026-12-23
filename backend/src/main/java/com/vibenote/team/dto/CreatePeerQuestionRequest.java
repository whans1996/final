package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 팀원에게 질문 보내기 (WP-10 AC21·AC22). 검증은 멤버 확인 뒤 Service가 한다. */
@Schema(description = "피어 질문 보내기 요청")
public record CreatePeerQuestionRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "받을 팀원 ID",
                        example = "5")
                @NotNull(message = "질문을 받을 팀원을 골라 주세요.")
                Long toUserId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문 (1~500자)",
                        example = "TeamService.leave에서 왜 FOR UPDATE를 썼나요?")
                @NotBlank(message = "질문을 입력해 주세요.")
                @Size(max = 500, message = "질문은 500자 이하로 입력해 주세요.")
                String question,
        @Schema(nullable = true, description = "관련 팀 프로젝트 ID (선택)", example = "12") Long projectId,
        @Schema(nullable = true, description = "관련 폴더 (선택, 300자 이하)", example = "backend/team")
                @Size(max = 300, message = "폴더 경로는 300자 이하로 입력해 주세요.")
                String path) {}
