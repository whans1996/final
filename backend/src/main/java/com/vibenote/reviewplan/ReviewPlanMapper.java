package com.vibenote.reviewplan;

import com.vibenote.reviewplan.domain.DueCount;
import com.vibenote.reviewplan.domain.NcsCandidate;
import com.vibenote.reviewplan.domain.ReviewPlan;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * SQL: resources/mapper/reviewplan/ReviewPlanMapper.xml. review_plans (F-14, F-15). 카드 공개 여부는 이
 * Mapper가 보지 않는다 (호출자가 ConceptQueryService로 거른다).
 */
@Mapper
public interface ReviewPlanMapper {

    /** 그 회원에게 그 개념의 TODO 계획이 날짜와 상관없이 있는지. */
    boolean existsTodo(@Param("userId") long userId, @Param("conceptId") long conceptId);

    /** 그 회원에게 {@code planId}가 아닌 그 개념의 TODO 계획이 있는지 (F-15 AC6 DONE→TODO). */
    boolean existsOtherTodo(
            @Param("userId") long userId,
            @Param("conceptId") long conceptId,
            @Param("planId") long planId);

    /** TODO 계획을 넣는다. 같은 (회원, 개념, 날짜) 행이 이미 있으면 넣지 않는다. @return 넣었으면 1, 아니면 0 */
    int insertIgnoringDuplicate(
            @Param("userId") long userId,
            @Param("conceptId") long conceptId,
            @Param("planDate") LocalDate planDate,
            @Param("reason") String reason,
            @Param("createdAt") LocalDateTime createdAt);

