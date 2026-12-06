package com.vibenote.user.invite.dto;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.user.invite.SignupInviteMapper.SignupInvite;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/** 가입 초대 코드 (WP-3 AC6). 원문 {@code code}는 만든 응답에만 있고 목록에서는 null이다. */
@Schema(description = "가입 초대 코드")
public record SignupInviteResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "초대 코드 ID",
                        example = "3")
                long id,
        @Schema(
                        nullable = true,
                        description = "원문 코드. 만들 때 한 번만 주고 서버에는 해시만 남는다. 목록에서는 null",
                        example = "K7QM-X4RT-9PWA")
                String code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이름표",
                        example = "12/24 발표 청중")
                String label,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "최대 사용 수",
                        example = "50")
                int maxUses,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "가입에 쓴 수", example = "0")
                int usedCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 시각까지 쓸 수 있다",
                        example = "2026-12-26T23:59:59+09:00")
                OffsetDateTime expiresAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "취소했는지",
                        example = "false")
                boolean revoked,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "만든 시각",
                        example = "2026-12-12T10:00:00+09:00")
                OffsetDateTime createdAt) {

    public static SignupInviteResponse of(SignupInvite invite, String code) {
        return new SignupInviteResponse(
                invite.id(),
                code,
                invite.label(),
                invite.maxUses(),
                invite.usedCount(),
                offset(invite.expiresAt()),
                invite.revokedAt() != null,
                offset(invite.createdAt()));
    }

    private static OffsetDateTime offset(LocalDateTime time) {
        return time.atZone(ClockConfig.ZONE).toOffsetDateTime();
    }
}
