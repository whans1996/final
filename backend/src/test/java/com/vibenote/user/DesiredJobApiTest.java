package com.vibenote.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** WP-8 AC2~AC4 희망 직무 (docs/specs/WP-8-job.md). */
class DesiredJobApiTest extends UserTestSupport {

    private ResultActions patchMe(long userId, String json) throws Exception {
        return mockMvc.perform(
                patch("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json));
    }

    @Test
    void AC2_희망_직무를_정하고_지우고_생략하면_그대로다() throws Exception {
        long u = createUser("wp8ac2@wp8.test", "wp8ac2");

        patchMe(u, "{\"desiredJob\":\"DB\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desiredJob").value("DB"))
                .andExpect(jsonPath("$.nickname").value("wp8ac2"))
                .andExpect(jsonPath("$.level").value("BEGINNER"));
        mockMvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desiredJob").value("DB"));

        // 생략·null이면 그대로, 다른 필드만 바뀐다
        patchMe(u, "{\"bio\":\"소개\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desiredJob").value("DB"))
                .andExpect(jsonPath("$.bio").value("소개"));
        patchMe(u, "{\"desiredJob\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desiredJob").value("DB"));

        // 빈 문자열이면 지운다
        patchMe(u, "{\"desiredJob\":\"\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desiredJob").doesNotExist());
        assertThat(column("desired_job", u)).isNull();
        assertThat(column("bio", u)).isEqualTo("소개");
    }

    @Test
    void AC3_6종_밖이면_400이고_아무것도_바뀌지_않는다() throws Exception {
        long u = createUser("wp8ac3@wp8.test", "wp8ac3");
        patchMe(u, "{\"desiredJob\":\"UI_UX\"}").andExpect(status().isOk());

        patchMe(u, "{\"desiredJob\":\"FRONTEND\",\"bio\":\"바뀌면 안 됨\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(
                        jsonPath("$.details.desiredJob")
                                .value(
                                        "희망 직무는 APP_SW·DB·SECURITY·UI_UX·ARCHITECTURE·TEST 중"
                                                + " 하나예요."));
        patchMe(u, "{\"desiredJob\":\"db\"}").andExpect(status().isBadRequest());
        assertThat(column("desired_job", u)).isEqualTo("UI_UX");
        assertThat(column("bio", u)).isNull();
    }

    @Test
    void AC4_공개_프로필에는_희망_직무가_없다() throws Exception {
        long u = createUser("wp8ac4@wp8.test", "wp8ac4");
        patchMe(u, "{\"desiredJob\":\"SECURITY\"}").andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + u))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("wp8ac4"))
                .andExpect(jsonPath("$.desiredJob").doesNotExist());
    }

    @Test
    void AC4_탈퇴하면_희망_직무도_지운다() throws Exception {
        long u = createUser("wp8ac4w@wp8.test", "wp8ac4w");
        patchMe(u, "{\"desiredJob\":\"TEST\"}").andExpect(status().isOk());
        userService.markWithdrawn(u);
        assertThat(column("desired_job", u)).isNull();
    }
}
