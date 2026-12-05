package com.vibenote.auth.dto;

import com.vibenote.user.dto.SignupRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** 비밀번호 변경 (WP-3 AC17). 새 비밀번호 규칙은 가입(F-01)과 같다. */
@Schema(description = "비밀번호 변경 요청")
public record ChangePasswordRequest(
        @Schema(description = "현재 비밀번호", example = "vibe1234") @NotBlank(message = CURRENT_MESSAGE)
                String currentPassword,
        @Schema(
                        description =
                                "새 비밀번호. 8~64자의 ASCII 영문·숫자·특수문자(공백 포함), 영문과 숫자를 각각 1자 이상. 현재와 달라야"
                                        + " 한다",
                        example = "newVibe5678")
                @NotNull(message = SignupRequest.PASSWORD_MESSAGE)
                @Pattern(
                        regexp = SignupRequest.PASSWORD_PATTERN,
                        message = SignupRequest.PASSWORD_MESSAGE)
                String newPassword) {

    public static final String CURRENT_MESSAGE = "현재 비밀번호를 입력하세요.";
    public static final String SAME_MESSAGE = "현재 비밀번호와 다른 비밀번호를 입력하세요.";
}
