package com.vibenote.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.security.JwtTokenProvider;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** WP-3 비밀번호 변경·모든 기기 로그아웃 (docs/specs/WP-3-account-notice.md AC17·AC18). */
@TestPropertySource(properties = "app.demo.emails=demo@vibe.dev")
class PasswordChangeTest extends AuthTestSupport {

    @Autowired JwtTokenProvider tokenProvider;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired PlatformTransactionManager txManager;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void AC17_비밀번호_변경과_옛_비밀번호_로그인이_겹치면_로그인은_실패하고_세션이_남지_않는다() throws Exception {
        String email = "pw-race@example.com";
        long id = createUser(email, "비번경쟁");
        String newHash = passwordEncoder.encode("newPass99");
        CountDownLatch locked = new CountDownLatch(1);
        try {
            // T1: 비밀번호 변경처럼 회원 행을 잠그고, 로그인이 옛 해시로 확인을 마칠 시간을 준 뒤 해시를 바꾸고 모든 세션을 지운다 (Codex 리뷰)
            CompletableFuture<Void> change =
                    CompletableFuture.runAsync(
                            () ->
                                    new TransactionTemplate(txManager)
                                            .executeWithoutResult(
                                                    s -> {
                                                        jdbc.queryForList(
                                                                "SELECT id FROM users WHERE id = ?"
                                                                        + " FOR UPDATE",
                                                                id);
                                                        locked.countDown();
                                                        pause(800);
                                                        jdbc.update(
                                                                "UPDATE users SET password_hash"
                                                                        + " = ? WHERE id = ?",
                                                                newHash,
                                                                id);
                                                        jdbc.update(
                                                                "DELETE FROM refresh_tokens"
                                                                        + " WHERE user_id = ?",
                                                                id);
                                                    }));
            assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();

            int status = login(email, PASSWORD).andReturn().getResponse().getStatus();
            change.get(30, TimeUnit.SECONDS);

            assertThat(status).isEqualTo(401);
            assertThat(
                            jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM refresh_tokens WHERE user_id = ?",
                                    Integer.class,
                                    id))
                    .isZero();
        } finally {
            jdbc.update("DELETE FROM refresh_tokens WHERE user_id = ?", id);
            jdbc.update("DELETE FROM users WHERE id = ?", id);
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    String bearer(long id) {
        return "Bearer " + tokenProvider.createAccessToken(id, "USER");
    }

    ResultActions changePassword(long id, String current, String next) throws Exception {
        return mockMvc.perform(
                post("/api/auth/password")
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                objectMapper.writeValueAsString(
                                        Map.of("currentPassword", current, "newPassword", next))));
    }

    int rowsOf(long userId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM refresh_tokens WHERE user_id = ?", Integer.class, userId);
    }

    @Test
    void AC17_바꾸면_새_토큰과_쿠키를_받고_모든_옛_토큰이_폐기되어_새_family_하나만_남는다() throws Exception {
        long id = createUser("user@example.com", "코딩초보");
        String deviceA = loginAndGetRefreshToken("user@example.com");
        String deviceB = loginAndGetRefreshToken("user@example.com");

        MvcResult result =
                changePassword(id, PASSWORD, "newVibe5678")
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.accessToken").isString())
                        .andExpect(jsonPath("$.user.id").value(id))
                        .andExpect(cookie().httpOnly(COOKIE, true))
                        .andReturn();
        String fresh = result.getResponse().getCookie(COOKIE).getValue();

        assertThat(refreshRows(deviceA)).isZero();
        assertThat(refreshRows(deviceB)).isZero();
        assertThat(rowsOf(id)).isEqualTo(1);
        assertThat(refreshRows(fresh)).isEqualTo(1);
        String hash =
                jdbc.queryForObject(
                        "SELECT password_hash FROM users WHERE id = ?", String.class, id);
        assertThat(passwordEncoder.matches("newVibe5678", hash)).isTrue();
        login("user@example.com", PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void AC17_현재_비밀번호가_틀리면_400_USER_001() throws Exception {
        long id = createUser("user@example.com", "코딩초보");

        changePassword(id, "wrong1234", "newVibe5678")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("USER_001"))
                .andExpect(jsonPath("$.details.currentPassword").exists());
    }

    @Test
    void AC17_새_비밀번호가_규칙에_안_맞거나_현재와_같으면_400_COMMON_400() throws Exception {
        long id = createUser("user@example.com", "코딩초보");

        changePassword(id, PASSWORD, "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.newPassword").exists());
        changePassword(id, PASSWORD, PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.newPassword").exists());
    }

    @Test
    void AC17_데모_계정이면_403_USER_005() throws Exception {
        long id = createUser("demo@vibe.dev", "데모회원");

        changePassword(id, PASSWORD, "newVibe5678")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("USER_005"));
    }

    @Test
    void AC18_모든_기기에서_로그아웃하면_204이고_모든_토큰을_폐기하고_쿠키를_지운다() throws Exception {
        long id = createUser("user@example.com", "코딩초보");
        loginAndGetRefreshToken("user@example.com");
        loginAndGetRefreshToken("user@example.com");

        mockMvc.perform(post("/api/auth/logout-all").header(HttpHeaders.AUTHORIZATION, bearer(id)))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(COOKIE, 0));
        assertThat(rowsOf(id)).isZero();
    }

    @Test
    void AC17_AC18_비로그인은_401_AUTH_401() throws Exception {
        mockMvc.perform(post("/api/auth/logout-all"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        mockMvc.perform(
                        post("/api/auth/password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }
}
