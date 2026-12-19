package com.vibenote.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.challenge.ChallengeParticipantMapper;
import com.vibenote.common.IntegrationTestBase;
import com.vibenote.team.DemoRecentActivitySeed;
import com.vibenote.team.DemoTeamSeed;
import com.vibenote.team.TeamStatusMapper;
import com.vibenote.team.domain.MemberActivity;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptException;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import tools.jackson.databind.JsonNode;

/**
 * DS-09 데모 회원·활동 데이터 (docs/specs/DS-09-demo-data.md AC7~AC13).
 *
 * <p>공용 테스트 DB({@code vibenote})를 건드리지 않게 같은 컨테이너의 별도 데이터베이스({@code vibenote_demo})를 쓰고, {@code
 * demo} 프로필로 컨텍스트를 띄워 Spring Boot의 Flyway가 {@code db/migration}과 {@code db/demo}를 적용하게 한다.
 *
 * <p>챌린지 상태(진행 중·종료)는 오늘 날짜로 정해지므로, 시계를 발표일 2026-12-24 10:00(KST)로 고정해 실행 날짜와 관계없이 같게 본다 (#285).
 */
@ActiveProfiles("demo")
@TestPropertySource(
        properties =
                "app.demo.team-repos=https://github.com/demo-team/studymate-api,"
                        + "https://github.com/demo-team/studymate-web,"
                        + "https://github.com/demo-team/studymate-docs,"
                        + "https://github.com/demo-team/fourth-repo")
class DemoDataTest extends IntegrationTestBase {

    static final String DEMO_DB = "vibenote_demo";
    static final String SCRIPT = "db/demo/R__seed_demo_data.sql";

    /** data/demo/README.md에 적은 공개 비밀번호 (AC9). */
    static final String PASSWORD = "VibeDemo2026!";

    static final ZoneId KST = ZoneId.of("Asia/Seoul");

    static final String HERO = "sprout@example.com";
    static final List<String> EMAILS =
            List.of(
                    HERO,
                    "minjun@example.com",
                    "seoyeon@example.com",
                    "jiho@example.com",
                    "bear@example.com",
                    "vuekid@example.com",
                    "springlover@example.com",
                    "challenge@example.com");

