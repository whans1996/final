package com.vibenote.common.config;

import com.vibenote.common.security.JsonAuthenticationEntryPoint;
import com.vibenote.common.security.JwtAuthenticationFilter;
import com.vibenote.common.security.JwtTokenProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * JWT 기반 무상태 인증. 공개 주소는 {@link #PUBLIC_PATHS}에 모으고, 나머지는 인증이 필요하다.
 *
 * <p>공개 GET API(예: 개념 카드 목록)를 추가할 때는 해당 기능 spec에 적고 아래 규칙에 더한다.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** 인증 API는 와일드카드 대신 공개할 주소만 나열한다 (F-02 AC7). */
    static final String[] PUBLIC_PATHS = {
        "/api/auth/signup",
        "/api/auth/signup-options",
        "/api/auth/login",
        "/api/auth/refresh",
        "/api/auth/logout",
        "/v3/api-docs/**",
        "/swagger-ui/**",
        "/swagger-ui.html",
        "/uploads/**",
        "/error",
        // compose healthcheck (WP-2 AC11). 다른 actuator 경로는 노출하지 않고, Caddy가 밖에서 /actuator/*를 404로
        // 막는다
        "/actuator/health"
    };

    /**
     * 로그인 없이 볼 수 있는 GET API. 각 기능은 <b>자기 도메인 블록 안에만</b> 추가하고 모든 항목 끝에 쉼표를 단다 (docs/conventions.md
     * 9절).
     */
    static final String[] PUBLIC_GET_PATHS = {
        // ── USER (공통 F-03). 숫자 id만 맞춰 /api/users/me는 계속 인증이 필요하다 ──
        "/api/users/{id:\\d+}",
        "/api/users/{id:\\d+}/stats",

        // ── FOLLOW (B F-04). 숫자 id만이라 /api/users/me/...는 열리지 않는다 ──
        "/api/users/{id:\\d+}/follow", // GET 팔로우 상태만. POST·DELETE는 인증 필요
        "/api/users/{id:\\d+}/followers",
        "/api/users/{id:\\d+}/followings",

        // ── ANALYSIS (A F-19 공개 분석, WP-1 B9 비회원 읽기. 서비스가 비회원에게 공개·DONE 분석·선별 파일만 준다) ──
        "/api/analyses/{id:\\d+}",
        "/api/analyses/{id:\\d+}/files",
        "/api/analyses/{id:\\d+}/files/{fileId:\\d+}",
        "/api/analyses/{id:\\d+}/files/{fileId:\\d+}/symbols", // WP-5 AC16 메서드 목록 (파일 조회와 같은 범위)
        "/api/analyses/{id:\\d+}/concepts",
        "/api/analyses/{id:\\d+}/learning-path", // UC-8 L2 학습 경로 (concepts와 같은 범위)
        "/api/analyses/{id:\\d+}/job-focus", // WP-8 H3 직무별 강조 (concepts와 같은 범위)
        "/api/analyses/{id:\\d+}/flows",
        "/api/analyses/{id:\\d+}/structure",
        "/api/analyses/{id:\\d+}/full-run", // AX-1 AC4 전체 실행 진행. POST(다시 채우기)는 인증 필요
        "/api/analyses/{id:\\d+}/map", // AX-1 AC18 지도
        "/api/analyses/{id:\\d+}/files/{fileId:\\d+}/digest", // AX-1 AC8 파일 간단 해설
        "/api/analyses/{id:\\d+}/routes", // AX-1 AC24 모든 요청 경로
        "/api/analyses/{id:\\d+}/levels", // WP-6 수준 상태. POST·DELETE /levels/{level}은 인증 필요
        "/api/analyses/{id:\\d+}/explanations", // WP-6 수준별 설명
        "/api/analyses/{id:\\d+}/flow-units", // UX-8a AC9 흐름 단원 목록. POST(만들기)는 인증 필요
        "/api/analyses/{id:\\d+}/flow-units/{unitId:\\d+}", // UX-8a AC11 흐름 단원 상세 (비주인은 읽기 단계만)
        "/api/analyses/{id:\\d+}/search", // WP-11 K3 코드 검색 (주인은 인덱스 전체, 그 밖은 선정 파일만)
        "/api/share-links/current", // WP-1 P11 비밀 링크 확인. 토큰은 X-Share-Token 헤더로만 받는다
        "/api/samples", // WP-4 B3·P1 샘플 체험 목록 (설정 ID 중 공개·DONE만)
        "/api/samples/{analysisId:\\d+}/quiz", // WP-4 샘플 퀴즈 (샘플 목록에 있는 분석만, 저장 없음)

        // ── SHOWCASE (B WP-13a U8·P14 공개 분석 목록. 공개·DONE·주인 활성 분석만) ──
        "/api/public-analyses",

        // ── CONCEPT (B F-09~12) ──
        "/api/concepts",
        "/api/concepts/{id:\\d+}",
        "/api/concepts/{id:\\d+}/reviews", // F-11 목록만. /reviews/me는 인증 필요
        "/api/users/{id:\\d+}/wishes", // F-12 회원의 찜 목록. 숫자 id만이라 /users/me는 열리지 않는다
        "/api/concepts/{id:\\d+}/check", // WP-13a G6 확인 문항. /note는 인증 필요
        "/api/concept-tracks", // UX-7 AC74 트랙 목록·상세 (로그인하면 내 진행을 함께 준다)
        "/api/concept-tracks/{key}",

        // ── NCS (A K-2a 능력단위 목록·상세) ──
        "/api/ncs-units",
        "/api/ncs-units/{code}",

        // ── JOB (A WP-8 직무 목록. /api/jobs/{code}/postings는 인증 필요) ──
        "/api/jobs",

        // ── POST (B F-17·F-18) ──
        "/api/posts",
        "/api/posts/{id:\\d+}",
        "/api/posts/{id:\\d+}/comments", // F-18 댓글 목록만. 작성·수정·삭제는 인증 필요

        // ── CHALLENGE (A F-25) ──
        "/api/challenges",
        "/api/challenges/{id:\\d+}",
        "/api/users/{id:\\d+}/challenges", // 숫자 id만이라 /users/me/challenges는 인증 필요

        // ── 공유 미리보기 (B WP-12b R11). 봇용 OG HTML, 토큰을 보지 않는다 ──
        "/api/og/**",
    };

    /**
     * 공개 GET 중 토큰을 보냈는데 만료·위조면 비회원으로 내리지 않고 401을 주는 경로 (#376, PR #374에서 분석 GET부터 시작): 공개 GET 전체.
     * 로그인한 회원이 Access 만료 뒤 남 시점 응답(내 글 수정 버튼·찜 여부·내 프로필 통계가 사라짐)을 받지 않고 FE가 재발급 → 재시도하게 한다. 재발급도
     * 실패하면 FE가 토큰 없이 다시 요청해 비회원 화면을 보인다 (api/http.js). 봇용 OG HTML({@code /api/og/**})은 토큰을 보지 않는다.
     */
    static final String[] REJECT_INVALID_TOKEN_GET_PATHS =
            Arrays.stream(PUBLIC_GET_PATHS)
                    .filter(path -> !path.startsWith("/api/og/"))
                    .toArray(String[]::new);

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtTokenProvider tokenProvider,
            JsonAuthenticationEntryPoint entryPoint)
            throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers(PUBLIC_PATHS)
                                        .permitAll()
                                        .requestMatchers(HttpMethod.GET, PUBLIC_GET_PATHS)
                                        .permitAll()
                                        .requestMatchers("/api/admin/**")
                                        .hasRole("ADMIN")
                                        .anyRequest()
                                        .authenticated())
                .exceptionHandling(
                        e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(entryPoint))
                .addFilterBefore(
                        new JwtAuthenticationFilter(
                                tokenProvider,
                                getMatcher(REJECT_INVALID_TOKEN_GET_PATHS),
                                entryPoint),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private static RequestMatcher getMatcher(String[] paths) {
        List<RequestMatcher> matchers = new ArrayList<>();
        for (String path : paths) {
            matchers.add(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, path));
        }
        return new OrRequestMatcher(matchers);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
