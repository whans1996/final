package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.quiz.dto.QuizAnswerRequest;
import com.vibenote.quiz.dto.QuizAttemptRequest;
import com.vibenote.quiz.dto.QuizAttemptResponse;
import com.vibenote.reviewplan.ReviewAction;
import com.vibenote.reviewplan.ReviewPlanService;
import com.vibenote.reviewplan.ReviewPlanStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * L-1c AC3 (PR #275 Codex 리뷰): 같은 개념의 다른 퀴즈 둘을 동시에 모두 맞혀도 복습 자동 완료가 빠지지 않는다. T1이 제출하고 커밋을 미루는 동안
 * T2가 제출하면 T2는 그 개념의 계획 행 잠금을 기다린다. T1이 커밋한 뒤 T2는 T1의 정답까지 보고 학습함으로 판정해 TODO를 완료한다.
 */
class QuizSubmitConcurrencyTest extends QuizTestSupport {

    @Autowired QuizService quizService;
    @Autowired PlatformTransactionManager txManager;
    @Autowired ReviewPlanService reviewPlanService;

    /** 모든 문항에 {@code selected}로 답한다 (insertQuestions의 정답은 0). */
    private QuizAttemptRequest answer(List<Long> questionIds, int selected) {
        return new QuizAttemptRequest(
                questionIds.stream().map(id -> new QuizAnswerRequest(id, selected, null)).toList(),
                null);
    }

    private QuizAttemptRequest correct(List<Long> questionIds) {
        return answer(questionIds, 0);
    }

    /** T1이 먼저 제출해 커밋을 미루는 동안 T2가 제출한다. T1은 T2가 행 잠금을 기다리기 시작한 뒤에 커밋한다 (T2가 기다리지 않으면 10초 뒤 실패). */
    private List<QuizAttemptResponse> race(
            long u, long quiz1, QuizAttemptRequest r1, long quiz2, QuizAttemptRequest r2)
            throws Exception {
        TransactionTemplate tx = new TransactionTemplate(txManager);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        CountDownLatch t1Submitted = new CountDownLatch(1);
        CountDownLatch t2Started = new CountDownLatch(1);
        CompletableFuture<QuizAttemptResponse> t1 =
                CompletableFuture.supplyAsync(
                        () ->
                                tx.execute(
                                        s -> {
                                            QuizAttemptResponse r =
                                                    quizService.submit(u, quiz1, r1);
                                            t1Submitted.countDown();
                                            await(t2Started);
                                            awaitLockWait();
                                            return r;
                                        }));
        CompletableFuture<QuizAttemptResponse> t2 =
                CompletableFuture.supplyAsync(
                        () -> {
                            await(t1Submitted);
                            return tx.execute(
                                    s -> {
                                        t2Started.countDown();
                                        return quizService.submit(u, quiz2, r2);
                                    });
                        });
        return List.of(t1.get(30, TimeUnit.SECONDS), t2.get(30, TimeUnit.SECONDS));
    }

    @Test
    void 이슈464_AC1_Codex_같은_퀴즈를_동시에_두_번_제출해도_그날_퀴즈_수는_문항마다_한_번이다() throws Exception {
        long u = createUser("l1c464c");
        long c = insertConcept("f14-test-464-race", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0}, c, c);

        // T1이 그날 학습 기록을 갱신하고 커밋을 미루는 동안 T2가 같은 문항을 제출한다.
        // T2가 T1의 답이 커밋되기 전에 "그날 처음 답한 문항"을 세면 같은 문항을 두 번 센다
        race(u, quiz, correct(q), quiz, correct(q));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT quiz_count FROM learning_days WHERE user_id = ?",
                                Integer.class,
                                u))
                .isEqualTo(2);
    }

    @Test
    void AC3_같은_개념의_다른_퀴즈를_동시에_맞혀도_TODO가_퀴즈로_완료된다() throws Exception {
        long u = createUser("l1cqsc");
        long c = insertConcept("f14-test-l1c-qsc", "PUBLISHED");
        long quiz1 = insertQuiz(insertAnalysis(u, false));
        List<Long> q1 = insertQuestions(quiz1, new int[] {0}, c);
        long quiz2 = insertQuiz(insertAnalysis(u, false));
        List<Long> q2 = insertQuestions(quiz2, new int[] {0}, c);
        insertAttempt(quiz1, u, LocalDateTime.of(2026, 11, 18, 9, 0), q1, 1);
        insertAttempt(quiz2, u, LocalDateTime.of(2026, 11, 18, 9, 5), q2, 1);
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, '2026-11-25', 'TODO', 'WRONG')",
                u,
                c);

        List<QuizAttemptResponse> r = race(u, quiz1, correct(q1), quiz2, correct(q2));

        assertThat(r.get(0).results().get(0).review()).isNull();
        QuizAttemptResponse second = r.get(1);
        assertThat(second.results().get(0).review().action()).isEqualTo(ReviewAction.COMPLETED);
        assertThat(second.results().get(0).review().planDate())
                .isEqualTo(LocalDate.of(2026, 11, 25));
        // WP-7 AC5: 퀴즈 완료는 평가(확신 없으면 HARD)로 다음 회차 TODO를 하나 만든다
        Map<String, Object> row =
                jdbc.queryForMap(
                        "SELECT status, done_via FROM review_plans WHERE user_id = ? AND"
                                + " source_plan_id IS NULL",
                        u);
        assertThat(row).containsEntry("status", "DONE").containsEntry("done_via", "QUIZ");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND status ="
                                        + " 'TODO'",
                                Integer.class,
                                u))
                .isEqualTo(1);
    }

    /**
     * L-1c AC4·AC5 (PR #275 Codex 재리뷰): 정답 제출이 TODO를 완료하고 커밋하기 전에 같은 개념을 틀린 제출이 오면, 틀린 쪽은 바뀌기 전
     * TODO를 "이미 있음"으로 읽지 않고 그 행 잠금을 기다린다. WP-7 AC5부터 완료가 커밋되면 평가(HARD, 단계 0)로 생긴 다음 회차 TODO(내일)가
     * 있으므로 틀린 쪽은 그 TODO를 "이미 있음"으로 본다 (TODO는 여전히 하나).
     */
    @Test
    void AC4_WP7_정답_제출이_TODO를_완료하는_동안_같은_개념을_틀리면_다음_회차를_이미_있음으로_본다() throws Exception {
        long u = createUser("l1cqsw");
        long c = insertConcept("f14-test-l1c-qsw", "PUBLISHED");
        long quiz1 = insertQuiz(insertAnalysis(u, false));
        List<Long> q1 = insertQuestions(quiz1, new int[] {0}, c);
        long quiz2 = insertQuiz(insertAnalysis(u, false));
        List<Long> q2 = insertQuestions(quiz2, new int[] {0}, c);
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, '2026-11-25', 'TODO', 'MANUAL')",
                u,
                c);

        List<QuizAttemptResponse> r = race(u, quiz1, correct(q1), quiz2, answer(q2, 1));

        assertThat(r.get(0).results().get(0).review().action()).isEqualTo(ReviewAction.COMPLETED);
        assertThat(r.get(1).results().get(0).review().action())
                .isEqualTo(ReviewAction.ALREADY_PLANNED);
        assertThat(r.get(1).results().get(0).review().planDate())
                .isEqualTo(LocalDate.of(2026, 11, 20));
        assertThat(
                        jdbc.queryForList(
                                "SELECT plan_date FROM review_plans WHERE user_id = ? AND status ="
                                        + " 'TODO'",
                                LocalDate.class,
                                u))
                .containsExactly(LocalDate.of(2026, 11, 20));
    }

    /**
     * L-1c AC3~AC5 (PR #275 Codex 재리뷰 2회): 제출은 정답·오답 개념의 계획 행을 개념 id 순서로 한 번에 먼저 잠근다. 그래서 A를 틀리고 B를
     * 맞힌 제출과 B를 틀리고 A를 맞힌 제출이 겹쳐도 서로 상대가 잠근 행을 기다리는 교착이 없다. 앞 개념(low)의 행을 다른 트랜잭션이 잡고 있으면 제출은 거기서
     * 기다리고, 뒤 개념(high)의 행은 아직 잠그지 않는다.
     */
    @Test
    void AC3_제출은_정답과_오답_개념의_계획을_개념_순서로_먼저_잠근다() throws Exception {
        long u = createUser("l1cqso");
        long low = insertConcept("f14-test-l1c-qso-low", "PUBLISHED");
        long high = insertConcept("f14-test-l1c-qso-high", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0}, low, high);
        long lowPlan = todo(u, low);
        long highPlan = todo(u, high);
        TransactionTemplate tx = new TransactionTemplate(txManager);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        CompletableFuture<Void> holder =
                CompletableFuture.runAsync(
                        () ->
                                tx.executeWithoutResult(
                                        s -> {
                                            jdbc.queryForList(
                                                    "SELECT id FROM review_plans WHERE id = ? FOR"
                                                            + " UPDATE",
                                                    lowPlan);
                                            held.countDown();
                                            await(release);
                                        }));
        await(held);
        // low는 맞히고(완료 후보) high는 틀린다(오답 경로)
        CompletableFuture<QuizAttemptResponse> submit =
                CompletableFuture.supplyAsync(
                        () ->
                                quizService.submit(
                                        u,
                                        quiz,
                                        new QuizAttemptRequest(
                                                List.of(
                                                        new QuizAnswerRequest(q.get(0), 0, null),
                                                        new QuizAnswerRequest(q.get(1), 1, null)),
                                                null)));
        try {
            awaitLockWait();
            Boolean highFree =
                    tx.execute(
                            s ->
                                    !jdbc.queryForList(
                                                    "SELECT id FROM review_plans WHERE id = ? FOR"
                                                            + " UPDATE NOWAIT",
                                                    highPlan)
                                            .isEmpty());
            assertThat(highFree).isTrue();
        } finally {
            release.countDown();
        }

        holder.get(30, TimeUnit.SECONDS);
        QuizAttemptResponse r = submit.get(30, TimeUnit.SECONDS);
        assertThat(r.results().get(0).review().action()).isEqualTo(ReviewAction.COMPLETED);
        assertThat(r.results().get(1).review().action()).isEqualTo(ReviewAction.ALREADY_PLANNED);
    }

    /**
     * L-1c AC8 (PR #275 Codex 재리뷰 2회): 정답 제출이 TODO를 퀴즈로 완료하고 커밋하기 전에 같은 계획을 체크하면, 체크는 그 행 잠금을 기다린 뒤
     * 이미 완료된 계획을 보고 바꾸지 않는다. 퀴즈 완료(QUIZ)를 체크(CHECK)로 덮어쓰지 않는다.
     */
    @Test
    void AC8_정답_제출이_TODO를_완료하는_동안_체크해도_QUIZ를_덮어쓰지_않는다() throws Exception {
        long u = createUser("l1cqsk");
        long c = insertConcept("f14-test-l1c-qsk", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, c);
        insertAttempt(quiz, u, LocalDateTime.of(2026, 11, 18, 9, 0), q, 1);
        long plan = todo(u, c);
        TransactionTemplate tx = new TransactionTemplate(txManager);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        CountDownLatch submitted = new CountDownLatch(1);
        CountDownLatch checkStarted = new CountDownLatch(1);

        CompletableFuture<QuizAttemptResponse> t1 =
                CompletableFuture.supplyAsync(
                        () ->
                                tx.execute(
                                        s -> {
                                            QuizAttemptResponse r =
                                                    quizService.submit(u, quiz, correct(q));
                                            submitted.countDown();
                                            await(checkStarted);
                                            awaitLockWait();
                                            return r;
                                        }));
        CompletableFuture<Void> t2 =
                CompletableFuture.runAsync(
                        () -> {
                            await(submitted);
                            checkStarted.countDown();
                            reviewPlanService.changeStatus(u, plan, ReviewPlanStatus.DONE);
                        });

        assertThat(t1.get(30, TimeUnit.SECONDS).results().get(0).review().action())
                .isEqualTo(ReviewAction.COMPLETED);
        t2.get(30, TimeUnit.SECONDS);
        Map<String, Object> row =
                jdbc.queryForMap(
                        "SELECT status, done_via, done_at FROM review_plans WHERE id = ?", plan);
        assertThat(row)
                .containsEntry("status", "DONE")
                .containsEntry("done_via", "QUIZ")
                .containsEntry("done_at", FIXED_NOW);
    }

    private long todo(long userId, long conceptId) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, '2026-11-25', 'TODO', 'MANUAL')",
                userId,
                conceptId);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /**
     * 다른 트랜잭션이 행 잠금을 기다리기 시작할 때까지 기다린다 (최대 10초). 앱 계정은 performance_schema를 읽을 수 없어 테스트 컨테이너의 root로
     * 본다 ({@code ReviewPlanConcurrencyTest}와 같다).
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
