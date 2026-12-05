package com.vibenote.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 알림 종류별 설정 전체 (WP-3 AC27). 모든 종류가 enum 순서로 온다. */
@Schema(description = "알림 종류별 설정 전체")
public record NotificationSettingsResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "모든 알림 종류")
                List<NotificationSettingResponse> settings) {}
