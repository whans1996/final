package com.vibenote.user;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 가입 초대 코드 설정 ({@code app.signup.*}, docs/specs/WP-3-account-notice.md AC5).
 *
 * @param inviteRequired 가입에 초대 코드가 필요한지. 기본 true, local·통합 테스트는 false로 끈다. prod에서 false면 {@code
 *     ProdProfileGuard}가 기동을 거부한다
 */
@ConfigurationProperties("app.signup")
public record SignupProperties(@DefaultValue("true") boolean inviteRequired) {}
