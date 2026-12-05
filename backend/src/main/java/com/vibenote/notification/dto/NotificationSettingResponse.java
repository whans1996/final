package com.vibenote.notification.dto;

import com.vibenote.notification.NotificationType;
import io.swagger.v3.oas.annotations.media.Schema;

/** 알림 종류 하나의 켜짐 여부 (WP-3 AC27). */
@Schema(description = "알림 종류별 설정")
public record NotificationSettingResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "알림 종류",
                        example = "FOLLOW")
                NotificationType type,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "받는지. 기본 true",
                        example = "true")
                boolean enabled) {}
