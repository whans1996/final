package com.vibenote.learning;

import com.vibenote.learning.domain.WeeklySummaryRow;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.function.IntSupplier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 하루 학습 기록 (WP-7 AC22, G8). 퀴즈는 제출한 답 수, 복습은 평가 수(AC1·AC5, 되돌리면 뺌), 읽기는 로그인한 회원이 공개 카드 상세를 연 수(같은 날
 * 같은 카드는 1번)다. 날짜는 Clock의 KST다. 호출자의 트랜잭션에 참여한다.
 */
@Service
public class LearningDayService {

    private final LearningDayMapper mapper;
    private final Clock clock;

    public LearningDayService(LearningDayMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    /** 활성 회원별 {@code from}~{@code to} 학습 요약 (세 값이 모두 0인 회원 제외, NT-2 AC9 주간 요약 작업). */
    @Transactional(readOnly = true)
    public List<WeeklySummaryRow> findWeeklySummaries(LocalDate from, LocalDate to) {
        return mapper.findWeeklySummaries(from, to);
    }

    @Transactional
    public void recordQuizAnswers(long userId, LocalDate day, int count) {
        if (count > 0) {
            mapper.addQuiz(userId, day, count);
        }
    }

    /**
     * 그날 행을 먼저 잠그고 {@code count}로 센 수를 더한다 (#464 AC1 Codex). 같은 문항을 동시에 제출한 두 요청이 서로의 미커밋 답을 못 보고 둘
     * 다 "그날 처음 답함"으로 세지 않게, 세기를 행 잠금 뒤로 미룬다. 호출자는 READ COMMITTED여야 잠금을 기다린 사이 커밋된 답을 본다.
     */
    @Transactional
    public void recordFirstQuizAnswers(long userId, LocalDate day, IntSupplier count) {
        mapper.lockDay(userId, day);
        recordQuizAnswers(userId, day, count.getAsInt());
    }

    @Transactional
    public void recordReviews(long userId, LocalDate day, int count) {
        if (count > 0) {
            mapper.addReview(userId, day, count);
        }
    }

    /** 평가를 되돌린다. {@code day}는 그 평가의 완료 날짜다. */
    @Transactional
    public void undoReview(long userId, LocalDate day) {
        mapper.subtractReview(userId, day, 1);
    }

    /** 카드 상세 읽기. 호출자는 활성 회원인지 확인하고 쓰기 트랜잭션(readOnly 아님)에서 부른다. */
    @Transactional
    public void recordRead(long userId, long conceptId) {
        LocalDate today = LocalDate.now(clock);
        if (mapper.insertRead(userId, conceptId, today) == 1) {
            mapper.addRead(userId, today);
        }
    }
}
