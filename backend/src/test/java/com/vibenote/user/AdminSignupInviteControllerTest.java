package com.vibenote.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.dto.SignupRequest;
import com.vibenote.user.invite.SignupInviteCodes;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** WP-3 가입 초대 코드 관리자 API (docs/specs/WP-3-account-notice.md AC6). */
@Transactional
class AdminSignupInviteControllerTest extends IntegrationTestBase {

    static final String URL = "/api/admin/signup-invites";

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    String adminToken;
    String userToken;
    long adminId;

    @BeforeEach
    void setUp() {
        adminId =
                userService.signup(
                        new SignupRequest("admin@example.com", "vibe1234", "관리자", "BEGINNER"));
        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", adminId);
        long userId =
                userService.signup(
                        new SignupRequest("user@example.com", "vibe1234", "일반회원", "BEGINNER"));
        adminToken = "Bearer " + tokenProvider.createAccessToken(adminId, "ADMIN");
        userToken = "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    ResultActions create(String token, Object label, Object maxUses, Object validDays)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("label", label);
        body.put("maxUses", maxUses);
        body.put("validDays", validDays);
        return mockMvc.perform(
                post(URL)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)));
    }

    @Test
    void AC6_관리자가_만들면_201과_원문_코드를_받고_DB에는_해시만_남는다() throws Exception {
        String json =
                create(adminToken, " 12/24 발표 청중 ", 50, 14)
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.label").value("12/24 발표 청중"))
                        .andExpect(jsonPath("$.maxUses").value(50))
                        .andExpect(jsonPath("$.usedCount").value(0))
                        .andExpect(jsonPath("$.revoked").value(false))
                        .andExpect(jsonPath("$.expiresAt").isString())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        JsonNode node = objectMapper.readTree(json);
        String code = node.get("code").asString();

        assertThat(code).matches("[A-HJKMNP-Z2-9]{4}-[A-HJKMNP-Z2-9]{4}-[A-HJKMNP-Z2-9]{4}");
        assertThat(node.get("expiresAt").asString()).endsWith("T23:59:59+09:00");
        Map<String, Object> row =
                jdbc.queryForMap(
                        "SELECT code_hash, created_by FROM signup_invites WHERE id = ?",
                        node.get("id").asLong());
        assertThat(row.get("code_hash")).isEqualTo(SignupInviteCodes.hash(code));
        assertThat(row.get("code_hash").toString()).doesNotContain(code.replace("-", ""));
        assertThat(((Number) row.get("created_by")).longValue()).isEqualTo(adminId);
    }

    @Test
    void AC6_범위를_벗어나면_400_COMMON_400() throws Exception {
        create(adminToken, "", 0, 31)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.label").exists())
                .andExpect(jsonPath("$.details.maxUses").exists())
                .andExpect(jsonPath("$.details.validDays").exists());
        create(adminToken, "x", 501, 1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.maxUses").exists());
    }

    @Test
    void AC6_목록은_원문_없이_최근_만든_순이고_취소는_204이며_다시_취소해도_204() throws Exception {
        long first =
                objectMapper
                        .readTree(
                                create(adminToken, "첫째", 3, 7)
                                        .andReturn()
                                        .getResponse()
                                        .getContentAsString())
                        .get("id")
                        .asLong();
        create(adminToken, "둘째", 3, 7).andExpect(status().isCreated());

        mockMvc.perform(delete(URL + "/" + first).header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete(URL + "/" + first).header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].id").value(first))
                .andExpect(jsonPath("$[1].revoked").value(true))
                .andExpect(jsonPath("$[0].label").value("둘째"))
                .andExpect(jsonPath("$[0].code").doesNotExist());
    }

    @Test
    void AC6_USER는_403이고_없는_id_취소는_404_INVITE_404() throws Exception {
        create(userToken, "회원", 3, 7).andExpect(status().isForbidden());
        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(URL + "/999999").header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INVITE_404"));
    }
}
