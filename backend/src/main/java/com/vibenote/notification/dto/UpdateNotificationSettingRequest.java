package com.vibenote.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 알림 종류 하나 켜기·끄기 (WP-3 AC28). type은 모르는 값도 {@code details.type}으로 알려 주려고 문자열로 받는다 (enum이면 본문 파싱 자체가
 * 실패한다).
 */
@Schema(description = "알림 종류 켜기·끄기 요청")
public record UpdateNotificationSettingRequest(
        @Schema(description = "알림 종류 (NotificationType)", example = "FOLLOW")
                @NotBlank(message = TYPE_MESSAGE)
                String type,
        @Schema(description = "받을지", example = "false") @NotNull(message = ENABLED_MESSAGE)
                Boolean enabled) {

    public static final String TYPE_MESSAGE = "알 수 없는 알림 종류입니다.";
    public static final String ENABLED_MESSAGE = "켤지 끌지 정해 주세요.";
}
