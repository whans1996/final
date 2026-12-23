package com.vibenote.notification;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.notification.dto.NotificationSettingsResponse;
import com.vibenote.notification.dto.UpdateNotificationSettingRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 알림 종류별 끄기 (WP-3 AC27·AC28, I11). 설정 화면(B)이 쓴다. */
@Tag(name = "회원")
@ApiResponse(
        responseCode = "401",
        description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@RestController
@RequestMapping("/api/users/me/notification-settings")
public class NotificationSettingsController {

    private final NotificationService notificationService;

    public NotificationSettingsController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Operation(summary = "내 알림 설정", description = "모든 알림 종류와 받는지(기본 true)를 준다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @GetMapping
    public NotificationSettingsResponse getSettings(@AuthenticationPrincipal AuthUser user) {
        return notificationService.settings(user.id());
    }

    @Operation(
            summary = "알림 종류 켜기·끄기",
            description = "끄면 그 뒤로 그 종류 알림이 만들어지지 않는다. 이미 받은 알림은 그대로다. 바뀐 전체 목록을 준다.")
    @ApiResponse(responseCode = "200", description = "바뀜")
    @ApiResponse(
            responseCode = "400",
            description = "모르는 종류·enabled 없음 (COMMON_400, details에 필드)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping
    public NotificationSettingsResponse updateSetting(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody UpdateNotificationSettingRequest request) {
        return notificationService.updateSetting(user.id(), request.type(), request.enabled());
    }
}
