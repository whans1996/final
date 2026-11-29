package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.quiz.dto.QuizAnswerRequest;
import com.vibenote.quiz.dto.QuizAttemptRequest;
import com.vibenote.quiz.dto.QuizAttemptResponse;
import com.vibenote.quiz.dto.ReviewAction;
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

    /** 모든 문항에 {@code selected}로 답한다 (insertQuestions의 정답은 0). */
    private QuizAttemptRequest answer(List<Long> questionIds, int selected) {
        return new QuizAttemptRequest(
                questionIds.stream().map(id -> new QuizAnswerRequest(id, selected)).toList());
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
        Map<String, Object> row =
                jdbc.queryForMap("SELECT status, done_via FROM review_plans WHERE user_id = ?", u);
        assertThat(row).containsEntry("status", "DONE").containsEntry("done_via", "QUIZ");
    }

    /**
     * L-1c AC4·AC5 (PR #275 Codex 재리뷰): 정답 제출이 TODO를 완료하고 커밋하기 전에 같은 개념을 틀린 제출이 오면, 틀린 쪽은 바뀌기 전
     * TODO를 "이미 있음"으로 읽지 않고 그 행 잠금을 기다린다. 완료가 커밋된 뒤에는 TODO가 없으므로 내일 새 TODO를 넣는다.
     */
    @Test
    void AC4_정답_제출이_TODO를_완료하는_동안_같은_개념을_틀리면_새_TODO를_넣는다() throws Exception {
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
        assertThat(r.get(1).results().get(0).review().action()).isEqualTo(ReviewAction.ADDED);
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
