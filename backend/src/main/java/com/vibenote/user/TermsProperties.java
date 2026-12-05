package com.vibenote.user;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 이용 안내·개인정보 처리 방침 고지 버전 ({@code app.terms.version}, docs/specs/WP-3-account-notice.md AC4·AC9). FE
 * {@code /terms} 본문을 바꾸면 이 값(날짜)도 올린다. 가입 요청의 {@code termsVersion}이 다르면 거절한다.
 */
@ConfigurationProperties("app.terms")
public record TermsProperties(@DefaultValue("2026-12-07") String version) {}
