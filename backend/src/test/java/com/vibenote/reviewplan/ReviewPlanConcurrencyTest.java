package com.vibenote.reviewplan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.reviewplan.ReviewPlanService.WrongResult;
import com.vibenote.reviewplan.dto.NcsPlanAddResponse;
import com.vibenote.reviewplan.dto.ReviewPlanItemResponse;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * F-14 AC6·AC7: 다른 회원 둘이 동시에 제출해 오답 복습 계획을 같은 인덱스 gap에 넣어도 데드락으로 한쪽 풀이가 롤백되지 않는다. 두 트랜잭션의 문장 순서를
 * 래치로 고정한다 (T1 첫 행 → T2 한 행 → T1 두 번째 행).
 */
class ReviewPlanConcurrencyTest extends IntegrationTestBase {

    private static final LocalDate TOMORROW = LocalDate.of(2026, 11, 20);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 19, 10, 0);

    @Autowired ReviewPlanMapper mapper;
    @Autowired ReviewPlanService service;
    @Autowired UserService userService;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager txManager;
    @Autowired Clock clock;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@f14rpc.test'");
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'f14rpc-test-%'");
        jdbc.update("DELETE FROM concept_ncs_units WHERE ncs_code LIKE 'K2BT%'");
        jdbc.update("DELETE FROM ncs_units WHERE code LIKE 'K2BT%'");
    }

    private long user(String name) {
        return userService.signup(
                new SignupRequest(name + "@f14rpc.test", "vibe1234", name, "JUNIOR"));
    }

    private long concept(String name) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'spring', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                name);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void AC7_다른_회원이_동시에_오답_계획을_넣어도_둘_다_커밋된다() throws Exception {
        long u1 = user("f14rpc1");
        long u2 = user("f14rpc2");
        long c1 = concept("f14rpc-test-1");
        long c2 = concept("f14rpc-test-2");
        TransactionTemplate tx = new TransactionTemplate(txManager);
        CountDownLatch t1First = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);

        CompletableFuture<Integer> t1 =
                CompletableFuture.supplyAsync(
                        () ->
                                tx.execute(
                                        s -> {
                                            int n =
                                                    mapper.insertIgnoringDuplicate(
                                                            u1, c1, TOMORROW, "WRONG", NOW);
                                            t1First.countDown();
                                            await(t2Started);
                                            sleep(500); // T2의 INSERT가 락을 기다리기 시작할 시간
                                            return n
                                                    + mapper.insertIgnoringDuplicate(
                                                            u1, c2, TOMORROW, "WRONG", NOW);
                                        }));
        CompletableFuture<Integer> t2 =
                CompletableFuture.supplyAsync(
                        () ->
                                tx.execute(
                                        s -> {
                                            await(t1First);
                                            t2Started.countDown();
                                            return mapper.insertIgnoringDuplicate(
                                                    u2, c1, TOMORROW, "WRONG", NOW);
                                        }));

        assertThat(t1.get(30, TimeUnit.SECONDS)).isEqualTo(2);
        assertThat(t2.get(30, TimeUnit.SECONDS)).isEqualTo(1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id IN (?, ?)",
                                Integer.class,
                                u1,
                                u2))
                .isEqualTo(3);
    }

    /**
     * L-1c AC4·AC5 (PR 리뷰 지적): 같은 회원이 같은 개념을 두 탭에서 동시에 틀려도 TODO는 하나다. T1이 내일 TODO를 넣고 커밋을 미루는 동안
     * T2는 TODO를 못 보고 같은 날짜에 넣으려다 잠금을 기다린다. T1이 커밋하면 T2는 중복으로 무시되는데, 이때 모레로 넘어가지 않고 T1의 TODO를 이미
     * 있음으로 알린다.
     */
    @Test
    void L1c_AC5_같은_회원이_동시에_같은_개념을_틀려도_TODO는_하나다() throws Exception {
        long u = user("l1crpc");
        long c = concept("f14rpc-test-l1c");
        TransactionTemplate tx = new TransactionTemplate(txManager);
        tx.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED); // QuizService.submit과 같다
        CountDownLatch t1Inserted = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);

        CompletableFuture<List<WrongResult>> t1 =
                CompletableFuture.supplyAsync(
                        () ->
                                tx.execute(
                                        s -> {
                                            List<WrongResult> r =
                                                    service.addWrongAnswers(
                                                            u, List.of(c), TOMORROW);
                                            t1Inserted.countDown();
                                            await(t2Started);
                                            awaitLockWait();
                                            return r;
                                        }));
        CompletableFuture<List<WrongResult>> t2 =
                CompletableFuture.supplyAsync(
                        () -> {
                            await(t1Inserted);
                            return tx.execute(
                                    s -> {
                                        t2Started.countDown();
                                        return service.addWrongAnswers(u, List.of(c), TOMORROW);
                                    });
                        });

        assertThat(t1.get(30, TimeUnit.SECONDS))
                .containsExactly(new WrongResult(c, true, TOMORROW));
        assertThat(t2.get(30, TimeUnit.SECONDS))
                .containsExactly(new WrongResult(c, false, TOMORROW));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND status ="
                                        + " 'TODO'",
                                Integer.class,
                                u))
                .isEqualTo(1);
    }

    @Test
    void K2b_AC8_같은_회원이_같은_능력단위를_동시에_담아도_카드마다_TODO는_하나다() throws Exception {
        long u = user("k2brpc");
        jdbc.update(
                "INSERT INTO ncs_units (code, name, level, definition, large_class, middle_class,"
                        + " small_class, sub_class) VALUES ('K2BT_RPC', '화면 구현', 3, '정의', '정보통신',"
                        + " '정보기술', '정보기술개발', '응용SW엔지니어링')");
        for (String name : new String[] {"a", "b", "c"}) {
            long id = concept("f14rpc-test-k2b-" + name);
            jdbc.update(
                    "INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, 'K2BT_RPC')",
                    id);
        }
        TransactionTemplate tx = new TransactionTemplate(txManager); // 컨트롤러와 같은 기본 격리
        CountDownLatch t1Inserted = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);

        CompletableFuture<NcsPlanAddResponse> t1 =
                CompletableFuture.supplyAsync(
                        () ->
                                tx.execute(
                                        s -> {
                                            NcsPlanAddResponse r =
                                                    service.addNcsUnit(u, "K2BT_RPC", null);
                                            t1Inserted.countDown();
                                            await(t2Started);
                                            awaitLockWait();
                                            return r;
                                        }));
        CompletableFuture<NcsPlanAddResponse> t2 =
                CompletableFuture.supplyAsync(
                        () -> {
                            await(t1Inserted);
                            return tx.execute(
                                    s -> {
                                        t2Started.countDown();
                                        return service.addNcsUnit(u, "K2BT_RPC", null);
                                    });
                        });

        NcsPlanAddResponse r1 = t1.get(30, TimeUnit.SECONDS);
        NcsPlanAddResponse r2 = t2.get(30, TimeUnit.SECONDS);
        assertThat(r1.added()).hasSize(3);
        assertThat(r2.added()).isEmpty();
        assertThat(r2.skippedPlanned()).isEqualTo(3);
        assertThat(r1.added().stream().map(ReviewPlanItemResponse::id).distinct().count())
                .isEqualTo(3);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND status ="
                                        + " 'TODO'",
                                Integer.class,
                                u))
                .isEqualTo(3);
    }

    /**
     * #329: 같은 회원이 같은 능력단위를 다른 날짜로 동시에 담아도 카드마다 TODO는 하나다. T1이 내일 날짜로 넣고 커밋을 미루는 동안 T2(모레)의 INSERT는
     * {@code uk_review_plans_one_todo}(V27)에서 기다리고, T1이 커밋하면 중복으로 무시된다. 제약이 없으면 T2는 T1의 미커밋 TODO를 못
     * 보고 키가 다른 행을 넣는다.
     */
    @Test
    void issue329_같은_회원이_다른_날짜로_동시에_담아도_카드마다_TODO는_하나다() throws Exception {
        long u = user("i329ncs");
        jdbc.update(
                "INSERT INTO ncs_units (code, name, level, definition, large_class, middle_class,"
                        + " small_class, sub_class) VALUES ('K2BT_329', '화면 구현', 3, '정의', '정보통신',"
                        + " '정보기술', '정보기술개발', '응용SW엔지니어링')");
        for (String name : new String[] {"a", "b"}) {
            long id = concept("f14rpc-test-329-" + name);
            jdbc.update(
                    "INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, 'K2BT_329')",
                    id);
        }
        LocalDate day1 = LocalDate.now(clock).plusDays(1);
        LocalDate day2 = LocalDate.now(clock).plusDays(2);
        TransactionTemplate tx = new TransactionTemplate(txManager); // 컨트롤러와 같은 기본 격리
        CountDownLatch t1Inserted = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);

        CompletableFuture<NcsPlanAddResponse> t1 =
                CompletableFuture.supplyAsync(
                        () ->
                                tx.execute(
                                        s -> {
                                            NcsPlanAddResponse r =
                                                    service.addNcsUnit(u, "K2BT_329", day1);
                                            t1Inserted.countDown();
                                            await(t2Started);
                                            awaitLockWait();
                                            return r;
                                        }));
        CompletableFuture<NcsPlanAddResponse> t2 =
                CompletableFuture.supplyAsync(
                        () -> {
                            await(t1Inserted);
                            return tx.execute(
                                    s -> {
                                        t2Started.countDown();
                                        return service.addNcsUnit(u, "K2BT_329", day2);
                                    });
                        });

        assertThat(t1.get(30, TimeUnit.SECONDS).added()).hasSize(2);
        NcsPlanAddResponse r2 = t2.get(30, TimeUnit.SECONDS);
        assertThat(r2.added()).isEmpty();
        assertThat(r2.skippedPlanned()).isEqualTo(2);
        assertThat(todoCount(u)).isEqualTo(2);
    }

    /**
     * #329 동작 확인: 직접 추가(다른 날짜)가 먼저 넣고 커밋을 미루면 퀴즈 오답 쪽은 기다린 뒤 그 TODO를 이미 있음으로 알린다. 오답 쪽은 원래도 TODO를
     * 잠금 읽기로 보므로 제약 전에도 통과한다 (회귀는 반대 순서·되돌림 테스트가 잡는다).
     */
    @Test
    void issue329_직접_추가와_오답이_다른_날짜로_동시에_들어와도_TODO는_하나다() throws Exception {
        long u = user("i329mix");
        long c = concept("f14rpc-test-329-mix");
        LocalDate manualDate = LocalDate.now(clock).plusDays(3);
        LocalDate wrongFirst = LocalDate.now(clock).plusDays(1);
        TransactionTemplate tx = new TransactionTemplate(txManager);
        TransactionTemplate quizTx = new TransactionTemplate(txManager);
        quizTx.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED); // QuizService.submit과 같다
        CountDownLatch t1Inserted = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);

        CompletableFuture<ReviewPlanItemResponse> t1 =
                CompletableFuture.supplyAsync(
                        () ->
                                tx.execute(
                                        s -> {
                                            ReviewPlanItemResponse r =
                                                    service.addManual(u, c, manualDate);
                                            t1Inserted.countDown();
                                            await(t2Started);
                                            awaitLockWait();
                                            return r;
                                        }));
        CompletableFuture<List<WrongResult>> t2 =
                CompletableFuture.supplyAsync(
                        () -> {
                            await(t1Inserted);
                            return quizTx.execute(
                                    s -> {
                                        t2Started.countDown();
                                        service.lockForQuiz(u, List.of(c));
                                        return service.addWrongAnswers(u, List.of(c), wrongFirst);
                                    });
                        });

        assertThat(t1.get(30, TimeUnit.SECONDS).planDate()).isEqualTo(manualDate);
        assertThat(t2.get(30, TimeUnit.SECONDS))
                .containsExactly(new WrongResult(c, false, manualDate));
        assertThat(todoCount(u)).isEqualTo(1);
    }

    /**
     * #329: 퀴즈 오답이 먼저 TODO를 넣고 커밋을 미루는 동안 같은 카드를 다른 날짜로 직접 추가하면, 직접 추가의 INSERT는 {@code
     * uk_review_plans_one_todo}에서 기다린 뒤 중복으로 무시되어 REVIEW_PLAN_409다. 잠금이 없으면 직접 추가는 잠그지 않는
     * 읽기(existsTodo)로 미커밋 TODO를 못 보고 다른 날짜에 넣는다.
     */
    @Test
    void issue329_오답이_먼저_넣은_카드를_다른_날짜로_직접_추가하면_409다() throws Exception {
        long u = user("i329rev");
        long c = concept("f14rpc-test-329-rev");
        LocalDate wrongFirst = LocalDate.now(clock).plusDays(1);
        LocalDate manualDate = LocalDate.now(clock).plusDays(3);
        TransactionTemplate tx = new TransactionTemplate(txManager);
        TransactionTemplate quizTx = new TransactionTemplate(txManager);
        quizTx.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED); // QuizService.submit과 같다
        CountDownLatch t1Inserted = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);

        CompletableFuture<List<WrongResult>> t1 =
                CompletableFuture.supplyAsync(
                        () ->
                                quizTx.execute(
                                        s -> {
                                            service.lockForQuiz(u, List.of(c));
                                            List<WrongResult> r =
                                                    service.addWrongAnswers(
                                                            u, List.of(c), wrongFirst);
                                            t1Inserted.countDown();
                                            await(t2Started);
                                            awaitLockWait();
                                            return r;
                                        }));
        CompletableFuture<ReviewPlanItemResponse> t2 =
                CompletableFuture.supplyAsync(
                        () -> {
                            await(t1Inserted);
                            return tx.execute(
                                    s -> {
                                        t2Started.countDown();
                                        return service.addManual(u, c, manualDate);
                                    });
                        });

        assertThat(t1.get(30, TimeUnit.SECONDS))
                .containsExactly(new WrongResult(c, true, wrongFirst));
        assertThatThrownBy(() -> t2.get(30, TimeUnit.SECONDS))
                .hasCauseInstanceOf(BusinessException.class)
                .cause()
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.REVIEW_PLAN_409);
        assertThat(todoCount(u)).isEqualTo(1);
    }

    /**
     * #329: 같은 카드를 다른 날짜로 직접 추가하고 커밋을 미루는 동안 DONE 계획을 TODO로 되돌리면, 되돌림의 UPDATE는 {@code
     * uk_review_plans_one_todo}에서 기다린 뒤 중복 키로 실패해 REVIEW_PLAN_409다. 잠금이 없으면 되돌림은 잠그지 않는
     * 읽기(existsOtherTodo)로 미커밋 TODO를 못 보고 TODO를 하나 더 만든다.
     */
    @Test
    void issue329_직접_추가가_넣은_카드의_다른_날짜_계획을_되돌리면_409다() throws Exception {
        long u = user("i329undo");
        long c = concept("f14rpc-test-329-undo");
        LocalDate doneDate = LocalDate.now(clock);
        LocalDate manualDate = LocalDate.now(clock).plusDays(2);
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, ?, 'DONE', 'MANUAL', ?, 'CHECK')",
                u,
                c,
                doneDate,
                doneDate.atTime(9, 0));
        long donePlan = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        TransactionTemplate tx = new TransactionTemplate(txManager);
        CountDownLatch t1Inserted = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);

        CompletableFuture<ReviewPlanItemResponse> t1 =
                CompletableFuture.supplyAsync(
                        () ->
                                tx.execute(
                                        s -> {
                                            ReviewPlanItemResponse r =
                                                    service.addManual(u, c, manualDate);
                                            t1Inserted.countDown();
                                            await(t2Started);
                                            awaitLockWait();
                                            return r;
                                        }));
        CompletableFuture<ReviewPlanItemResponse> t2 =
                CompletableFuture.supplyAsync(
                        () -> {
                            await(t1Inserted);
                            t2Started.countDown();
                            return service.changeStatus(u, donePlan, ReviewPlanStatus.TODO);
                        });

        assertThat(t1.get(30, TimeUnit.SECONDS).planDate()).isEqualTo(manualDate);
        assertThatThrownBy(() -> t2.get(30, TimeUnit.SECONDS))
                .hasCauseInstanceOf(BusinessException.class)
                .cause()
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.REVIEW_PLAN_409);
        assertThat(todoCount(u)).isEqualTo(1);
    }

    /** #329 V27: DB가 회원·카드당 TODO를 하나로 강제한다. DONE은 여러 개 둘 수 있다. */
    @Test
    void issue329_DB는_회원_카드당_TODO를_하나만_허용하고_DONE은_막지_않는다() {
        long u = user("i329db");
        long c = concept("f14rpc-test-329-db");
        LocalDate d1 = LocalDate.now(clock).plusDays(1);
        LocalDate d2 = LocalDate.now(clock).plusDays(2);

        assertThat(mapper.insertIgnoringDuplicate(u, c, d1, "MANUAL", NOW)).isEqualTo(1);
        assertThat(mapper.insertIgnoringDuplicate(u, c, d2, "MANUAL", NOW)).isZero();
        jdbc.update("UPDATE review_plans SET status = 'DONE' WHERE user_id = ?", u);
        assertThat(mapper.insertIgnoringDuplicate(u, c, d2, "MANUAL", NOW)).isEqualTo(1);
        jdbc.update(
                "UPDATE review_plans SET status = 'DONE' WHERE user_id = ? AND plan_date = ?",
                u,
                d2);
        assertThat(mapper.insertIgnoringDuplicate(u, c, d2.plusDays(1), "MANUAL", NOW))
                .isEqualTo(1);
        assertThat(todoCount(u)).isEqualTo(1);
        assertThatThrownBy(
                        () ->
                                jdbc.update(
                                        "UPDATE review_plans SET status = 'TODO' WHERE user_id = ?"
                                                + " AND plan_date = ?",
                                        u,
                                        d1))
                .isInstanceOf(DuplicateKeyException.class);
    }

    private int todoCount(long userId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND status = 'TODO'",
                Integer.class,
                userId);
    }

    /**
     * 다른 트랜잭션이 행 잠금을 기다리기 시작할 때까지 기다린다 (최대 10초). 앱 계정은 performance_schema를 읽을 수 없어 테스트 컨테이너의 root로
     * 본다 ({@code ChallengeTallyIsolationTest}와 같다).
     */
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
