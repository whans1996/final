package com.vibenote.concept.selfexplain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.in;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.AnalysisRecovery;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** WP-7b 내 말로 설명하기 (docs/specs/WP-7-learning-loop.md AC32·AC33, G10). Mock LLM으로 실제 실행기에서 처리한다. */
class SelfExplanationTest extends SelfExplanationTestSupport {

    @Autowired AnalysisRecovery recovery;
    @Autowired SelfExplanationService service;
    @Autowired SelfExplanationGenerator generator;
    @Autowired PlatformTransactionManager txManager;

    private ResultActions request(long userId, long conceptId, String json) throws Exception {
        return mockMvc.perform(
                post("/api/concepts/{id}/self-explanations", conceptId)
                        .header("Authorization", bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json));
    }

    private long requestId(long userId, long conceptId) throws Exception {
        String json =
                request(userId, conceptId, body(TEXT))
                        .andExpect(status().isAccepted())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    @Test
    void WP7_AC32_회원이_공개_카드에_설명을_보내면_202_PENDING이고_처리_뒤_DONE과_결과를_본인이_본다() throws Exception {
        long userId = createUser("se1");
        long conceptId = insertConcept("jwt", "PUBLISHED");

        request(userId, conceptId, body(TEXT))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("PENDING"));
        long id =
                jdbc.queryForObject(
                        "SELECT id FROM self_explanations WHERE user_id = ?", Long.class, userId);

        Map<String, Object> row = awaitDone(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("level")).isEqualTo("JUNIOR");
        assertThat(row.get("completed_at")).isNotNull();

        mockMvc.perform(
                        get("/api/self-explanations/{id}", id)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.conceptId").value(conceptId))
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.text").value(TEXT))
                .andExpect(jsonPath("$.result.covered").isArray())
                .andExpect(jsonPath("$.result.missing").isArray())
                .andExpect(jsonPath("$.result.incorrect").isArray())
                .andExpect(
                        jsonPath("$.result.suggestedGrade")
                                .value(in(List.of("AGAIN", "HARD", "GOOD", "EASY"))))
                .andExpect(jsonPath("$.result.feedback").isString())
                .andExpect(jsonPath("$.errorCode").value(nullValue()))
                .andExpect(jsonPath("$.requestedAt").isString());
    }

    @Test
    void WP7_AC32_남의_설명은_404이고_DELETE하면_글과_결과가_지워져_다시_볼_수_없다() throws Exception {
        long owner = createUser("se2a");
        long other = createUser("se2b");
        long conceptId = insertConcept("delete", "PUBLISHED");
        long id = requestId(owner, conceptId);
        awaitDone(id);

        mockMvc.perform(
                        get("/api/self-explanations/{id}", id)
                                .header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CONCEPT_006"));
        mockMvc.perform(
                        delete("/api/self-explanations/{id}", id)
                                .header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        delete("/api/self-explanations/{id}", id)
                                .header("Authorization", bearer(owner)))
                .andExpect(status().isNoContent());

        Map<String, Object> row = row(id);
        assertThat(row.get("text")).isNull();
        assertThat(row.get("result")).isNull();
        assertThat(row.get("deleted_at")).isNotNull();
        mockMvc.perform(
                        get("/api/self-explanations/{id}", id)
                                .header("Authorization", bearer(owner)))
                .andExpect(status().isNotFound());
        mockMvc.perform(
                        delete("/api/self-explanations/{id}", id)
                                .header("Authorization", bearer(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void WP7_AC32_실행기가_집기_전에_지운_요청은_결과_없는_DONE으로_끝나고_실행기는_건너뛰며_한도에는_센다() throws Exception {
        long userId = createUser("se10");
        long conceptId = insertConcept("pending-delete", "PUBLISHED");
        long id = insertExplanation(userId, conceptId, "PENDING", now(), false);

        mockMvc.perform(
                        delete("/api/self-explanations/{id}", id)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isNoContent());
        generator.generate(id);

        Map<String, Object> row = row(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("completed_at")).isNotNull();
        assertThat(row.get("result")).isNull();
        assertThat(row.get("text")).isNull();
        mockMvc.perform(get("/api/users/me/ai-usage").header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[3].kind").value("SELF_EXPLANATION"))
                .andExpect(jsonPath("$.items[3].used").value(1));
    }

    @Test
    void WP7_AC32_탈퇴하면_그_회원의_설명은_지운_것까지_모두_지우고_남의_설명은_남긴다() {
        long leaving = createUser("se9a");
        long staying = createUser("se9b");
        long conceptId = insertConcept("withdraw", "PUBLISHED");
        insertExplanation(leaving, conceptId, "DONE", now(), false);
        insertExplanation(leaving, conceptId, "PENDING", now(), true);
        long others = insertExplanation(staying, conceptId, "DONE", now(), false);

        service.removeAllOf(leaving);

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM self_explanations WHERE user_id = ?",
                                Integer.class,
                                leaving))
                .isZero();
        assertThat(row(others).get("text")).isEqualTo(TEXT);
    }

    @Test
    void WP7_AC32_카드의_내_설명은_지운_것을_빼고_최근_순으로_5개까지_본다() throws Exception {
        long userId = createUser("se3");
        long other = createUser("se3b");
        long conceptId = insertConcept("list", "PUBLISHED");
        LocalDateTime base = now().minusHours(1);
        for (int i = 0; i < 6; i++) {
            insertExplanation(userId, conceptId, "DONE", base.plusMinutes(i), false);
        }
        long deleted = insertExplanation(userId, conceptId, "DONE", base.plusMinutes(10), true);
        insertExplanation(other, conceptId, "DONE", base.plusMinutes(11), false);

        mockMvc.perform(
                        get("/api/concepts/{id}/self-explanations", conceptId)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.items[0].requestedAt").value(containsString("T")))
                .andExpect(jsonPath("$.items[?(@.id == " + deleted + ")]").isEmpty());
    }

    @Test
    void WP7_AC32_공개되지_않은_카드는_404이고_비로그인은_401이다() throws Exception {
        long userId = createUser("se4");
        long hidden = insertConcept("hidden", "HIDDEN");

        request(userId, hidden, body(TEXT))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CONCEPT_404"));
        mockMvc.perform(
                        post("/api/concepts/{id}/self-explanations", hidden)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body(TEXT)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void WP7_AC33_글은_앞뒤_공백을_뺀_30자_미만이거나_1000자_초과면_400이다() throws Exception {
        long userId = createUser("se5");
        long conceptId = insertConcept("length", "PUBLISHED");

        request(userId, conceptId, body("   짧은 설명입니다." + " ".repeat(40)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.text").exists());
        request(userId, conceptId, body("가".repeat(1001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.text").exists());
        request(userId, conceptId, body(null)).andExpect(status().isBadRequest());
        request(userId, conceptId, body("가".repeat(1000))).andExpect(status().isAccepted());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM self_explanations WHERE user_id = ?",
                                Integer.class,
                                userId))
                .isEqualTo(1);
    }

    @Test
    void WP7_AC33_오늘_FAILED가_아닌_요청이_20개면_429_CONCEPT_004이고_FAILED와_어제_요청은_세지_않고_지운_요청은_센다()
            throws Exception {
        long userId = createUser("se6");
        long conceptId = insertConcept("limit", "PUBLISHED");
        // 자정 직후에 돌려도 어제로 넘어가지 않게 오늘 0시로 둔다 (reviewer)
        LocalDateTime today = now().toLocalDate().atStartOfDay();
        for (int i = 0; i < 18; i++) {
            insertExplanation(userId, conceptId, "DONE", today, false);
        }
        insertExplanation(userId, conceptId, "DONE", today, true);
        for (int i = 0; i < 3; i++) {
            insertExplanation(userId, conceptId, "FAILED", today, false);
        }
        insertExplanation(userId, conceptId, "DONE", now().minusDays(1), false);

        // 19개 썼으므로 20번째는 받는다
        long id = requestId(userId, conceptId);
        awaitDone(id);

        request(userId, conceptId, body(TEXT))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("CONCEPT_004"))
                .andExpect(
                        jsonPath("$.message").value("오늘 설명 피드백 횟수(20회)를 모두 썼습니다. 내일 다시 받을 수 있어요."));
    }

    /**
     * Codex 리뷰 P1: REPEATABLE READ에서 회원을 잠그기 전에 일반 SELECT(카드 조회)로 스냅샷을 잡으면, 잠금을 기다리는 동안 다른 요청이 커밋한
     * 행을 한도 셈에서 보지 못해 20회를 넘긴다. 회원 잠금을 첫 조회로 둔다.
     */
    @Test
    void WP7_AC33_남은_1회에_동시에_요청해도_잠금을_기다린_요청은_앞_요청을_세어_429다() throws Exception {
        long userId = createUser("se11");
        long conceptId = insertConcept("race", "PUBLISHED");
        LocalDateTime today = now().toLocalDate().atStartOfDay();
        for (int i = 0; i < 19; i++) {
            insertExplanation(userId, conceptId, "DONE", today, false);
        }
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<?>[] waiting = new Future<?>[1];
            new TransactionTemplate(txManager)
                    .executeWithoutResult(
                            tx -> {
                                // 앞 요청이 회원을 잠근 상태
                                jdbc.queryForObject(
                                        "SELECT id FROM users WHERE id = ? FOR UPDATE",
                                        Long.class,
                                        userId);
                                waiting[0] =
                                        pool.submit(
                                                () ->
                                                        service.request(
                                                                userId,
                                                                conceptId,
                                                                new SelfExplanationRequest(TEXT)));
                                awaitLockWait();
                                // 앞 요청이 20번째 행을 넣고 커밋한다
                                insertExplanation(userId, conceptId, "PENDING", now(), false);
                            });
            assertThatCode(() -> waiting[0].get(10, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(BusinessException.class)
                    .cause()
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(ErrorCode.CONCEPT_004);
        } finally {
            pool.shutdownNow();
        }
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM self_explanations WHERE user_id = ?",
                                Integer.class,
                                userId))
                .isEqualTo(20);
    }

    /** 다른 스레드의 요청이 회원 잠금을 기다릴 때까지 (최대 5초). 잠금이 없으면 바로 끝나므로 실행 중으로 보이면 기다리는 중이다. */
    private void awaitLockWait() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            // innodb_trx는 PROCESS 권한이 필요해, 같은 계정 연결이 보이는 PROCESSLIST에서 다른 연결의 회원 잠금 SQL이 실행 중인지 본다
            Integer waiting =
                    jdbc.queryForObject(
                            "SELECT COUNT(*) FROM information_schema.PROCESSLIST WHERE ID <>"
                                    + " CONNECTION_ID() AND INFO LIKE '%FROM users WHERE id = %FOR"
                                    + " UPDATE%'",
                            Integer.class);
            if (waiting != null && waiting > 0) {
                return;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
        }
        throw new AssertionError("요청이 회원 잠금을 기다리지 않았다");
    }

    @Test
    void WP7_AC33_사용량_API_네_번째_항목이_SELF_EXPLANATION이다() throws Exception {
        long userId = createUser("se7");
        long conceptId = insertConcept("usage", "PUBLISHED");
        insertExplanation(userId, conceptId, "DONE", now(), false);
        insertExplanation(userId, conceptId, "PENDING", now(), true);
        insertExplanation(userId, conceptId, "FAILED", now(), false);

        mockMvc.perform(get("/api/users/me/ai-usage").header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[3].kind").value("SELF_EXPLANATION"))
                .andExpect(jsonPath("$.items[3].limit").value(20))
                .andExpect(jsonPath("$.items[3].used").value(2))
                .andExpect(jsonPath("$.items[3].remaining").value(18));
    }

    @Test
    void WP7_AC33_재시작하면_PENDING_설명은_FAILED_ANALYSIS_500이고_다시_요청할_수_있다() throws Exception {
        long userId = createUser("se8");
        long conceptId = insertConcept("restart", "PUBLISHED");
        long pending = insertExplanation(userId, conceptId, "PENDING", now(), false);

        recovery.recover();

        Map<String, Object> row = row(pending);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(row.get("completed_at")).isNotNull();
        mockMvc.perform(
                        get("/api/self-explanations/{id}", pending)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("ANALYSIS_500"))
                .andExpect(jsonPath("$.result").value(nullValue()));
        request(userId, conceptId, body(TEXT)).andExpect(status().isAccepted());
    }
}