    static {
        try (Connection conn = rootConnection(null);
                Statement st = conn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + DEMO_DB);
            st.execute("CREATE DATABASE " + DEMO_DB + " CHARACTER SET utf8mb4");
            st.execute("GRANT ALL ON " + DEMO_DB + ".* TO '" + MYSQL.getUsername() + "'@'%'");
        } catch (SQLException e) {
            throw new IllegalStateException("데모 테스트 DB를 만들지 못했다", e);
        }
    }

    /**
     * 부모의 {@code spring.datasource.url}은 같은 키로 다시 등록해도 부모 쪽 값이 남는다. Hikari 풀은 URL로 만든 뒤 {@code
     * spring.datasource.hikari.*}를 다시 바인딩하므로 {@code jdbc-url}로 데모 DB를 가리킨다 (Flyway도 이 풀을 쓴다).
     */
    @DynamicPropertySource
    static void demoDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.hikari.jdbc-url", () -> jdbcUrl(DEMO_DB));
    }

    @TestBean Clock clock;

    static Clock clock() {
        return Clock.fixed(LocalDateTime.of(2026, 12, 24, 10, 0).atZone(KST).toInstant(), KST);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired ChallengeParticipantMapper participantMapper;
    @Autowired TeamStatusMapper teamStatusMapper;
    @Autowired DemoRecentActivitySeed recentActivitySeed;
    @Autowired DemoTeamSeed teamSeed;

    // ── AU-1 AC65 시연 팀이 비어 보이지 않는다 ──

    @Test
    void AU1_AC65_시연_팀은_프로젝트_3개_공유_분석_1개_진행_중_목표_1개이고_다시_띄워도_늘지_않는다() throws Exception {
        long teamId =
                jdbc.queryForObject(
                        "SELECT t.id FROM teams t JOIN users u ON u.id = t.owner_id"
                                + " WHERE t.name = '스터디메이트' AND u.email = 'minjun@example.com'",
                        Long.class);
        long owner =
                jdbc.queryForObject(
                        "SELECT id FROM users WHERE email = 'minjun@example.com'", Long.class);
        // 기동 때는 끝난 분석이 없어 프로젝트만 채운다 (설정한 4개 중 상한 3개까지)
        assertThat(countIn("team_projects", teamId)).isEqualTo(3);
        assertThat(countIn("team_analyses", teamId)).isZero();

        // 사람이 O-1b에서 팀장 계정으로 사전 분석을 돌린 뒤 다시 띄운 상황
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at) VALUES (?, ?, 'ZIP', 'studymate',"
                        + " 'studymate', 'JUNIOR', 'DONE', 100, NOW())",
                owner,
                com.vibenote.common.TestProjects.zip(jdbc, owner));
        long analysisId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        try {
            // 퀴즈가 없는 끝난 분석은 공유하지 않는다 (화면의 공유 규칙 TEAM_009와 같다. 목표가 영원히 0%가 된다)
            teamSeed.seed();
            assertThat(countIn("team_analyses", teamId)).isZero();
            assertThat(countIn("team_challenges", teamId)).isZero();

            jdbc.update("INSERT INTO quizzes (analysis_id) VALUES (?)", analysisId);
            teamSeed.seed();
            teamSeed.seed();

            assertThat(countIn("team_projects", teamId)).isEqualTo(3);
            assertThat(
                            jdbc.queryForList(
                                    "SELECT analysis_id FROM team_analyses WHERE team_id = ?",
                                    Long.class,
                                    teamId))
                    .containsExactly(analysisId);
            LocalDate today = LocalDate.now(clock);
            assertThat(
                            jdbc.queryForList(
                                    "SELECT end_date FROM team_challenges WHERE team_id = ?"
                                            + " AND analysis_id = ?",
                                    LocalDate.class,
                                    teamId,
                                    analysisId))
                    .containsExactly(today.plusDays(DemoTeamSeed.GOAL_DAYS - 1L));
            // 팀 현황 화면도 같은 팀 프로젝트 3개를 보인다 (이슈 #546: 팀이 비었는데 활동 숫자만 보이던 어긋남)
            mockMvc.perform(
                            get("/api/teams/{id}/status", teamId)
                                    .header("Authorization", bearer(login("minjun@example.com"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.projects.length()").value(3));
        } finally {
            jdbc.update("DELETE FROM team_challenges WHERE team_id = ?", teamId);
            jdbc.update("DELETE FROM team_analyses WHERE team_id = ?", teamId);
            jdbc.update("DELETE FROM analyses WHERE id = ?", analysisId);
        }
    }

    private int countIn(String table, long teamId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE team_id = ?", Integer.class, teamId);
    }

    // ── AC7·AC13 ──

    @Test
    void AC7_데모_프로필이면_db_demo까지_적용된다() {
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).isEqualTo(DEMO_DB);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM flyway_schema_history"
                                        + " WHERE script = 'R__seed_demo_data.sql' AND success = 1",
                                Integer.class))
                .isEqualTo(1);
    }

    @Test
    void AC7_공용_DB에는_데모_행이_없다() throws SQLException {
        try (Connection conn = rootConnection("vibenote");
                Statement st = conn.createStatement()) {
            // 공용 DB는 다른 테스트 컨텍스트가 먼저 떴을 때만 스키마가 있다. 없으면 조용히 통과하지 않고 건너뛴 이유를 남긴다
            var tables =
                    st.executeQuery(
                            "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema ="
                                    + " 'vibenote' AND table_name = 'flyway_schema_history'");
            tables.next();
            assumeTrue(
                    tables.getInt(1) > 0,
                    "공용 DB(vibenote)에 아직 스키마가 없다: 이 JVM에서 다른 통합 테스트 컨텍스트가 먼저 뜨지 않았다");
            var demoScripts =
                    st.executeQuery(
                            "SELECT COUNT(*) FROM flyway_schema_history WHERE script LIKE"
                                    + " '%seed_demo_data%'");
            demoScripts.next();
            assertThat(demoScripts.getInt(1)).isZero();
            var demoUsers =
                    st.executeQuery(
                            "SELECT COUNT(*) FROM users WHERE email IN ('"
                                    + String.join("','", EMAILS)
                                    + "')");
            demoUsers.next();
            assertThat(demoUsers.getInt(1)).isZero();
        }
    }

    // ── AC8·AC9 ──

    @Test
    void AC8_데모_프로필이면_시드_회원_8명이_생긴다() {
        List<Map<String, Object>> users = demoUsers();

        assertThat(users).hasSize(8);
        assertThat(users)
                .allSatisfy(
                        u -> {
                            assertThat(u.get("role")).isEqualTo("USER");
                            assertThat(u.get("status")).isEqualTo("ACTIVE");
                            assertThat((String) u.get("email")).endsWith("@example.com");
                            assertThat((String) u.get("nickname"))
                                    .matches("^[가-힣A-Za-z0-9_]{2,20}$");
                        });
        Map<Object, Long> levels = new LinkedHashMap<>();
        users.forEach(u -> levels.merge(u.get("level"), 1L, Long::sum));
        assertThat(levels).containsEntry("BEGINNER", 3L).containsEntry("JUNIOR", 3L);
        assertThat(levels).containsEntry("SENIOR", 2L);
        assertThat(users)
                .filteredOn(u -> HERO.equals(u.get("email")))
                .singleElement()
                .satisfies(
                        u -> {
                            assertThat(u.get("nickname")).isEqualTo("새싹개발자");
                            assertThat(u.get("level")).isEqualTo("BEGINNER");
                        });
        // 저장소 작성자(AC4)와 같은 이메일·닉네임
        assertThat(users)
                .extracting(u -> u.get("email") + " " + u.get("nickname"))
                .contains(
                        "minjun@example.com 민준_백엔드",
                        "seoyeon@example.com 서연_스터디",
                        "jiho@example.com 지호_프론트");
    }

    @Test
    void AC9_공개_비밀번호로_로그인하고_SQL에는_BCrypt_해시만_있다() throws Exception {
        assertThat(demoUsers())
                .allSatisfy(
                        u -> {
                            String hash = (String) u.get("password_hash");
                            assertThat(hash).startsWith("$2");
                            assertThat(passwordEncoder.matches(PASSWORD, hash)).isTrue();
                        });
        assertThat(script()).doesNotContain(PASSWORD);

        for (String email : EMAILS) {
            assertThat(login(email)).isNotBlank();
        }
    }

    // ── WP-2 AC13·AC14 (R16): 배포 서버 데모 비밀번호, 데모 회원 탈퇴 막기 ──

    @Autowired com.vibenote.user.DemoProperties demoProperties;
    @Autowired com.vibenote.user.UserMapper userMapper;
    @Autowired org.springframework.context.ApplicationContext context;

    @Test
    void WP2_AC13_demo만_켠_로컬은_비밀번호를_다시_설정하지_않는다() throws Exception {
        assertThat(
                        context.getBeanProvider(com.vibenote.user.DemoPasswordReset.class)
                                .getIfAvailable())
                .isNull();
        assertThat(demoProperties.emails()).containsExactlyInAnyOrderElementsOf(EMAILS);
        assertThat(login(HERO)).isNotBlank();
    }

    @Test
    void WP2_AC13_DEMO_PASSWORD로_다시_설정하면_공개_비밀번호로는_로그인되지_않는다() throws Exception {
        String demoPassword = "server-only-demo-password";
        var original =
                jdbc.queryForList(
                        "SELECT email, password_hash FROM users WHERE email LIKE '%@example.com'");
        try {
            int updated =
                    new com.vibenote.user.DemoPasswordReset(
                                    new com.vibenote.user.DemoProperties(EMAILS, demoPassword),
                                    userMapper,
                                    passwordEncoder)
                            .reset();

            assertThat(updated).isEqualTo(EMAILS.size());
            loginStatus(HERO, PASSWORD)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_001"));
            loginStatus(HERO, demoPassword).andExpect(status().isOk());
        } finally {
            original.forEach(
                    row ->
                            jdbc.update(
                                    "UPDATE users SET password_hash = ? WHERE email = ?",
                                    row.get("password_hash"),
                                    row.get("email")));
        }
    }

    @Test
    void WP2_AC14_데모_회원은_탈퇴할_수_없고_상태가_바뀌지_않는다() throws Exception {
        String token = login("bear@example.com");

        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                                        "/api/users/me")
                                .header("Authorization", bearer(token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                Map.of("password", PASSWORD))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("USER_003"));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM users WHERE email = 'bear@example.com'",
                                String.class))
                .isEqualTo("ACTIVE");
    }

    @Test
    void WP2_AC14_데모가_아닌_회원은_demo_프로필에서도_탈퇴된다() throws Exception {
        mockMvc.perform(
                        post("/api/auth/signup")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                Map.of(
                                                        "email", "wp2-leaver@vibe.dev",
                                                        "password", "vibe1234",
                                                        "nickname", "wp2leaver",
                                                        "level", "BEGINNER",
                                                        "agreeTerms", true,
                                                        "ageOver14", true,
                                                        "termsVersion", "2026-12-18"))))
                .andExpect(status().isCreated());
        String body =
                loginStatus("wp2-leaver@vibe.dev", "vibe1234")
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8);
        String token = objectMapper.readTree(body).get("accessToken").asString();

        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                                        "/api/users/me")
                                .header("Authorization", bearer(token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                Map.of("password", "vibe1234"))))
                .andExpect(status().isNoContent());
    }

    private org.springframework.test.web.servlet.ResultActions loginStatus(
            String email, String password) throws Exception {
        return mockMvc.perform(
                post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                objectMapper.writeValueAsString(
                                        Map.of("email", email, "password", password))));
    }

    // ── AC10 ──

    @Test
    void AC10_인기순_카드_4장은_모두_찜과_리뷰가_있다() throws Exception {
        mockMvc.perform(get("/api/concepts").param("sort", "POPULAR").param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(4))
                .andExpect(
                        jsonPath(
                                "$.items[*].wishCount",
                                Matchers.everyItem(Matchers.greaterThanOrEqualTo(1))))
                .andExpect(
                        jsonPath(
                                "$.items[*].avgRating",
                                Matchers.everyItem(Matchers.greaterThan(0.0))));

        // 찜·리뷰·게시글 첨부는 PUBLISHED 시드 카드에만 걸린다
        assertThat(
                        jdbc.queryForList(
                                "SELECT DISTINCT CONCAT(c.source, '/', c.status) FROM concepts c"
                                        + " WHERE c.id IN (SELECT concept_id FROM concept_wishes)"
                                        + " OR c.id IN (SELECT concept_id FROM concept_reviews)"
                                        + " OR c.id IN (SELECT concept_id FROM posts)",
                                String.class))
                .containsExactly("SEED/PUBLISHED");
    }

    /** 찜·리뷰에 쓰는 카드 하나, 게시글 첨부에만 쓰는 카드 하나. */
    @ParameterizedTest
    @ValueSource(strings = {"JWT 기반 인증", "N+1 쿼리 문제"})
    void AC10_참조한_카드_이름이_시드에_없으면_적용이_실패한다(String name) throws Exception {
        String broken = script().replace("'" + name + "'", "'" + name + " (없는 카드)'");
        assertThat(broken).isNotEqualTo(script());

        try (Connection conn = rootConnection(DEMO_DB)) {
            conn.setAutoCommit(false);
            try {
                // 찜·리뷰는 NOT NULL 임시 열, 게시글 첨부는 CHECK가 막는다
                assertThatThrownBy(() -> run(conn, broken))
                        .isInstanceOf(ScriptException.class)
                        .rootCause()
                        .message()
                        .containsAnyOf("concept_id' cannot be null", "demo_post_chk");
            } finally {
                conn.rollback();
            }
        }
    }

    // ── AC11 ──

    @Test
    void AC11_주인공의_피드_게시판_챌린지_팀에_데모_데이터가_보인다() throws Exception {
        String token = login(HERO);

        mockMvc.perform(get("/api/feed").param("size", "50").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(Matchers.greaterThanOrEqualTo(5)))
                .andExpect(
                        jsonPath(
                                "$.items[*].type",
                                Matchers.hasItems("REVIEW", "WISH", "POST", "CHALLENGE_JOIN")));

        for (String board : List.of("QNA", "REVIEW", "FREE")) {
            mockMvc.perform(get("/api/posts").param("boardType", board))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(3));
        }
        assertThat(count("SELECT COUNT(*) FROM posts WHERE concept_id IS NOT NULL"))
                .isGreaterThanOrEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM comments")).isGreaterThanOrEqualTo(15);

        // 챌린지: 발표일 12/24를 포함하는 12월 챌린지 1개 + 끝난 챌린지 1개, 작성자는 운영자 페르소나
        List<Map<String, Object>> challenges =
                jdbc.queryForList(
                        "SELECT c.id, c.start_date, c.end_date, c.goal_type, c.goal_value, u.email"
                                + " FROM challenges c JOIN users u ON u.id = c.created_by"
                                + " ORDER BY c.start_date");
        assertThat(challenges).hasSize(2);
        assertThat(challenges)
                .extracting(c -> c.get("email"))
                .containsOnly("challenge@example.com");
        assertThat(challenges.get(0).get("end_date").toString()).isLessThan("2026-12-01");
        assertThat(challenges.get(1).get("start_date").toString()).isEqualTo("2026-12-01");
        assertThat(challenges.get(1).get("end_date").toString()).isEqualTo("2026-12-31");

        for (String state : List.of("ENDED", "ONGOING")) {
            mockMvc.perform(get("/api/challenges").param("status", state))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(1));
        }

        // 참여 5건 이상, progress는 F-25 집계 규칙으로 다시 세도 같다
        List<Map<String, Object>> participants =
                jdbc.queryForList(
                        "SELECT p.user_id, p.progress, p.completed_at, c.start_date, c.end_date,"
                                + " c.goal_type, c.goal_value FROM challenge_participants p"
                                + " JOIN challenges c ON c.id = p.challenge_id");
        assertThat(participants).hasSizeGreaterThanOrEqualTo(5);
        assertThat(participants)
                .allSatisfy(
                        p -> {
                            long userId = ((Number) p.get("user_id")).longValue();
                            LocalDate from = LocalDate.parse(p.get("start_date").toString());
                            LocalDate until =
                                    LocalDate.parse(p.get("end_date").toString()).plusDays(1);
                            int counted =
                                    switch ((String) p.get("goal_type")) {
                                        case "REVIEW_COUNT" ->
                                                participantMapper.countDoneReviews(
                                                        userId, from, until);
                                        case "QUIZ_COUNT" ->
                                                participantMapper.countQuizDays(
                                                        userId, from, until);
                                        default ->
                                                participantMapper.countDoneAnalyses(
                                                        userId, from, until);
                                    };
                            int goal = ((Number) p.get("goal_value")).intValue();
                            assertThat(((Number) p.get("progress")).intValue())
                                    .isEqualTo(Math.min(counted, goal));
                            assertThat(p.get("completed_at") != null).isEqualTo(counted >= goal);
                        });

        // 팀 "스터디메이트": OWNER 인증 담당 + MEMBER 3 (작성자 둘, 주인공)
        mockMvc.perform(get("/api/users/me/teams").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '스터디메이트')].myRole").value("MEMBER"))
                .andExpect(jsonPath("$[?(@.name == '스터디메이트')].memberCount").value(4))
                .andExpect(jsonPath("$[?(@.name == '스터디메이트')].ownerNickname").value("민준_백엔드"));
        assertThat(
                        jdbc.queryForList(
                                "SELECT CONCAT(u.email, ' ', m.role) FROM team_members m"
                                        + " JOIN teams t ON t.id = m.team_id"
                                        + " JOIN users u ON u.id = m.user_id"
                                        + " WHERE t.name = '스터디메이트'",
                                String.class))
                .containsExactlyInAnyOrder(
                        "minjun@example.com OWNER",
                        "seoyeon@example.com MEMBER",
                        "jiho@example.com MEMBER",
                        HERO + " MEMBER");
    }

    // ── WP-8 AC20 ──

    @Test
    void WP8_AC20_시연_팀원은_희망_직무가_있고_주인공은_비어_있다() {
        assertThat(
                        jdbc.queryForList(
                                "SELECT CONCAT(u.email, ' ', COALESCE(u.desired_job, '-'))"
                                        + " FROM team_members m JOIN teams t ON t.id = m.team_id"
                                        + " JOIN users u ON u.id = m.user_id"
                                        + " WHERE t.name = '스터디메이트'",
                                String.class))
                .containsExactlyInAnyOrder(
                        "minjun@example.com SECURITY",
                        "seoyeon@example.com DB",
                        "jiho@example.com UI_UX",
                        HERO + " -");
    }

    // ── AC12 ──

    @Test
    void AC12_다시_적용해도_중복되지_않고_시연_중_만든_행은_그대로다() throws Exception {
        Map<String, Object> before = snapshot();

        rerun(script());
        assertThat(snapshot()).isEqualTo(before);

        long hero = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, HERO);
        long heroReview =
                jdbc.queryForObject(
                        "SELECT MIN(id) FROM concept_reviews WHERE user_id = ?", Long.class, hero);
        String originalReview =
                jdbc.queryForObject(
                        "SELECT content FROM concept_reviews WHERE id = ?",
                        String.class,
                        heroReview);
        try {
            // 시연 중 주인공이 글을 쓰고, 리뷰를 고치고, 바뀐 시드 파일이 다시 적용된다
            jdbc.update(
                    "INSERT INTO posts (user_id, board_type, title, content) VALUES (?, 'FREE',"
                            + " '시연 중에 쓴 글', '내용')",
                    hero);
            jdbc.update(
                    "UPDATE concept_reviews SET content = '시연 중에 고친 리뷰' WHERE id = ?", heroReview);
            jdbc.update("UPDATE users SET bio = '시연 중에 바꾼 소개' WHERE id = ?", hero);
            Map<String, Object> during = snapshot();

            rerun(script() + "\n-- 시드 파일이 바뀌었다\n");

            assertThat(snapshot()).isEqualTo(during);
            assertThat(count("SELECT COUNT(*) FROM posts WHERE title = '시연 중에 쓴 글'")).isEqualTo(1);
            assertThat(
                            jdbc.queryForObject(
                                    "SELECT content FROM concept_reviews WHERE id = ?",
                                    String.class,
                                    heroReview))
                    .isEqualTo("시연 중에 고친 리뷰");
        } finally {
            jdbc.update("DELETE FROM posts WHERE title = '시연 중에 쓴 글'");
            jdbc.update(
                    "UPDATE concept_reviews SET content = ? WHERE id = ?",
                    originalReview,
                    heroReview);
            rerun(script()); // bio를 시드 값으로 되돌린다
        }
    }

    // ── NU-2 AC7: 팀 현황 7일·30일 창이 비지 않게 기동일 기준 최근 활동 ──

    @Test
    void NU2_AC7_팀원의_최근_학습이_기동일_기준_7일_30일_창에_있고_주인공_기록은_만들지_않는다() throws Exception {
        long teamId =
                jdbc.queryForObject(
                        "SELECT t.id FROM teams t JOIN users u ON u.id = t.owner_id"
                                + " WHERE t.name = '스터디메이트' AND u.email = 'minjun@example.com'",
                        Long.class);
        // 시드는 세션 시간대(KST)의 CURDATE() 기준이다. 팀 현황 기간도 KST 오늘까지다
        LocalDate today = jdbc.queryForObject("SELECT CURDATE()", LocalDate.class);
        Map<Long, String> emailById = new LinkedHashMap<>();
        for (String email :
                List.of("minjun@example.com", "seoyeon@example.com", "jiho@example.com", HERO)) {
            emailById.put(
                    jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email),
                    email);
        }

        for (int days : List.of(7, 30)) {
            List<MemberActivity> activities =
                    teamStatusMapper.findActivities(teamId, today.minusDays(days - 1L), today);
            assertThat(activities).hasSize(4);
            for (MemberActivity a : activities) {
                String email = emailById.get(a.userId());
                if (HERO.equals(email)) {
                    continue;
                }
                assertThat(a.quizCount() + a.reviewCount())
                        .as(email + " " + days + "일")
                        .isPositive();
                assertThat(a.lastStudyDate()).as(email).isBetween(today.minusDays(6), today);
                assertThat(a.reviewDone()).as(email + " " + days + "일 복습 완료").isPositive();
            }
        }
        long hero = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, HERO);
        assertThat(count("SELECT COUNT(*) FROM learning_days WHERE user_id = " + hero)).isZero();
        assertThat(count("SELECT COUNT(*) FROM review_plans WHERE user_id = " + hero)).isZero();

        // 기동할 때마다 실행된다(위 기록이 그 결과). 같은 날 다시 실행해도 행이 늘지 않는다
        int learning = count("SELECT COUNT(*) FROM learning_days");
        int plans = count("SELECT COUNT(*) FROM review_plans");
        recentActivitySeed.seed();
        recentActivitySeed.seed();
        assertThat(count("SELECT COUNT(*) FROM learning_days")).isEqualTo(learning);
        assertThat(count("SELECT COUNT(*) FROM review_plans")).isEqualTo(plans);

        // 이름 오타면 JOIN이 그 행을 건너뛴다 → 스크립트가 넣는 끝낸 계획 7건이 모두 있어야 한다
        String scriptPlans =
                "SELECT COUNT(*) FROM review_plans r JOIN users u ON u.id = r.user_id"
                        + " WHERE u.email IN ('minjun@example.com', 'seoyeon@example.com',"
                        + " 'jiho@example.com') AND r.status = 'DONE' AND r.reason = 'MANUAL'"
                        + " AND r.created_at = TIMESTAMP(r.plan_date - INTERVAL 1 DAY)";
        assertThat(count(scriptPlans)).isEqualTo(7);
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM review_plans WHERE done_at > NOW()"
                                        + " AND status = 'DONE'"))
                .isZero();

        // 날이 바뀐 뒤 다시 띄워도(지난 실행 행을 하루 앞으로 옮겨 흉내) 끝낸 계획은 쌓이지 않고 챌린지 달성도는 다시 센 값이다
        jdbc.update(
                "UPDATE review_plans r JOIN users u ON u.id = r.user_id"
                        + " SET r.plan_date = r.plan_date - INTERVAL 1 DAY,"
                        + " r.created_at = r.created_at - INTERVAL 1 DAY,"
                        + " r.done_at = r.done_at - INTERVAL 1 DAY"
                        + " WHERE u.email IN ('minjun@example.com', 'seoyeon@example.com',"
                        + " 'jiho@example.com') AND r.status = 'DONE' AND r.reason = 'MANUAL'"
                        + " AND r.created_at = TIMESTAMP(r.plan_date - INTERVAL 1 DAY)");
        recentActivitySeed.seed();
        assertThat(count(scriptPlans)).isEqualTo(7);
        assertThat(count("SELECT COUNT(*) FROM review_plans")).isEqualTo(plans);
    }

    // ── 도우미 ──

    private Map<String, Object> snapshot() {
        Map<String, Object> counts = new LinkedHashMap<>();
        for (String table :
                List.of(
                        "users",
                        "follows",
                        "activities",
                        "concept_wishes",
                        "concept_reviews",
                        "posts",
                        "comments",
                        "challenges",
                        "challenge_participants",
                        "teams",
                        "team_members")) {
            counts.put(table, count("SELECT COUNT(*) FROM " + table));
        }
        counts.put(
                "concepts.wish_count",
                jdbc.queryForObject("SELECT SUM(wish_count) FROM concepts", Long.class));
        counts.put(
                "concepts.avg_rating",
                jdbc.queryForObject("SELECT SUM(avg_rating) FROM concepts", String.class));
        return counts;
    }

    private List<Map<String, Object>> demoUsers() {
        return jdbc.queryForList(
                "SELECT email, nickname, password_hash, level, role, status FROM users"
                        + " WHERE email LIKE '%@example.com'");
    }

    private String login(String email) throws Exception {
        String body =
                mockMvc.perform(
                                post("/api/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                objectMapper.writeValueAsString(
                                                        Map.of(
                                                                "email",
                                                                email,
                                                                "password",
                                                                PASSWORD))))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8);
        JsonNode json = objectMapper.readTree(body);
        return json.get("accessToken").asString();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    private static String script() throws IOException {
        return new ClassPathResource(SCRIPT).getContentAsString(StandardCharsets.UTF_8);
    }

    private static void rerun(String sql) throws SQLException {
        try (Connection conn = rootConnection(DEMO_DB)) {
            run(conn, sql);
        }
    }

    private static void run(Connection conn, String sql) {
        ScriptUtils.executeSqlScript(
                conn, new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
    }

    private static String jdbcUrl(String database) {
        return MYSQL.getJdbcUrl().replaceFirst("/vibenote(\\?|$)", "/" + database + "$1");
    }

    /** 데이터베이스를 만들고 권한을 줄 수 있게 root로 붙는다. database가 null이면 기본 DB 없이. */
    private static Connection rootConnection(String database) throws SQLException {
        String url = jdbcUrl(database == null ? "" : database);
        return DriverManager.getConnection(url, "root", MYSQL.getPassword());
    }
}
