package com.vibenote.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.user.invite.SignupInviteCodes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** WP-3 가입 초대 코드 (docs/specs/WP-3-account-notice.md AC1~AC3·AC5). 초대 코드를 켠 설정이다. */
@Transactional
@TestPropertySource(properties = "app.signup.invite-required=true")
class SignupInviteTest extends IntegrationTestBase {

    static final String TERMS_VERSION = "2026-12-07";
    static final String CODE = "K7QM-X4RT-9PWA";
    static final String TAB = String.valueOf((char) 9);
    static final String NEWLINE = String.valueOf((char) 10);

    @Autowired JdbcTemplate jdbc;

    /** 원문 code의 초대 코드 행을 넣고 id를 돌려준다. expiresSql은 expires_at 식이다. */
    long insertInvite(String code, int maxUses, int usedCount, String expiresSql, boolean revoked) {
        jdbc.update(
                "INSERT INTO signup_invites (code_hash, label, max_uses, used_count, expires_at,"
                        + " revoked_at) VALUES (?, '테스트', ?, ?, "
                        + expiresSql
                        + ", "
                        + (revoked ? "NOW()" : "NULL")
                        + ")",
                SignupInviteCodes.hash(code),
                maxUses,
                usedCount);
        return jdbc.queryForObject(
                "SELECT id FROM signup_invites WHERE code_hash = ?",
                Long.class,
                SignupInviteCodes.hash(code));
    }

    long insertUsableInvite(String code, int maxUses, int usedCount) {
        return insertInvite(code, maxUses, usedCount, "NOW() + INTERVAL 1 DAY", false);
    }

    int usedCount(long inviteId) {
        return jdbc.queryForObject(
                "SELECT used_count FROM signup_invites WHERE id = ?", Integer.class, inviteId);
    }

    static Map<String, Object> body(String email, String nickname, String inviteCode) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email", email);
        body.put("password", "vibe1234");
        body.put("nickname", nickname);
        body.put("level", "BEGINNER");
        if (inviteCode != null) {
            body.put("inviteCode", inviteCode);
        }
        body.put("agreeTerms", true);
        body.put("ageOver14", true);
        body.put("termsVersion", TERMS_VERSION);
        return body;
    }

    ResultActions signup(Map<String, Object> body) throws Exception {
        return mockMvc.perform(
                post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)));
    }

    static void expectUser004(ResultActions result) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("USER_004"))
                .andExpect(jsonPath("$.details.inviteCode").exists());
    }

    @Test
    void AC1_초대_코드가_맞으면_가입하고_사용_수를_늘리며_코드와_동의를_남긴다() throws Exception {
        long inviteId = insertUsableInvite(CODE, 3, 1);

        long userId =
                objectMapper
                        .readTree(
                                signup(
                                                body(
                                                        "invite@example.com",
                                                        "초대가입",
                                                        " k7qm" + TAB + "x4rt-9pwa" + NEWLINE))
                                        .andExpect(status().isCreated())
                                        .andReturn()
                                        .getResponse()
                                        .getContentAsString())
                        .get("id")
                        .asLong();

        assertThat(usedCount(inviteId)).isEqualTo(2);
        Map<String, Object> row =
                jdbc.queryForMap(
                        "SELECT signup_invite_id, terms_version, terms_agreed_at FROM users WHERE"
                                + " id = ?",
                        userId);
        assertThat(((Number) row.get("signup_invite_id")).longValue()).isEqualTo(inviteId);
        assertThat(row.get("terms_version")).isEqualTo(TERMS_VERSION);
        assertThat(row.get("terms_agreed_at")).isNotNull();
    }

    static Stream<Arguments> unusableInvites() {
        return Stream.of(
                Arguments.of("코드 없음", null),
                Arguments.of("틀린 코드", "AAAA-BBBB-CCCC"),
                Arguments.of("만료", "EXPI-RED0-CODE"),
                Arguments.of("취소", "REVO-KED0-CODE"),
                Arguments.of("소진", "USED-UP00-CODE"),
                Arguments.of("아주 긴 코드", "K".repeat(500)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unusableInvites")
    void AC2_쓸_수_없는_코드는_모두_USER_004이고_회원과_사용_수가_그대로다(String name, String code) throws Exception {
        insertUsableInvite(CODE, 3, 0);
        long expired = insertInvite("EXPI-RED0-CODE", 3, 0, "NOW() - INTERVAL 1 MINUTE", false);
        long revoked = insertInvite("REVO-KED0-CODE", 3, 0, "NOW() + INTERVAL 1 DAY", true);
        long usedUp = insertUsableInvite("USED-UP00-CODE", 2, 2);
        int before = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);

        expectUser004(signup(body("nocode@example.com", "코드없음", code)));

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class))
                .isEqualTo(before);
        assertThat(usedCount(expired)).isZero();
        assertThat(usedCount(revoked)).isZero();
        assertThat(usedCount(usedUp)).isEqualTo(2);
    }

    @Test
    void AC2_코드가_틀리면_이메일이_중복이어도_USER_409보다_USER_004가_먼저다() throws Exception {
        long inviteId = insertUsableInvite(CODE, 5, 0);
        signup(body("taken@example.com", "먼저가입", CODE)).andExpect(status().isCreated());

        expectUser004(signup(body("taken@example.com", "먼저가입", "AAAA-BBBB-CCCC")));
        assertThat(usedCount(inviteId)).isEqualTo(1);
    }

    @Test
    void AC3_코드가_맞아도_이메일_중복으로_실패하면_사용_수가_늘지_않는다() throws Exception {
        long inviteId = insertUsableInvite(CODE, 5, 0);
        signup(body("dup@example.com", "처음가입", CODE)).andExpect(status().isCreated());

        signup(body("dup@example.com", "두번째", CODE))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USER_409"));
        assertThat(usedCount(inviteId)).isEqualTo(1);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void AC3_남은_사용_수가_1인_코드로_동시에_가입하면_하나만_성공한다() throws Exception {
        String code = "LAST-ONE0-LEFT";
        long inviteId = insertUsableInvite(code, 1, 0);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                String email = "race" + i + "@example.com";
                String nickname = "동시가입" + i;
                Callable<Integer> task =
                        () -> {
                            start.await();
                            return signup(body(email, nickname, code))
                                    .andReturn()
                                    .getResponse()
                                    .getStatus();
                        };
                results.add(pool.submit(task));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> f : results) {
                statuses.add(f.get());
            }
            assertThat(statuses).containsExactlyInAnyOrder(201, 400);
            assertThat(usedCount(inviteId)).isEqualTo(1);
        } finally {
            pool.shutdownNow();
            jdbc.update("DELETE FROM users WHERE signup_invite_id = ?", inviteId);
            jdbc.update("DELETE FROM signup_invites WHERE id = ?", inviteId);
        }
    }

    @Test
    void AC5_초대_코드를_켜면_signup_options가_inviteRequired_true와_고지_버전을_준다() throws Exception {
        mockMvc.perform(get("/api/auth/signup-options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inviteRequired").value(true))
                .andExpect(jsonPath("$.termsVersion").value(TERMS_VERSION));
    }
}
