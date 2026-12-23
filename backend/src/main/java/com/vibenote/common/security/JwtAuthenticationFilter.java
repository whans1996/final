package com.vibenote.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * {@code Authorization: Bearer <token>}을 검증해 SecurityContext에 {@link AuthUser}를 넣는다.
 *
 * <p>토큰이 없거나 잘못되었으면 아무것도 하지 않는다. 인증이 필요한 주소라면 {@link JsonAuthenticationEntryPoint}가 401(AUTH_401)을
 * 응답한다.
 *
 * <p>예외: {@code rejectInvalidTokenOn}에 맞는 공개 주소는 토큰을 <b>보냈는데</b> 만료·위조면 비회원으로 내리지 않고 바로 401을 준다.
 * 주인이 만료된 Access 토큰으로 남 취급을 받아 재발급(FE {@code http.js}는 401에서만 refresh) 기회를 잃지 않게 하려는 것이다 (PR #374에서
 * 분석 GET부터, #376부터 봇용 OG HTML을 뺀 공개 GET 전체). 토큰이 없으면 그대로 비회원이다.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";

    private final JwtTokenProvider tokenProvider;
    private final RequestMatcher rejectInvalidTokenOn;
    private final AuthenticationEntryPoint entryPoint;

    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider) {
        this(tokenProvider, request -> false, null);
    }

    public JwtAuthenticationFilter(
            JwtTokenProvider tokenProvider,
            RequestMatcher rejectInvalidTokenOn,
            AuthenticationEntryPoint entryPoint) {
        this.tokenProvider = tokenProvider;
        this.rejectInvalidTokenOn = rejectInvalidTokenOn;
        this.entryPoint = entryPoint;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER)) {
            var user = tokenProvider.parse(header.substring(BEARER.length()).trim());
            if (user.isPresent()) {
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.get().role()));
                var auth = new UsernamePasswordAuthenticationToken(user.get(), null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
            } else if (rejectInvalidTokenOn.matches(request)) {
                entryPoint.commence(
                        request, response, new BadCredentialsException("invalid access token"));
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
