package com.vibenote.common.web;

import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.exception.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;
import tools.jackson.databind.ObjectMapper;

/**
 * 로그인·가입·토큰 재발급·로그아웃 무차별 대입 막기 (docs/specs/WP-2-deploy-base.md AC17·AC18, A4). {@code
 * /api/auth/<이름>}만 보고 그 밖의 경로는 제한하지 않는다 (결정 35: 분석은 하루 한도가 있고 가입은 여기서 IP당 한도로 막는다).
 *
 * <p>IP는 {@code request.getRemoteAddr()}다. prod는 {@code server.forward-headers-strategy: native}라
 * Caddy가 붙인 {@code X-Forwarded-For}의 클라이언트 주소가 된다 (AC7). 넘으면 429 {@code COMMON_429}와 {@code
 * Retry-After}(초)를 준다.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    static final String PREFIX = "/api/auth/";

    private final AuthRateLimitProperties properties;
    private final FixedWindowRateLimiter limiter;
    private final ObjectMapper objectMapper;

    public AuthRateLimitFilter(
            AuthRateLimitProperties properties, Clock clock, ObjectMapper objectMapper) {
        this.properties = properties;
        this.limiter = new FixedWindowRateLimiter(clock, properties.maxKeys());
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.enabled() || rule(request) == null;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String name = name(request);
        AuthRateLimitProperties.Rule rule = properties.rules().get(name);
        FixedWindowRateLimiter.Decision decision =
                limiter.tryAcquire(
                        name + "|" + request.getRemoteAddr(), rule.requests(), rule.window());
        if (decision.allowed()) {
            chain.doFilter(request, response);
            return;
        }
        String seconds = String.valueOf(decision.retryAfterSeconds());
        ErrorCode code = ErrorCode.COMMON_429;
        response.setStatus(code.status().value());
        response.setHeader(HttpHeaders.RETRY_AFTER, seconds);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(
                response.getWriter(),
                new ErrorResponse(code.name(), code.message().replace("{seconds}", seconds), null));
    }

    /** 지금 기억하는 (경로, IP) 항목 수 (AC18 테스트용). */
    int trackedKeys() {
        return limiter.size();
    }

    private AuthRateLimitProperties.Rule rule(HttpServletRequest request) {
        String name = name(request);
        return name == null ? null : properties.rules().get(name);
    }

    /**
     * 디코딩·정규화한 경로로 판정한다. 원문 {@code getRequestURI()}로 보면 {@code /api/auth/%6Cogin}처럼 인코딩한 경로가 규칙을
     * 피하면서 Spring MVC(디코딩한 경로로 매칭)의 로그인 핸들러에 닿는다 (리뷰 반영).
     */
    private static String name(HttpServletRequest request) {
        String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
        if (!path.startsWith(PREFIX)) {
            return null;
        }
        String rest = path.substring(PREFIX.length());
        return rest.isEmpty() || rest.contains("/") ? null : rest;
    }
}
