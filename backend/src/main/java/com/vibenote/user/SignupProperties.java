package com.vibenote.user;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 가입 초대 코드 설정 ({@code app.signup.*}, docs/specs/WP-3-account-notice.md AC5).
 *
 * @param inviteRequired 가입에 초대 코드가 필요한지. 기본 false(12-23부터 누구나 가입). 가입을 다시 막아야 하면 {@code
 *     SIGNUP_INVITE_REQUIRED=true}로 켠다
 */
@ConfigurationProperties("app.signup")
public record SignupProperties(@DefaultValue("false") boolean inviteRequired) {}
