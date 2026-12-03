package com.vibenote.concept.review;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.concept.review.dto.ConceptReviewRequest;
import com.vibenote.concept.review.dto.ConceptReviewSaveResponse;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * F-11 AC3: 같은 카드에 동시에 리뷰를 쓰면, 카드 행 잠금을 기다린 쪽의 응답 {@code reviewCount}·{@code avgRating}이 먼저 커밋된 리뷰를
 * 포함한다. 잠금보다 먼저 일반 SELECT를 하면 REPEATABLE READ 스냅샷이 잠금 전에 잡혀 앞 트랜잭션의 커밋을 놓친다. 테스트 트랜잭션 없이 실제로 커밋하고
 * 끝나면 지운다.
 */
class ConceptReviewConcurrencyTest extends IntegrationTestBase {

    @Autowired ConceptReviewService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager txManager;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM concepts WHERE category = 'f11-conc'"); // 리뷰는 CASCADE
        jdbc.update("DELETE FROM users WHERE email LIKE '%@f11conc.test'"); // 활동은 CASCADE
    }

    private long user(String name) {
        jdbc.update(
                "INSERT INTO users (email, password_hash, nickname) VALUES (?, 'hash', ?)",
                name + "@f11conc.test",
                name);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long concept() {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'f11-conc', 'JUNIOR', '요약', 'PUBLISHED', 'AI')",
                "f11-conc 카드 " + System.nanoTime());
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void AC3_잠금을_기다린_작성은_먼저_커밋된_리뷰를_포함해_평점과_리뷰_수를_돌려준다() throws Exception {
        long u1 = user("f11conc1");
        long u2 = user("f11conc2");
        long c = concept();
        TransactionTemplate tx = new TransactionTemplate(txManager);
        CountDownLatch t1Locked = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);

        // T1: 카드 행을 잠그고 리뷰(4점)를 넣은 채, T2가 시작해 잠금을 기다릴 때까지 커밋을 미룬다
        CompletableFuture<Void> t1 =
                CompletableFuture.runAsync(
                        () ->
                                tx.executeWithoutResult(
                                        s -> {
                                            jdbc.queryForObject(
                                                    "SELECT id FROM concepts WHERE id = ? FOR"
                                                            + " UPDATE",
                                                    Long.class,
                                                    c);
                                            jdbc.update(
                                                    "INSERT INTO concept_reviews (concept_id,"
                                                        + " user_id, rating, content) VALUES (?, ?,"
                                                        + " 4, '먼저')",
                                                    c,
                                                    u1);
                                            t1Locked.countDown();
                                            await(t2Started);
                                            sleep(500); // T2가 잠금을 기다리기 시작할 시간
                                        }));
        // T2: 서비스로 리뷰(2점)를 쓴다
        CompletableFuture<ConceptReviewSaveResponse> t2 =
                CompletableFuture.supplyAsync(
                        () -> {
                            await(t1Locked);
                            t2Started.countDown();
                            return service.create(c, u2, new ConceptReviewRequest(2, "나중"));
                        });

        t1.get(30, TimeUnit.SECONDS);
        ConceptReviewSaveResponse saved = t2.get(30, TimeUnit.SECONDS);
        assertThat(saved.reviewCount()).isEqualTo(2);
        assertThat(saved.avgRating()).isEqualTo(3.0);
    }

    /**
     * #329: 리뷰 쓰기는 회원 행을 카드 행보다 먼저 잠근다. 찜·복습 추가는 회원 행 → 카드 행(외래 키 공유 잠금) 순서이므로, 리뷰가 카드 행을 먼저 배타
     * 잠금하면 같은 회원·카드의 두 요청이 서로 기다린다(교착). T1이 회원 행을 잡은 동안 T2(리뷰 작성)는 회원 행에서 기다리고, 그동안 카드 행은 비어 있어야
     * 한다.
     */
    @Test
    void issue329_리뷰_작성은_카드_행보다_회원_행을_먼저_잠근다() throws Exception {
        long u = user("f11conc329");
        long c = concept();
        TransactionTemplate tx = new TransactionTemplate(txManager);
        CountDownLatch t1Locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        CompletableFuture<Void> t1 =
                CompletableFuture.runAsync(
                        () ->
                                tx.executeWithoutResult(
                                        s -> {
                                            jdbc.queryForObject(
                                                    "SELECT id FROM users WHERE id = ? FOR UPDATE",
                                                    Long.class,
                                                    u);
                                            t1Locked.countDown();
                                            await(release);
                                        }));
        await(t1Locked);
        CompletableFuture<ConceptReviewSaveResponse> t2 =
                CompletableFuture.supplyAsync(
                        () -> service.create(c, u, new ConceptReviewRequest(5, "순서")));
        try {
            awaitLockWait();
            // T2가 회원 행에서 기다리는 동안 카드 행은 아무도 잠그지 않았다
            Long locked =
                    tx.execute(
                            s ->
                                    jdbc.queryForObject(
                                            "SELECT id FROM concepts WHERE id = ? FOR UPDATE"
                                                    + " NOWAIT",
                                            Long.class,
                                            c));
            assertThat(locked).isEqualTo(c);
        } finally {
            release.countDown();
        }

        t1.get(30, TimeUnit.SECONDS);
        assertThat(t2.get(30, TimeUnit.SECONDS).reviewCount()).isEqualTo(1);
    }

    /** 다른 트랜잭션이 행 잠금을 기다리기 시작할 때까지 기다린다 (최대 10초, {@code ReviewPlanConcurrencyTest}와 같다). */
    private static void awaitLockWait() {
        JdbcTemplate root =
                new JdbcTemplate(
                        new DriverManagerDataSource(
                                MYSQL.getJdbcUrl(), "root", MYSQL.getPassword()));
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (root.queryForObject(
                        "SELECT COUNT(*) FROM performance_schema.data_lock_waits", Integer.class)
                == 0) {
            if (System.nanoTime() > deadline) {
                throw new IllegalStateException("T2가 잠금을 기다리지 않음");
            }
            sleep(50);
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("래치 대기 시간 초과");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
