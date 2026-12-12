package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** WP-7 AC19: 보이는 문항이 2개일 때 두 숨김 요청이 동시에 와도 하나만 성공한다 (reviewer 반드시 2). */
class QuizQuestionHideConcurrencyTest extends QuizTestSupport {

    @Autowired QuizService quizService;

    @Test
    void WP7_AC19_동시에_두_문항을_숨기면_하나는_409이고_보이는_문항이_남는다() throws Exception {
        long owner = createUser("hiderace");
        long analysis = insertAnalysis(owner, false);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0});

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<ErrorCode>> results = new ArrayList<>();
            for (long qid : q) {
                results.add(
                        pool.submit(
                                () -> {
                                    start.await();
                                    try {
                                        quizService.setQuestionHidden(owner, analysis, qid, true);
                                        return null;
                                    } catch (BusinessException e) {
                                        return e.getErrorCode();
                                    }
                                }));
            }
            start.countDown();
            List<ErrorCode> codes = new ArrayList<>();
            for (Future<ErrorCode> f : results) {
                codes.add(f.get(10, TimeUnit.SECONDS));
            }
            assertThat(codes).containsExactlyInAnyOrder(null, ErrorCode.QUIZ_409);
        } finally {
            pool.shutdownNow();
        }
        assertThat(count("quiz_questions", "quiz_id = ? AND hidden_at IS NULL", quiz)).isEqualTo(1);
    }
}
