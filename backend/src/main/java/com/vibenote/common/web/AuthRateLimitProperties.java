package com.vibenote.common.web;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code /api/auth/*} 같은 IP 요청 한도 ({@code rate-limit.auth.*}, docs/specs/WP-2-deploy-base.md
 * AC17·AC18, A4).
 *
 * @param enabled 끄면 제한하지 않는다 (통합 테스트는 끄고 {@code AuthRateLimitFilterTest}만 켠다)
 * @param maxKeys 기억하는 (경로, IP) 항목 상한. 차면 끝난 창부터, 그래도 차면 가장 오래된 창을 지운다
 * @param rules 경로 마지막 부분(login·signup·refresh·logout)별 한도. 없는 경로는 제한하지 않는다
 */
@ConfigurationProperties("rate-limit.auth")
public record AuthRateLimitProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("10000") int maxKeys,
        @DefaultValue Map<String, Rule> rules) {

    /**
     * @param requests 창 하나에 받는 요청 수
     * @param window 고정 창 길이
     */
    public record Rule(int requests, Duration window) {}
}
