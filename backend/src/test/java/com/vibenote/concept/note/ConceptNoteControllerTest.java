package com.vibenote.concept.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** WP-13a I8 카드별 내 메모 API (AC5~AC7). */
@Transactional
class ConceptNoteControllerTest extends IntegrationTestBase {

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired UserService userService;

    long u;
    long v;
    long card;

    @BeforeEach
    void setUp() {
        u = createUser("nt13u");
        v = createUser("nt13v");
        card = insertConcept("znt13 카드", "PUBLISHED");
    }

    // ── AC5 ──

    @Test
    void AC5_PUT으로_만들고_다시_PUT하면_바꾸고_GET이_내_메모를_준다() throws Exception {
        save(u, card, "  첫 메모\n둘째 줄  ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("첫 메모\n둘째 줄"))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());

        save(u, card, "고친 메모")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("고친 메모"));

        mockMvc.perform(auth(get("/api/concepts/{id}/note", card), u))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("고친 메모"))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
        assertThat(count("SELECT COUNT(*) FROM concept_notes WHERE user_id = ?", u)).isEqualTo(1);
    }

    @Test
    void AC5_메모가_없으면_GET은_null_두_개다() throws Exception {
        mockMvc.perform(auth(get("/api/concepts/{id}/note", card), u))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.updatedAt").isEmpty());
    }

    @Test
    void AC5_DELETE는_204이고_메모가_없어도_204다() throws Exception {
        save(u, card, "지울 메모").andExpect(status().isOk());

        mockMvc.perform(auth(delete("/api/concepts/{id}/note", card), u))
                .andExpect(status().isNoContent());
        assertThat(count("SELECT COUNT(*) FROM concept_notes WHERE user_id = ?", u)).isZero();

        mockMvc.perform(auth(delete("/api/concepts/{id}/note", card), u))
                .andExpect(status().isNoContent());
    }

    // ── AC6 ──

    @Test
    void AC6_공백뿐이거나_2000자를_넘으면_400() throws Exception {
        save(u, card, "   \n ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.content").exists());
        save(u, card, "가".repeat(2001))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.content").exists());
        mockMvc.perform(
                        auth(put("/api/concepts/{id}/note", card), u)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.content").exists());

        save(u, card, " " + "가".repeat(2000) + " ").andExpect(status().isOk());
    }

    @Test
    void AC6_카드가_없거나_DRAFT_HIDDEN이면_404() throws Exception {
        long draft = insertConcept("znt13 초안", "DRAFT");
        long hidden = insertConcept("znt13 숨김", "HIDDEN");

        for (long id : new long[] {draft, hidden, Long.MAX_VALUE}) {
            save(u, id, "메모")
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("CONCEPT_404"));
            mockMvc.perform(auth(get("/api/concepts/{id}/note", id), u))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("CONCEPT_404"));
            mockMvc.perform(auth(delete("/api/concepts/{id}/note", id), u))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("CONCEPT_404"));
        }
    }

    @Test
    void AC6_비회원이면_401() throws Exception {
        mockMvc.perform(get("/api/concepts/{id}/note", card))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        mockMvc.perform(
                        put("/api/concepts/{id}/note", card)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"content\":\"메모\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/concepts/{id}/note", card))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void AC6_남의_메모는_보이지_않는다() throws Exception {
        save(u, card, "zsecret13 U만 보는 메모").andExpect(status().isOk());

        mockMvc.perform(auth(get("/api/concepts/{id}/note", card), v))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
        save(v, card, "V 메모").andExpect(status().isOk());
        mockMvc.perform(auth(get("/api/concepts/{id}/note", card), v))
                .andExpect(jsonPath("$.content").value("V 메모"));

        // 상세·목록·공개 프로필 어디에도 남의 메모 내용이 나오지 않는다
        mockMvc.perform(auth(get("/api/concepts/{id}", card), v))
                .andExpect(content().string(not(containsString("zsecret13"))));
        mockMvc.perform(get("/api/concepts/{id}", card))
                .andExpect(content().string(not(containsString("zsecret13"))));
        mockMvc.perform(auth(get("/api/concepts?keyword=znt13"), v))
                .andExpect(content().string(not(containsString("zsecret13"))));
        mockMvc.perform(get("/api/users/{id}", u))
                .andExpect(content().string(not(containsString("zsecret13"))));
    }

    // ── AC7 ──

    @Test
    void AC7_탈퇴하면_그_회원의_메모가_모두_지워진다() throws Exception {
        long other = insertConcept("znt13 둘째", "PUBLISHED");
        save(u, card, "메모 1").andExpect(status().isOk());
        save(u, other, "메모 2").andExpect(status().isOk());
        save(v, card, "V 메모").andExpect(status().isOk());

        mockMvc.perform(
                        auth(delete("/api/users/me"), u)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                Map.of("password", "vibe1234"))))
                .andExpect(status().isNoContent());

        assertThat(count("SELECT COUNT(*) FROM concept_notes WHERE user_id = ?", u)).isZero();
        assertThat(count("SELECT COUNT(*) FROM concept_notes WHERE user_id = ?", v)).isEqualTo(1);
    }

    // ── 준비 ──

    private ResultActions save(long userId, long conceptId, String content) throws Exception {
        return mockMvc.perform(
                auth(put("/api/concepts/{id}/note", conceptId), userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("content", content))));
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, long userId) {
        return request.header(
                "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
    }

    private long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp13a.test", "vibe1234", name, "JUNIOR"));
    }

    private long insertConcept(String name, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'cs', 'JUNIOR', '요약', ?, 'SEED')",
                name,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }
}