    /** {@code from ≤ plan_date ≤ to}인 내 계획 (TODO·DONE), plan_date·id 오름차순 (F-15 AC1). */
    List<ReviewPlan> findInRange(
            @Param("userId") long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** {@code plan_date < today}인 내 TODO 계획, plan_date·id 오름차순 (F-15 AC2). */
    List<ReviewPlan> findOverdue(@Param("userId") long userId, @Param("today") LocalDate today);

    /**
     * 내 계획 하나를 {@code FOR UPDATE}로 잠가 최신 커밋을 읽는다 (완료·되돌림·삭제 전, PR #275 Codex 리뷰). 다른 회원의 계획이면 비어
     * 있다.
     */
    Optional<ReviewPlan> findOwned(@Param("userId") long userId, @Param("planId") long planId);

    /** 내 계획 하나를 잠그지 않고 읽는다 (WP-7 평가 미리보기). */
    Optional<ReviewPlan> findOwnedNoLock(
            @Param("userId") long userId, @Param("planId") long planId);

    /** (회원, 개념, 날짜)로 계획 하나 (UNIQUE V2). 방금 넣은 행을 다시 읽을 때 쓴다. */
    Optional<ReviewPlan> findByDate(
            @Param("userId") long userId,
            @Param("conceptId") long conceptId,
            @Param("planDate") LocalDate planDate);

    /**
     * @return 바꿨으면 1 (내 계획이 아니면 0)
     */
    int updateStatus(
            @Param("userId") long userId,
            @Param("planId") long planId,
            @Param("status") ReviewPlanStatus status,
            @Param("doneAt") LocalDateTime doneAt,
            @Param("doneVia") ReviewPlanDoneVia doneVia);

    /** 그 회원의 그 개념 TODO 계획 (하나만 둔다). */
    Optional<ReviewPlan> findTodo(@Param("userId") long userId, @Param("conceptId") long conceptId);

    /**
     * 퀴즈 제출이 쓸 계획(TODO, 체크 완료)을 개념 id 순서로 {@code FOR UPDATE} 잠그고 그 개념 id들을 돌려준다 (중복될 수 있다). 같은 개념을
     * 다루는 제출·체크를 직렬화한다 (PR #275 Codex 리뷰).
     */
    List<Long> lockQuizCompletable(
            @Param("userId") long userId, @Param("conceptIds") Collection<Long> conceptIds);

    /** 그 개념의 체크 완료(DONE, doneVia CHECK) 계획들의 완료 날짜 (중복 없음). */
    List<LocalDate> findCheckedDoneDates(
            @Param("userId") long userId, @Param("conceptId") long conceptId);

    /**
     * 그 개념의 체크 완료 계획을 모두 퀴즈 완료(doneVia QUIZ)로 바꾼다. 완료 시각은 그대로다.
     *
     * @return 바꾼 행 수
     */
    int markCheckedAsQuiz(@Param("userId") long userId, @Param("conceptId") long conceptId);

    /**
     * {@link #findTodo}와 같지만 잠금 읽기(FOR SHARE)라 트랜잭션 격리 수준과 상관없이 다른 트랜잭션이 막 커밋한 TODO도 본다. 오답 계획을 넣다가
     * 중복으로 무시됐을 때 동시에 들어온 TODO를 확인하는 데만 쓴다 (L-1c PR 리뷰).
     */
    Optional<ReviewPlan> findTodoLocking(
            @Param("userId") long userId, @Param("conceptId") long conceptId);

    /**
     * @return 지웠으면 1
     */
    int deleteOwned(@Param("userId") long userId, @Param("planId") long planId);

    /**
     * 능력단위 {@code code}에 연결된 공개 카드를 내 수준 난이도 먼저, 그 안은 인기순(K-2a LEVEL_FIRST와 같음)으로 준다 (K-2b AC5).
     * {@code level}이 null이면 인기순이다.
     */
    List<NcsCandidate> findNcsCandidates(
            @Param("userId") long userId,
            @Param("code") String code,
            @Param("level") String level,
            @Param("planDate") LocalDate planDate);

    // ── WP-7 간격 복습 ──

    /** 평가로 생긴 다음 회차 TODO를 넣는다. 같은 (회원, 개념, 날짜) 행이 있으면 넣지 않는다. @return 넣었으면 1 */
    int insertNext(
            @Param("userId") long userId,
            @Param("conceptId") long conceptId,
            @Param("planDate") LocalDate planDate,
            @Param("reason") String reason,
            @Param("step") int step,
            @Param("sourcePlanId") long sourcePlanId,
            @Param("createdAt") LocalDateTime createdAt);

    /**
     * TODO 계획을 평가로 완료한다. {@code reviewCounted}는 하루 복습 수에 셌는지 (#464 AC2, V64: 퀴즈 제출로 끝내면 false).
     *
     * @return 바꿨으면 1 (이미 DONE이면 0)
     */
    int markGraded(
            @Param("userId") long userId,
            @Param("planId") long planId,
            @Param("grade") ReviewGrade grade,
            @Param("doneAt") LocalDateTime doneAt,
            @Param("doneVia") ReviewPlanDoneVia doneVia,
            @Param("reviewCounted") boolean reviewCounted);

    /** 평가를 되돌려 TODO로 (AC4). */
    int revertGrade(@Param("userId") long userId, @Param("planId") long planId);

    /** 그 계획의 평가로 생긴 다음 회차 (AC4). 잠금 읽기. */
    Optional<ReviewPlan> findNextOf(@Param("userId") long userId, @Param("planId") long planId);

    /** 오늘 이전·오늘의 TODO, 날짜·id 오름차순 (AC9). */
    List<ReviewPlan> findDue(@Param("userId") long userId, @Param("today") LocalDate today);

    /** 공개 카드의 밀린·오늘 TODO 수 (WP-7 AC27, 오늘 복습 목록과 같은 범위). */
    int countDue(@Param("userId") long userId, @Param("today") LocalDate today);

    /** 활성 회원별 {@link #countDue}가 0보다 큰 것만, 회원 id 순 (NT-2 AC5 복습 알림). */
    List<DueCount> findDueCounts(@Param("today") LocalDate today);

    /** 공개 카드의 TODO 중 {@code before} 전날까지의 수 (WP-7 AC25 "그날까지 복습 n개"). */
    int countTodoBefore(@Param("userId") long userId, @Param("before") LocalDate before);

    /** 오늘 다음으로 잡힌 공개 카드 복습 날짜와 그날 수 (UX-7 AC19·AC20). 없으면 null. */
    com.vibenote.reviewplan.domain.NextReview findNextReview(
            @Param("userId") long userId, @Param("today") LocalDate today);

    /** 확신하고 틀린 개념의 TODO를 단계 0·그 날짜로 당긴다 (AC5). 호출자가 그 날짜에 행이 없는지 먼저 본다. */
    int resetTodo(
            @Param("userId") long userId,
            @Param("planId") long planId,
            @Param("planDate") LocalDate planDate);

    /**
     * TODO 계획의 날짜만 바꾼다 (WP-7 AC7). 같은 카드·같은 날 행이 있으면 {@code uk_review_plans_user_concept_date} 위반.
     */
    int updatePlanDate(
            @Param("userId") long userId,
            @Param("planId") long planId,
            @Param("planDate") LocalDate planDate);
}
