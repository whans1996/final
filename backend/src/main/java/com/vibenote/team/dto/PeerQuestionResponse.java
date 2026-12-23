package com.vibenote.team.dto;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.team.domain.PeerQuestion;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/** 피어 질문 한 건 (WP-10 AC23·AC24). */
@Schema(description = "피어 질문")
public record PeerQuestionResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "질문 ID", example = "31")
                long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "보낸 사람")
                TeamMemberRefResponse from,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "받은 사람")
                TeamMemberRefResponse to,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문",
                        example = "TeamService.leave에서 왜 FOR UPDATE를 썼나요?")
                String question,
        @Schema(nullable = true, description = "관련 팀 프로젝트 ID", example = "12") Long projectId,
        @Schema(nullable = true, description = "관련 폴더", example = "backend/team") String path,
        @Schema(
                        nullable = true,
                        description = "답 (아직 없으면 null)",
                        example = "동시에 가입하면 10명을 넘을 수 있어서 팀 행을 잠갔어요.")
                String answer,
        @Schema(
                        nullable = true,
                        description = "처음 답한 시각 (아직 없으면 null)",
                        example = "2026-12-08T11:00:00+09:00")
                OffsetDateTime answeredAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "보낸 시각",
                        example = "2026-12-08T10:00:00+09:00")
                OffsetDateTime createdAt) {

    public static PeerQuestionResponse of(PeerQuestion row) {
        return new PeerQuestionResponse(
                row.getId(),
                new TeamMemberRefResponse(row.getFromUserId(), row.getFromNickname()),
                new TeamMemberRefResponse(row.getToUserId(), row.getToNickname()),
                row.getQuestion(),
                row.getProjectId(),
                row.getPath(),
                row.getAnswer(),
                offset(row.getAnsweredAt()),
                offset(row.getCreatedAt()));
    }

    private static OffsetDateTime offset(LocalDateTime at) {
        return at == null ? null : at.atZone(ClockConfig.ZONE).toOffsetDateTime();
    }
}
