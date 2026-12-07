package com.vibenote.concept;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.myquestion.MyQuestionRequest;
import com.vibenote.concept.myquestion.MyQuestionService;
import com.vibenote.concept.myquestion.MyQuestionType;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * WP-7b 내 문항 20개 상한의 동시성 (AC13, PR #424 Codex 리뷰). 회원 행을 잠근 뒤 센 개수가 잠금 전에 잡힌 REPEATABLE READ 스냅샷이면,
 * 다른 요청이 그사이 커밋한 문항을 못 보고 상한을 넘는다. 커밋이 필요하므로 트랜잭션 롤백 대신 직접 지운다.
 */
class MyQuestionConcurrencyTest extends IntegrationTestBase {

    private static final MyQuestionRequest OX =
            new MyQuestionRequest(
                    MyQuestionType.OX, "JWT는 서버에 세션을 저장한다.", List.of("맞다", "아니다"), 1, null);

    @Autowired JdbcTemplate jdbc;
    @Autowired UserService userService;
    @Autowired MyQuestionService service;
    @Autowired TransactionTemplate transactions;

    @AfterEach
    void cleanUp() {
        jdbc.update(
                "DELETE FROM user_questions WHERE user_id IN (SELECT id FROM users WHERE email"
                        + " LIKE '%@wp7bconc.test')");
        jdbc.update("DELETE FROM users WHERE email LIKE '%@wp7bconc.test'");
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'zmqc %'");
    }

    @Test
    void WP7_AC13_다른_요청이_그사이_커밋한_문항까지_세어_20개를_넘기지_않는다() {
        long me =
                userService.signup(
                        new SignupRequest("a@wp7bconc.test", "vibe1234", "wp7bconc", "JUNIOR"));
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source) VALUES"
                        + " ('zmqc JWT', 'cs', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')");
        long card = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        for (int i = 0; i < 19; i++) {
            service.create(me, card, OX);
        }

        assertThatThrownBy(
                        () ->
                                transactions.executeWithoutResult(
                                        status -> {
                                            // 이 트랜잭션의 스냅샷을 먼저 잡는다 (19개)
                                            jdbc.queryForObject(
                                                    "SELECT COUNT(*) FROM user_questions",
                                                    Integer.class);
                                            // 그사이 다른 요청이 20번째를 커밋한다
                                            Thread other =
                                                    new Thread(() -> service.create(me, card, OX));
                                            other.start();
                                            try {
                                                other.join();
                                            } catch (InterruptedException e) {
                                                throw new IllegalStateException(e);
                                            }
                                            service.create(me, card, OX);
                                        }))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CONCEPT_005);

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM user_questions WHERE user_id = ?",
                                Integer.class,
                                me))
                .isEqualTo(20);
    }
}
