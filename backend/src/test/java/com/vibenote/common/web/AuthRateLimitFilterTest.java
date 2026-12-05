package com.vibenote.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** WP-2 AC17·AC18 (A4): {@code /api/auth/*} 같은 IP 요청 한도. */
@TestPropertySource(properties = "rate-limit.auth.enabled=true")
class AuthRateLimitFilterTest extends IntegrationTestBase {

    @Autowired JwtTokenProvider tokenProvider;

    private MockHttpServletRequestBuilder login(String ip) throws Exception {
        return post("/api/auth/login")
                .with(
                        req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                        objectMapper.writeValueAsString(
                                Map.of("email", "nobody@ratelimit.test", "password", "wrong-pw")));
    }

    @Test
    void AC17_같은_IP의_11번째_로그인은_429와_Retry_After다() throws Exception {
        String ip = "198.51.100.17";
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(login(ip)).andExpect(status().isUnauthorized());
        }
        mockMvc.perform(login(ip))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("COMMON_429"))
                .andExpect(
                        jsonPath("$.message")
                                .value(org.hamcrest.Matchers.containsString("초 뒤 다시")));

        // 다른 IP는 영향받지 않는다
        mockMvc.perform(login("198.51.100.18")).andExpect(status().isUnauthorized());
    }

    @Test
    void WP3_AC19_같은_IP의_비밀번호_변경은_10분에_5회까지이고_6번째는_429다() throws Exception {
        String ip = "198.51.100.19";
        String body =
                objectMapper.writeValueAsString(
                        Map.of("currentPassword", "wrong-pw1", "newPassword", "newVibe5678"));
        // 인증 필터 뒤에서 세므로 토큰을 보낸다 (훔친 Access 토큰으로 현재 비밀번호를 맞혀 보는 경우를 막는다). 없는 회원이라 429 전에는 401이다
        String token = "Bearer " + tokenProvider.createAccessToken(1_999_999_999L, "USER");
        int limited = 0;
        for (int i = 0; i < 6; i++) {
            int status =
                    mockMvc.perform(
                                    post("/api/auth/password")
                                            .header("Authorization", token)
                                            .with(
                                                    req -> {
                                                        req.setRemoteAddr(ip);
                                                        return req;
                                                    })
                                            .contentType(MediaType.APPLICATION_JSON)
                                            .content(body))
                            .andReturn()
                            .getResponse()
                            .getStatus();
            if (status == 429) {
                limited++;
            }
        }
        org.assertj.core.api.Assertions.assertThat(limited).isEqualTo(1);
    }

    @Test
    void AC17_퍼센트_인코딩한_경로도_같은_한도로_센다() throws Exception {
        // /api/auth/%6Cogin은 디코딩하면 /api/auth/login이라 같은 핸들러에 닿는다 (리뷰 반영, 우회 막기)
        String ip = "198.51.100.19";
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(withPath(login(ip), "/api/auth/%6Cogin"))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(withPath(login(ip), "/api/auth/%6Cogin"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("COMMON_429"));
        // 인코딩하지 않은 경로와 같은 칸이다
        mockMvc.perform(login(ip)).andExpect(status().isTooManyRequests());
    }

    private static MockHttpServletRequestBuilder withPath(
            MockHttpServletRequestBuilder builder, String rawPath) {
        return builder.with(
                req -> {
                    req.setRequestURI(rawPath);
                    req.setServletPath("/api/auth/login");
                    return req;
                });
    }

    @Test
    void AC18_auth_밖의_경로는_같은_IP에서_많이_보내도_제한하지_않는다() throws Exception {
        for (int i = 0; i < 30; i++) {
            mockMvc.perform(
                            get("/api/concepts")
                                    .with(
                                            req -> {
                                                req.setRemoteAddr("198.51.100.40");
                                                return req;
                                            }))
                    .andExpect(status().isOk());
        }
    }

    // ───────────── 단위: 시간 경과와 표 크기 (Clock) ─────────────

    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-12T00:00:00Z");

        @Override
        public ZoneId getZone() {
            return ZoneId.of("Asia/Seoul");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void AC17_창이_지나면_다시_된다() {
        MutableClock clock = new MutableClock();
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(clock, 100);
        Duration minute = Duration.ofMinutes(1);
        for (int i = 0; i < 10; i++) {
            assertThat(limiter.tryAcquire("login|1.2.3.4", 10, minute).allowed()).isTrue();
        }
        FixedWindowRateLimiter.Decision denied = limiter.tryAcquire("login|1.2.3.4", 10, minute);
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.retryAfterSeconds()).isEqualTo(60);

        clock.now = clock.now.plusSeconds(45);
        assertThat(limiter.tryAcquire("login|1.2.3.4", 10, minute).retryAfterSeconds())
                .isEqualTo(15);

        clock.now = clock.now.plusSeconds(15);
        assertThat(limiter.tryAcquire("login|1.2.3.4", 10, minute).allowed()).isTrue();
    }

    @Test
    void AC18_항목_수가_상한을_넘지_않는다() {
        MutableClock clock = new MutableClock();
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(clock, 3);
        Duration minute = Duration.ofMinutes(1);
        for (int i = 0; i < 10; i++) {
            clock.now = clock.now.plusMillis(1);
            limiter.tryAcquire("login|10.0.0." + i, 10, minute);
            assertThat(limiter.size()).isLessThanOrEqualTo(3);
        }
        // 창이 끝난 항목은 새 IP가 올 때 먼저 지워진다
        clock.now = clock.now.plus(Duration.ofMinutes(2));
        limiter.tryAcquire("login|10.0.1.1", 10, minute);
        assertThat(limiter.size()).isEqualTo(1);
    }
}
