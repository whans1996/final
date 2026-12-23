package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.reviewplan.ReviewAction;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.task.TaskRejectedException;

/** I-1b AC5 — 피드백 저장과 자동 복습 추가 (L-1c 오답 규칙, 사유 INTERVIEW). */
class InterviewFeedbackSaveServiceTest extends InterviewAnswerTestSupport {

    @Autowired InterviewFeedbackSaveService saveService;
    @Autowired InterviewAnswerService answerService;
    @Autowired Clock clock;
    @Autowired InterviewFeedbackGenerator generator;

    private static InterviewFeedbackParser.Parsed parsed(List<Long> missed, Long errorConcept) {
        return new InterviewFeedbackParser.Parsed(
                List.of(1),
                List.of(),
                errorConcept == null
                        ? List.of()
                        : List.of(new StoredFeedback.ConceptError("내 답", "바로잡기", errorConcept)),
                missed,
                "보완하세요",
                FeedbackGrade.PARTIAL,
                null,
                null);
    }

    private void todo(long userId, long conceptId, LocalDate date) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason,"
                        + " created_at) VALUES (?, ?, ?, 'TODO', 'WISH', ?)",
                userId,
                conceptId,
                date,
                LocalDateTime.now(KST).withNano(0));
    }

    private List<Map<String, Object>> plans(long userId) {
        return jdbc.queryForList(
                "SELECT concept_id, plan_date, reason FROM review_plans WHERE user_id = ? ORDER BY"
                        + " concept_id, plan_date",
                userId);
    }

    @Test
    void AC5_공개_카드는_내일_넣고_TODO가_있으면_그대로_검수_중은_넣고_숨김은_넣지_않는다() {
        long a = concept("공개A", "PUBLISHED");
        long b = concept("공개B", "PUBLISHED");
        long c = concept("검수C", "DRAFT");
        long d = concept("숨김D", "HIDDEN");
        Fixture f = done("sv1", a, b, c, d);
        LocalDate tomorrow = LocalDate.now(clock).plusDays(1);
        LocalDate later = tomorrow.plusDays(3);
        todo(f.userId(), b, later);
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);

        // b는 개념 오류 쪽에서, 나머지는 빠진 개념에서 온다
        boolean saved = saveService.complete(answerId, f.analysisId(), parsed(List.of(a, c, d), b));

        assertThat(saved).isTrue();
        InterviewAnswerResponse got = answerService.get(f.userId(), answerId);
        assertThat(got.status()).isEqualTo(InterviewAnswerStatus.DONE);
        assertThat(got.feedback().review())
                .extracting(r -> r.conceptId(), r -> r.action(), r -> r.planDate())
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(a, ReviewAction.ADDED, tomorrow),
                        org.assertj.core.groups.Tuple.tuple(b, ReviewAction.ALREADY_PLANNED, later),
                        org.assertj.core.groups.Tuple.tuple(c, ReviewAction.CARD_PENDING, tomorrow),
                        org.assertj.core.groups.Tuple.tuple(d, ReviewAction.NO_CARD, null));
        // 숨김 카드는 이름을 주지 않는다 (AC9)
        assertThat(got.feedback().review().get(3).conceptName()).isNull();
        assertThat(got.feedback().conceptErrors().get(0).concept().id()).isEqualTo(b);

        assertThat(plans(f.userId()))
                .extracting(r -> ((Number) r.get("concept_id")).longValue(), r -> r.get("reason"))
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(a, "INTERVIEW"),
                        org.assertj.core.groups.Tuple.tuple(b, "WISH"),
                        org.assertj.core.groups.Tuple.tuple(c, "INTERVIEW"));
    }

    @Test
    void AC5_답이_그새_지워졌거나_끝났으면_피드백도_복습도_저장하지_않는다() {
        long a = concept("공개E", "PUBLISHED");
        Fixture f = done("sv2", a);
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        jdbc.update("DELETE FROM interview_answers WHERE id = ?", answerId);

        assertThat(saveService.complete(answerId, f.analysisId(), parsed(List.of(a), null)))
                .isFalse();
        assertThat(plans(f.userId())).isEmpty();

        long failed = insertAnswer(f.questionId(), f.userId(), "FAILED", "LLM_503");
        assertThat(saveService.complete(failed, f.analysisId(), parsed(List.of(a), null)))
                .isFalse();
        assertThat(answerRow(failed).get("status")).isEqualTo("FAILED");
        assertThat(plans(f.userId())).isEmpty();
    }

    @Test
    void AC11_재시작하면_PENDING_답은_ANALYSIS_500_FAILED와_전용_문구다() {
        Fixture f = done("sv3");
        long pending = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        long done =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "GOOD",
                        "{\"coveredPoints\":[1],\"missedPoints\":[],\"conceptErrors\":[],"
                                + "\"advice\":\"a\",\"review\":[]}");

        assertThat(saveService.failInterrupted()).isGreaterThanOrEqualTo(1);

        assertThat(answerRow(pending).get("status")).isEqualTo("FAILED");
        assertThat(answerRow(pending).get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(answerRow(done).get("status")).isEqualTo("DONE");
        assertThat(answerService.get(f.userId(), pending).errorMessage())
                .isEqualTo("피드백 생성이 중단되었습니다. 다시 시도해 주세요.");
    }

    @Test
    void AC5_같은_회원_같은_개념의_피드백_둘을_동시에_저장해도_둘_다_DONE이고_TODO는_하나다() throws Exception {
        // 리뷰 반영: 퀴즈 제출(L-1c)처럼 READ COMMITTED + 개념 계획 행을 먼저 잠그지 않으면 REPEATABLE READ의 gap 잠금으로 교착이
        // 난다
        for (int round = 0; round < 5; round++) {
            long card = concept("동시" + round, "PUBLISHED");
            Fixture f = done("sv4r" + round, card);
            insertQuestion(f.interviewId(), 2, fileIds(f.analysisId()).get(0), "[" + card + "]");
            long second =
                    jdbc.queryForObject(
                            "SELECT id FROM interview_questions WHERE interview_id = ? AND no = 2",
                            Long.class,
                            f.interviewId());
            long a1 = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
            long a2 = insertAnswer(second, f.userId(), "PENDING", null);
            CountDownLatch start = new CountDownLatch(1);
            List<Callable<Boolean>> calls = new ArrayList<>();
            for (long answerId : List.of(a1, a2)) {
                calls.add(
                        () -> {
                            start.await();
                            return saveService.complete(
                                    answerId, f.analysisId(), parsed(List.of(card), null));
                        });
            }
            ExecutorService pool = Executors.newFixedThreadPool(2);
            try {
                List<Future<Boolean>> results = new ArrayList<>();
                for (Callable<Boolean> call : calls) {
                    results.add(pool.submit(call));
                }
                start.countDown();
                for (Future<Boolean> result : results) {
                    assertThat(result.get(10, TimeUnit.SECONDS)).isTrue();
                }
            } finally {
                pool.shutdown();
                pool.awaitTermination(5, TimeUnit.SECONDS);
            }
            assertThat(answerRow(a1).get("status")).isEqualTo("DONE");
            assertThat(answerRow(a2).get("status")).isEqualTo("DONE");
            assertThat(
                            jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND"
                                            + " concept_id = ? AND status = 'TODO'",
                                    Integer.class,
                                    f.userId(),
                                    card))
                    .isEqualTo(1);
        }
    }

    @Test
    void AC11_실행_큐가_가득_차면_그_답만_ANALYSIS_500_FAILED와_전용_문구다() {
        Fixture f = done("sv5");
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        InterviewFeedbackLauncher launcher =
                new InterviewFeedbackLauncher(
                        generator,
                        saveService,
                        task -> {
                            throw new TaskRejectedException("가득 참");
                        });

        launcher.launch(new InterviewFeedbackRequestedEvent(answerId));

        assertThat(answerRow(answerId).get("status")).isEqualTo("FAILED");
        assertThat(answerRow(answerId).get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(answerService.get(f.userId(), answerId).errorMessage())
                .isEqualTo("피드백 생성이 중단되었습니다. 다시 시도해 주세요.");
    }
}
