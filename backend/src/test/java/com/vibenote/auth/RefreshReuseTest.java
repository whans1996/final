package com.vibenote.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** WP-3 Refresh family·재사용 감지 (docs/specs/WP-3-account-notice.md AC20~AC23, R25·N9). */
class RefreshReuseTest extends AuthTestSupport {

    String family(String token) {
        return jdbc.queryForObject(
                "SELECT family_id FROM refresh_tokens WHERE token_hash = ?",
                String.class,
                sha256(token));
    }

    String refreshAndGetToken(String token) throws Exception {
        return refresh(token)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie(COOKIE)
                .getValue();
    }

    void rotatedSecondsAgo(String token, int seconds) {
        jdbc.update(
                "UPDATE refresh_tokens SET rotated_at = NOW() - INTERVAL ? SECOND WHERE token_hash"
                        + " = ?",
                seconds,
                sha256(token));
    }

    @Test
    void AC20_로그인마다_새_family이고_재발급은_같은_family에_새_행을_만든다() throws Exception {
        createUser("user@example.com", "코딩초보");
        String first = loginAndGetRefreshToken("user@example.com");
        String other = loginAndGetRefreshToken("user@example.com");
        String rotated = refreshAndGetToken(first);

        assertThat(family(first)).hasSize(36).isNotEqualTo(family(other));
        assertThat(family(rotated)).isEqualTo(family(first));
        assertThat(refreshRows(first)).isEqualTo(1);
    }

    @Test
    void AC21_회전된_지_30초_안의_토큰이면_AUTH_002이고_family와_쿠키를_그대로_둔다() throws Exception {
        createUser("user@example.com", "코딩초보");
        String old = loginAndGetRefreshToken("user@example.com");
        String current = refreshAndGetToken(old);
        rotatedSecondsAgo(old, 10);

        refresh(old)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_002"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
        assertThat(refreshRows(current)).isEqualTo(1);
        refresh(current).andExpect(status().isOk());
    }

    @Test
    void AC22_회전된_지_30초가_지난_토큰이면_그_family만_모두_지우고_쿠키를_지운다() throws Exception {
        createUser("user@example.com", "코딩초보");
        String old = loginAndGetRefreshToken("user@example.com");
        String otherDevice = loginAndGetRefreshToken("user@example.com");
        String current = refreshAndGetToken(old);
        rotatedSecondsAgo(old, 31);

        refresh(old)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_002"))
                .andExpect(cookie().maxAge(COOKIE, 0));
        assertThat(refreshRows(old)).isZero();
        assertThat(refreshRows(current)).isZero();
        assertThat(refreshRows(otherDevice)).isEqualTo(1);
    }

    @Test
    void AC23_발급할_때_그_회원의_만료된_행을_지운다() throws Exception {
        createUser("user@example.com", "코딩초보");
        String stale = loginAndGetRefreshToken("user@example.com");
        jdbc.update(
                "UPDATE refresh_tokens SET expires_at = NOW() - INTERVAL 1 MINUTE WHERE token_hash"
                        + " = ?",
                sha256(stale));

        loginAndGetRefreshToken("user@example.com");

        assertThat(refreshRows(stale)).isZero();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void AC23_같은_토큰으로_동시에_두_번_재발급하면_하나만_성공하고_다른_하나는_쿠키를_지우지_않는다() throws Exception {
        String email = "race-refresh@example.com";
        long id = createUser(email, "동시재발급");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            String token = loginAndGetRefreshToken(email);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<org.springframework.mock.web.MockHttpServletResponse>> results =
                    new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                results.add(
                        pool.submit(
                                () -> {
                                    start.await();
                                    return refresh(token).andReturn().getResponse();
                                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (var f : results) {
                var response = f.get();
                statuses.add(response.getStatus());
                if (response.getStatus() == 401) {
                    assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).isNull();
                }
            }
            assertThat(statuses).containsExactlyInAnyOrder(200, 401);
            assertThat(
                            jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM refresh_tokens WHERE user_id = ?",
                                    Integer.class,
                                    id))
                    .isEqualTo(2);
        } finally {
            pool.shutdownNow();
            jdbc.update("DELETE FROM refresh_tokens WHERE user_id = ?", id);
            jdbc.update("DELETE FROM users WHERE id = ?", id);
        }
    }
}
