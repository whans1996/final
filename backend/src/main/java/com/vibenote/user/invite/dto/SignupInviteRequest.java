package com.vibenote.user.invite.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 가입 초대 코드 만들기 (WP-3 AC6). */
@Schema(description = "가입 초대 코드 만들기 요청")
public record SignupInviteRequest(
        @Schema(description = "이름표 1~50자 (어디에 나눠 준 코드인지)", example = "12/24 발표 청중")
                @NotBlank(message = LABEL_MESSAGE)
                @Size(max = 50, message = LABEL_MESSAGE)
                String label,
        @Schema(description = "최대 사용 수 1~500", example = "50")
                @NotNull(message = MAX_USES_MESSAGE)
                @Min(value = 1, message = MAX_USES_MESSAGE)
                @Max(value = 500, message = MAX_USES_MESSAGE)
                Integer maxUses,
        @Schema(description = "유효 일수 1~30. 오늘 + 이 일수 날짜의 23:59:59(서울)까지 쓸 수 있다", example = "14")
                @NotNull(message = VALID_DAYS_MESSAGE)
                @Min(value = 1, message = VALID_DAYS_MESSAGE)
                @Max(value = 30, message = VALID_DAYS_MESSAGE)
                Integer validDays) {

    public static final String LABEL_MESSAGE = "이름표는 1~50자로 입력하세요.";
    public static final String MAX_USES_MESSAGE = "최대 사용 수는 1~500입니다.";
    public static final String VALID_DAYS_MESSAGE = "유효 일수는 1~30일입니다.";

    public SignupInviteRequest {
        label = label == null ? null : label.strip();
    }
}
