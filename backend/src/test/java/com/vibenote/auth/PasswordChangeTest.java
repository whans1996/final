package com.vibenote.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.security.JwtTokenProvider;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/** WP-3 비밀번호 변경·모든 기기 로그아웃 (docs/specs/WP-3-account-notice.md AC17·AC18). */
@TestPropertySource(properties = "app.demo.emails=demo@vibe.dev")
class PasswordChangeTest extends AuthTestSupport {

    @Autowired JwtTokenProvider tokenProvider;
    @Autowired PasswordEncoder passwordEncoder;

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
