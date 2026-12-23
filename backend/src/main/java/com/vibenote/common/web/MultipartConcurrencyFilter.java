package com.vibenote.common.web;

import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.exception.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.Semaphore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * 한꺼번에 처리하는 multipart 업로드 수를 묶는다 (FR-1e, #594).
 *
 * <p>면접 음성을 디스크에 쓰지 않으려고(FR-1e AC59) {@code spring.servlet.multipart.file-size-threshold}를 파일 상한과
 * 같게 두었고, 이 값은 서블릿 전체에 걸려 분석 ZIP·챌린지 이미지 업로드도 요청마다 최대 {@code max-request-size}만큼 힙에 올린다. 요청 스레드 수만큼
 * 몰리면 배포 힙(deploy/compose.yml {@code mem_limit}의 70%)을 넘으므로, 동시에 받는 multipart 요청을 {@code
 * app.multipart.max-concurrent}개로 묶고 넘치면 본문을 읽기 전에 429 {@code COMMON_429}와 {@code Retry-After}로
 * 돌려보낸다.
 *
 * <p>인증 필터(Spring Security) 뒤에 돌고, 로그인하지 않은 요청은 공개 주소로 와도 401로 돌려보내 자리를 차지하지 못한다. 자리는 요청이 끝날 때(예외
 * 포함) 돌려준다.
 */
@Component
public class MultipartConcurrencyFilter extends OncePerRequestFilter {

    static final String RETRY_AFTER_SECONDS = "1";

    private final Semaphore permits;
    private final ObjectMapper objectMapper;

    public MultipartConcurrencyFilter(
            @Value("${app.multipart.max-concurrent:8}") int maxConcurrent,
            ObjectMapper objectMapper) {
        this.permits = new Semaphore(Math.max(1, maxConcurrent));
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType == null
                || !contentType.toLowerCase(Locale.ROOT).startsWith("multipart/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // 파일을 받는 API는 모두 로그인이 필요하다. 공개 주소(/uploads/** 등)로 보낸 업로드가 자리를 차지하지 못하게 한다
        if (request.getUserPrincipal() == null) {
            reject(response, ErrorCode.AUTH_401, ErrorCode.AUTH_401.message());
            return;
        }
        if (!permits.tryAcquire()) {
            response.setHeader(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS);
            reject(
                    response,
                    ErrorCode.COMMON_429,
                    ErrorCode.COMMON_429.message().replace("{seconds}", RETRY_AFTER_SECONDS));
            return;
        }
        try {
            chain.doFilter(request, response);
        } finally {
            permits.release();
        }
    }

    private void reject(HttpServletResponse response, ErrorCode code, String message)
            throws IOException {
        response.setStatus(code.status().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(
                response.getWriter(), new ErrorResponse(code.name(), message, null));
    }
}
