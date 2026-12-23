package com.vibenote.concept.selfexplain;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * WP-7b 내 말로 설명하기 통합 테스트 공통 (docs/specs/WP-7-learning-loop.md AC32·AC33). 회원({@code @wp7se.test})을
 * 지우면 설명이 FK CASCADE로 지워진다. 설명 글은 팀이 직접 쓴 것이다 (eval 데이터 금지, CLAUDE.md 규칙 11).
 */
abstract class SelfExplanationTestSupport extends IntegrationTestBase {

    static final ZoneId KST = ZoneId.of("Asia/Seoul");

    /** 30자 이상 설명 (팀이 쓴 글). */
    static final String TEXT = "JWT는 서버가 세션을 저장하지 않고, 토큰에 담긴 정보와 서명으로 요청한 사람이 누구인지 확인하는 방식이다.";

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@wp7se.test'");
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'WP7SE-%'");
    }

    long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp7se.test", "vibe1234", name, "JUNIOR"));
    }

    String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    long insertConcept(String name, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, body, summary_junior,"
                        + " body_junior, status, source) VALUES (?, 'security', 'JUNIOR', '공통 요약',"
                        + " '공통 본문', '주니어 요약', '주니어 본문: 서명 검증과 만료', ?, 'SEED')",
                "WP7SE-" + name,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** 설명 행을 직접 넣는다 (한도·재시작 준비). */
    long insertExplanation(
            long userId,
            long conceptId,
            String status,
            LocalDateTime requestedAt,
            boolean deleted) {
        jdbc.update(
                "INSERT INTO self_explanations (user_id, concept_id, level, text, status,"
                        + " requested_at, deleted_at) VALUES (?, ?, 'JUNIOR', ?, ?, ?, ?)",
                userId,
                conceptId,
                deleted ? null : TEXT,
                status,
                requestedAt,
                deleted ? requestedAt : null);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    Map<String, Object> row(long id) {
        return jdbc.queryForMap("SELECT * FROM self_explanations WHERE id = ?", id);
    }

    /** 비동기 처리가 끝날 때까지 기다린다 (최대 15초). */
    Map<String, Object> awaitDone(long id) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline) {
            Map<String, Object> row = row(id);
            if (!"PENDING".equals(row.get("status"))) {
                return row;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("설명 " + id + "이 15초 안에 끝나지 않음");
    }

    static String body(String text) {
        return "{\"text\":"
                + (text == null ? "null" : "\"" + text.replace("\"", "\\\"") + "\"")
                + "}";
    }

    LocalDateTime now() {
        return LocalDateTime.now(KST).withNano(0);
    }
}
