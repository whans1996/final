package com.vibenote.reviewplan;

import com.vibenote.challenge.ChallengeGoalType;
import com.vibenote.challenge.ChallengeProgressService;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptPrerequisiteService;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.domain.Concept;
import com.vibenote.concept.dto.ConceptAppearanceResponse;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import com.vibenote.concept.dto.MyQuestionItem;
import com.vibenote.concept.dto.PrerequisiteItem;
import com.vibenote.concept.myquestion.MyQuestionService;
import com.vibenote.concept.ncs.NcsUnitService;
import com.vibenote.learning.LearningDayService;
import com.vibenote.learning.LearningQueryService;
import com.vibenote.learning.domain.ConceptLearningState;
import com.vibenote.learning.dto.MyLearningResponse;
import com.vibenote.reviewplan.domain.DueCount;
import com.vibenote.reviewplan.domain.NcsCandidate;
import com.vibenote.reviewplan.domain.ReviewPlan;
import com.vibenote.reviewplan.dto.GradePreviewResponse;
import com.vibenote.reviewplan.dto.MyCodeResponse;
import com.vibenote.reviewplan.dto.NcsPlanAddResponse;
import com.vibenote.reviewplan.dto.ReviewCardResponse;
import com.vibenote.reviewplan.dto.ReviewGradeResponse;
import com.vibenote.reviewplan.dto.ReviewPlanBulkResponse;
import com.vibenote.reviewplan.dto.ReviewPlanItemResponse;
import com.vibenote.reviewplan.dto.ReviewPlanListResponse;
import com.vibenote.reviewplan.dto.TodayReviewItem;
import com.vibenote.reviewplan.dto.TodayReviewResponse;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 복습 계획 (F-14 오답 자동 추가, F-15 목록·직접 추가·완료·삭제, F-12 찜 자동 추가). 한 회원의 한 카드에 대한 TODO는 날짜와 상관없이 하나만 둔다.
 * 카드가 PUBLISHED인 계획만 존재하는 것으로 본다.
 *
 * <p>챌린지 집계를 부르는 완료·되돌림·삭제는 READ_COMMITTED다. 집계가 참여 행 잠금을 기다리는 동안 커밋된 같은 회원의 다른 복습도 세야 한다 (F-25,
 * #104).
 */
@Service
public class ReviewPlanService {

    /** 기본 조회 기간: 오늘 ~ 오늘+6일 (AC1). */
    static final int DEFAULT_DAYS = 7;

    /** 조회 기간 상한: {@code to - from ≤ 30일} (AC3). */
    static final int MAX_RANGE_DAYS = 30;

    /** 직접 추가할 수 있는 가장 먼 날짜: 오늘+365일 (AC5). */
    static final int MAX_PLAN_AHEAD_DAYS = 365;

    /** 능력단위로 한 번에 담는 카드 수 (K-2b AC5). */
    static final int NCS_ADD_LIMIT = 5;

    private final ReviewPlanMapper mapper;
    private final ConceptQueryService conceptQueryService;
    private final ChallengeProgressService challengeProgressService;
    private final LearningQueryService learningQueryService;
    private final NcsUnitService ncsUnitService;
    private final UserService userService;
    private final LearningDayService learningDayService;
    private final ConceptPrerequisiteService conceptPrerequisiteService;
    private final MyQuestionService myQuestionService;
    private final Clock clock;

    public ReviewPlanService(
            ReviewPlanMapper mapper,
            ConceptQueryService conceptQueryService,
            ChallengeProgressService challengeProgressService,
            LearningQueryService learningQueryService,
            NcsUnitService ncsUnitService,
            UserService userService,
            LearningDayService learningDayService,
            ConceptPrerequisiteService conceptPrerequisiteService,
            MyQuestionService myQuestionService,
            Clock clock) {
        this.ncsUnitService = ncsUnitService;
        this.userService = userService;
        this.learningDayService = learningDayService;
        this.mapper = mapper;
        this.conceptQueryService = conceptQueryService;
        this.challengeProgressService = challengeProgressService;
        this.learningQueryService = learningQueryService;
        this.conceptPrerequisiteService = conceptPrerequisiteService;
        this.myQuestionService = myQuestionService;
        this.clock = clock;
    }

    /** 새로 넣은 계획 하나. */
    public record Added(long conceptId, LocalDate planDate) {}

    // ── 목록 (AC1~AC3) ──

    /**
     * 기간 안의 내 계획과 밀린 복습. {@code from}·{@code to}는 둘 다 주거나 둘 다 생략한다 (생략하면 오늘 ~ 오늘+6일).
     *
     * @throws BusinessException COMMON_400 (details에 from·to) 형식 오류, 한쪽만 줌, from &gt; to, 31일 초과
     */
    @Transactional(readOnly = true)
    public ReviewPlanListResponse list(long userId, String fromText, String toText) {
        LocalDate today = LocalDate.now(clock);
        LocalDate from;
        LocalDate to;
        if (fromText == null && toText == null) {
            from = today;
            to = today.plusDays(DEFAULT_DAYS - 1);
        } else {
            Map<String, String> details = new LinkedHashMap<>();
            from = parseDate("from", fromText, details);
            to = parseDate("to", toText, details);
            if (details.isEmpty() && from.isAfter(to)) {
                details.put("to", "to는 from과 같거나 뒤의 날짜여야 합니다.");
            } else if (details.isEmpty() && ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
                details.put("to", "한 번에 31일까지 조회할 수 있습니다.");
            }
            if (!details.isEmpty()) {
                throw new BusinessException(ErrorCode.COMMON_400, details);
            }
        }
        List<ReviewPlan> overdue = mapper.findOverdue(userId, today);
        List<ReviewPlan> items = mapper.findInRange(userId, from, to);
        Map<Long, ConceptSummaryResponse> concepts =
                publishedSummaries(Stream.concat(overdue.stream(), items.stream()).toList());
        Set<Long> quizRequired =
                learningQueryService.quizRequired(userId, List.copyOf(concepts.keySet()));
        Map<Long, MyLearningResponse> learning =
                learningQueryService.myLearning(userId, concepts.keySet());
        return new ReviewPlanListResponse(
                today,
                from,
                to,
                toItems(overdue, concepts, quizRequired, learning),
                toItems(items, concepts, quizRequired, learning));
    }

    private static LocalDate parseDate(String field, String text, Map<String, String> details) {
        if (text == null) {
            details.put(field, "from과 to를 함께 보내 주세요.");
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            details.put(field, "날짜는 YYYY-MM-DD 형식이어야 합니다.");
            return null;
        }
    }

    private Map<Long, ConceptSummaryResponse> publishedSummaries(List<ReviewPlan> plans) {
        List<Long> ids = plans.stream().map(ReviewPlan::getConceptId).distinct().toList();
        return conceptQueryService.findPublishedSummaries(ids).stream()
                .collect(Collectors.toMap(ConceptSummaryResponse::id, Function.identity()));
    }

    /** 요약이 없는(PUBLISHED가 아닌) 카드의 계획은 뺀다. */
    private static List<ReviewPlanItemResponse> toItems(
            List<ReviewPlan> plans,
            Map<Long, ConceptSummaryResponse> concepts,
            Set<Long> quizRequired,
            Map<Long, MyLearningResponse> learning) {
        return plans.stream()
                .filter(plan -> concepts.containsKey(plan.getConceptId()))
                .map(
                        plan ->
                                ReviewPlanItemResponse.of(
                                        plan,
                                        concepts.get(plan.getConceptId()),
                                        quizRequired.contains(plan.getConceptId()),
                                        learning.get(plan.getConceptId())))
                .toList();
    }

    private ReviewPlanItemResponse item(
            long userId, ReviewPlan plan, ConceptSummaryResponse concept) {
        List<Long> ids = List.of(plan.getConceptId());
        return ReviewPlanItemResponse.of(
                plan,
                concept,
                !learningQueryService.quizRequired(userId, ids).isEmpty(),
                learningQueryService.myLearning(userId, ids).get(plan.getConceptId()));
    }

    // ── 직접 추가·완료·삭제 (AC4~AC7) ──

    /**
     * PUBLISHED 카드를 {@code planDate}(생략하면 내일)의 TODO 계획(reason MANUAL)으로 넣는다 (AC4·AC5).
     *
     * @throws BusinessException COMMON_400 planDate가 오늘 이전·오늘+365일 뒤, CONCEPT_404 없는·비공개 카드,
     *     REVIEW_PLAN_409 그 카드의 TODO가 이미 있거나 같은 날짜의 계획이 있음
     */
    @Transactional
    public ReviewPlanItemResponse addManual(long userId, long conceptId, LocalDate planDate) {
        LocalDate date = planDateOrTomorrow(planDate);
        ConceptSummaryResponse concept =
                ConceptSummaryResponse.from(conceptQueryService.getPublished(conceptId));
        if (!addIfNoTodo(userId, conceptId, date, ReviewPlanReason.MANUAL, now())) {
            throw new BusinessException(ErrorCode.REVIEW_PLAN_409);
        }
        ReviewPlan plan = mapper.findByDate(userId, conceptId, date).orElseThrow();
        return item(userId, plan, concept);
    }

    /** 직접 고른 날짜(생략하면 내일). 오늘 ~ 오늘+365일이 아니면 COMMON_400 (F-15 AC5). */
    private LocalDate planDateOrTomorrow(LocalDate planDate) {
        LocalDate today = today();
        LocalDate date = planDate == null ? today.plusDays(1) : planDate;
        if (date.isBefore(today) || date.isAfter(today.plusDays(MAX_PLAN_AHEAD_DAYS))) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("planDate", "오늘부터 1년 안의 날짜를 골라 주세요."));
        }
        return date;
    }

    // ── 여러 장 담기 (WP-7 AC29) ──

    /**
     * 고른 카드들을 내일부터 빈 날의 TODO(reason MANUAL, step 0)로 넣는다. 그 카드의 TODO가 이미 있으면 그 날짜를 알리고, 공개 카드가 아니면
     * 넣지 않는다. 넣는 규칙·잠금 순서는 퀴즈 오답 자동 추가와 같다 ({@link #addAutoPlans}, 개념 id 순).
     *
     * @param conceptIds 1~50개 (컨트롤러가 검증). 중복은 처음 것만
     * @return 요청 순서(중복 뺌)의 카드별 결과
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReviewPlanBulkResponse addBulk(long userId, List<Long> conceptIds) {
        List<Long> ids = conceptIds.stream().distinct().toList();
        Set<Long> published =
                conceptQueryService.findPublishedSummaries(ids).stream()
                        .map(ConceptSummaryResponse::id)
                        .collect(Collectors.toSet());
        Map<Long, WrongResult> added =
                addAutoPlans(
                                userId,
                                ids.stream().filter(published::contains).toList(),
                                today().plusDays(1),
                                ReviewPlanReason.MANUAL)
                        .stream()
                        .collect(Collectors.toMap(WrongResult::conceptId, Function.identity()));
        return new ReviewPlanBulkResponse(
                ids.stream()
                        .map(
                                id -> {
                                    WrongResult r = added.get(id);
                                    if (r == null) {
                                        return new ReviewPlanBulkResponse.Result(
                                                id, ReviewPlanBulkAction.NOT_PUBLISHED, null);
                                    }
                                    return new ReviewPlanBulkResponse.Result(
                                            id,
                                            r.added()
                                                    ? ReviewPlanBulkAction.ADDED
                                                    : ReviewPlanBulkAction.ALREADY_PLANNED,
                                            r.planDate());
                                })
                        .toList());
    }

    // ── 능력단위로 담기 (K-2b AC5~AC8) ──

    /**
     * 능력단위 {@code code}에 연결된 공개 카드 중 학습함이 아니고 계획(그 카드의 TODO, 그 날짜의 계획)이 없는 카드를 내 수준 난이도 먼저, 그 안은
     * 인기순으로 최대 {@link #NCS_ADD_LIMIT}장 골라 {@code planDate}(생략하면 내일)의 TODO(reason NCS)로 넣는다. 한 장씩 넣는
     * 규칙은 직접 추가와 같고(F-15 AC5), 고른 카드는 개념 id 순서로 넣어 다른 요청·퀴즈 제출과 교착하지 않는다. 동시에 같은 카드를 넣은 다른 요청이 먼저
     * 커밋하면 그 카드는 계획 있음으로 센다 (AC8).
     *
     * @throws BusinessException COMMON_400 planDate가 오늘 이전·오늘+365일 뒤, NCS_404 없는 능력단위, AUTH_401 탈퇴한
     *     회원(남은 토큰)
     */
    @Transactional
    public NcsPlanAddResponse addNcsUnit(long userId, String code, LocalDate planDate) {
        LocalDate date = planDateOrTomorrow(planDate);
        ncsUnitService.get(code);
        Level level = userService.getActiveMember(userId).getLevel();
        List<NcsCandidate> cards =
                mapper.findNcsCandidates(userId, code, level == null ? null : level.name(), date);
        Set<Long> learned =
                cards.isEmpty()
                        ? Set.of()
                        : learningQueryService
                                .states(
                                        userId,
                                        cards.stream().map(NcsCandidate::conceptId).toList())
                                .values()
                                .stream()
                                .filter(ConceptLearningState::learned)
                                .map(ConceptLearningState::conceptId)
                                .collect(Collectors.toSet());
        int skippedLearned = 0;
        int skippedPlanned = 0;
        List<Long> open = new ArrayList<>();
        for (NcsCandidate card : cards) {
            if (learned.contains(card.conceptId())) {
                skippedLearned++;
            } else if (card.planned()) {
                skippedPlanned++;
            } else {
                open.add(card.conceptId());
            }
        }
        List<Long> picked = open.subList(0, Math.min(NCS_ADD_LIMIT, open.size()));
        LocalDateTime now = now();
        Set<Long> inserted = new HashSet<>();
        for (long conceptId : new TreeSet<>(picked)) {
            if (addIfNoTodo(userId, conceptId, date, ReviewPlanReason.NCS, now)) {
                inserted.add(conceptId);
            } else {
                skippedPlanned++;
            }
        }
        List<Long> addedIds = picked.stream().filter(inserted::contains).toList();
        Map<Long, ConceptSummaryResponse> concepts =
                conceptQueryService.findPublishedSummaries(addedIds).stream()
                        .collect(Collectors.toMap(ConceptSummaryResponse::id, Function.identity()));
        Set<Long> quizRequired =
                addedIds.isEmpty() ? Set.of() : learningQueryService.quizRequired(userId, addedIds);
        Map<Long, MyLearningResponse> learning = learningQueryService.myLearning(userId, addedIds);
        List<ReviewPlanItemResponse> added =
                addedIds.stream()
                        .map(
                                id ->
                                        ReviewPlanItemResponse.of(
                                                mapper.findByDate(userId, id, date).orElseThrow(),
                                                concepts.get(id),
                                                quizRequired.contains(id),
                                                learning.get(id)))
                        .toList();
        return new NcsPlanAddResponse(
                added, skippedLearned, skippedPlanned, open.size() - picked.size());
    }

    /**
     * TODO 계획의 날짜만 바꾼다 (WP-7 AC7). 단계·사유·다음 회차 연결은 그대로다. 같은 날짜면 바꾸지 않는다.
     *
     * @throws BusinessException COMMON_400 오늘 이전·오늘+365일 뒤, REVIEW_PLAN_404 없는·남의·비공개 카드의 계획,
     *     REVIEW_PLAN_002 완료한 계획, REVIEW_PLAN_409 그 카드의 그날 계획(DONE 포함)이 이미 있음
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReviewPlanItemResponse changeDate(long userId, long planId, LocalDate planDate) {
        LocalDate date = planDateOrTomorrow(planDate);
        Visible visible = findVisible(userId, planId);
        ReviewPlan plan = visible.plan();
        if (plan.getStatus() != ReviewPlanStatus.TODO) {
            throw new BusinessException(ErrorCode.REVIEW_PLAN_002);
        }
        if (!date.equals(plan.getPlanDate())) {
            try {
                mapper.updatePlanDate(userId, planId, date);
            } catch (DuplicateKeyException e) {
                throw new BusinessException(ErrorCode.REVIEW_PLAN_409);
            }
            plan.setPlanDate(date);
        }
        return item(userId, plan, visible.concept());
    }

    /**
     * 완료(DONE, doneAt = 지금)·되돌림(TODO, doneAt = null). 이미 그 상태면 바꾸지 않는다 (AC6). 바꾸면 그 완료 날짜의 복습 챌린지
     * 달성도를 다시 센다 (F-25 AC5). 계획 행을 먼저 잠그므로, 퀴즈 제출이 같은 계획을 완료하는 중이면 기다렸다가 완료된 상태를 보고 바꾸지 않는다 (QUIZ를
     * CHECK로 덮어쓰지 않음, PR #275 Codex 재리뷰). 완료 방식도 잠근 뒤에 판정한다.
     *
     * @throws BusinessException REVIEW_PLAN_404 없는·남의·비공개 카드의 계획, REVIEW_PLAN_409 되돌릴 때 그 카드의 다른
     *     TODO가 있음
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReviewPlanItemResponse changeStatus(long userId, long planId, ReviewPlanStatus status) {
        Visible visible = findVisible(userId, planId);
        ReviewPlan plan = visible.plan();
        ConceptSummaryResponse concept = visible.concept();
        if (plan.getStatus() == status) {
            return item(userId, plan, concept);
        }
        if (status == ReviewPlanStatus.TODO
                && mapper.existsOtherTodo(userId, plan.getConceptId(), planId)) {
            throw new BusinessException(ErrorCode.REVIEW_PLAN_409);
        }
        LocalDateTime doneAt = status == ReviewPlanStatus.DONE ? now() : null;
        ReviewPlanDoneVia doneVia = doneAt != null ? doneVia(userId, plan.getConceptId()) : null;
        try {
            mapper.updateStatus(userId, planId, status, doneAt, doneVia);
        } catch (DuplicateKeyException e) {
            // 위 확인 뒤 다른 요청이 그 카드의 TODO를 넣었다 (uk_review_plans_one_todo, #329)
            throw new BusinessException(ErrorCode.REVIEW_PLAN_409);
        }
        refreshChallenges(userId, doneAt != null ? doneAt : plan.getDoneAt());
        plan.setStatus(status);
        plan.setDoneAt(doneAt);
        plan.setDoneVia(doneVia);
        return item(userId, plan, concept);
    }

    /**
     * 내 계획을 지운다 (AC7). DONE 계획이면 그 완료 날짜의 복습 챌린지 달성도를 다시 센다 (F-25 AC5).
     *
     * @throws BusinessException REVIEW_PLAN_404 없는·남의·비공개 카드의 계획
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(long userId, long planId) {
        ReviewPlan plan = findVisible(userId, planId).plan();
        mapper.deleteOwned(userId, planId);
        if (plan.getStatus() == ReviewPlanStatus.DONE) {
            refreshChallenges(userId, plan.getDoneAt());
        }
    }

    /** 체크 완료의 방식. 퀴즈 필요 카드를 이미 퀴즈로 학습했으면 QUIZ, 아니면 CHECK (L-1c AC8, PR 리뷰). */
    private ReviewPlanDoneVia doneVia(long userId, long conceptId) {
        ConceptLearningState state =
                learningQueryService.states(userId, List.of(conceptId)).get(conceptId);
        return state.quizRequired() && state.learned()
                ? ReviewPlanDoneVia.QUIZ
                : ReviewPlanDoneVia.CHECK;
    }

    /** 완료 시각이 생기거나 사라진 날짜의 복습 챌린지를 다시 센다. */
    private void refreshChallenges(long userId, LocalDateTime doneAt) {
        if (doneAt != null) {
            challengeProgressService.refresh(
                    userId, ChallengeGoalType.REVIEW_COUNT, doneAt.toLocalDate());
        }
    }

    private record Visible(ReviewPlan plan, ConceptSummaryResponse concept) {}

    /** 내 계획이고 카드가 PUBLISHED일 때만. 아니면 존재 여부를 드러내지 않고 REVIEW_PLAN_404. */
    private Visible findVisible(long userId, long planId) {
        return findVisible(userId, planId, true);
    }

    private Visible findVisible(long userId, long planId, boolean lock) {
        ReviewPlan plan =
                (lock ? mapper.findOwned(userId, planId) : mapper.findOwnedNoLock(userId, planId))
                        .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_PLAN_404));
        ConceptSummaryResponse concept = publishedSummaries(List.of(plan)).get(plan.getConceptId());
        if (concept == null) {
            throw new BusinessException(ErrorCode.REVIEW_PLAN_404);
        }
        return new Visible(plan, concept);
    }

    // ── 자동 추가 (F-14 WRONG, F-12 WISH)·퀴즈로 완료 (L-1c) ──

    /**
     * 퀴즈 제출이 다룰 개념들(정답·오답 모두)의 TODO·체크 완료 계획을 개념 id 순서로 먼저 잠근다. {@link #addWrongAnswers}와 {@link
     * #completeByQuiz}보다 먼저 부르면, 두 탭에서 A를 틀리고 B를 맞힌 제출과 B를 틀리고 A를 맞힌 제출이 서로 상대가 잠근 행을 기다리는 교착이 없다
     * (PR #275 Codex 재리뷰). 호출자의 트랜잭션에 참여한다. 면접 피드백의 자동 복습(I-1b)도 {@link #addAutoPlans} 전에 같은 순서로
     * 부른다.
     */
    @Transactional
    public void lockForQuiz(long userId, Collection<Long> conceptIds) {
        if (!conceptIds.isEmpty()) {
            mapper.lockQuizCompletable(userId, conceptIds);
        }
    }

    /** 오답 하나를 복습에 넣은 결과. {@code added}가 false면 이미 있던 TODO의 날짜다. */
    public record WrongResult(long conceptId, boolean added, LocalDate planDate) {}

    /**
     * 퀴즈에서 틀린 개념마다 TODO 계획(reason WRONG)을 넣는다 (F-14 AC7, L-1c AC4·AC5). 그 개념의 TODO가 날짜와 상관없이 이미 있으면
     * 넣지 않고 그 날짜를 돌려준다. 없으면 {@code firstDate}부터 그 개념의 계획(DONE 포함)이 없는 가장 이른 날짜에 넣는다. 호출자의 트랜잭션에
     * 참여한다. 카드 공개 여부는 보지 않는다 (DRAFT 카드도 넣고 목록은 PUBLISHED만 보인다, L-1c AC6).
     *
     * <p>기존 TODO는 잠금 읽기로 본다. 다른 제출이 그 TODO를 퀴즈로 완료하고 아직 커밋하지 않았으면 기다렸다가 최신 상태를 보므로, 곧 사라질 TODO를 "이미
     * 있음"으로 알리고 오답 복습을 빠뜨리지 않는다 (PR #275 Codex 재리뷰).
     *
     * @param conceptIds 개념 id (중복은 한 번만 본다)
     * @return 개념마다 결과 ({@code conceptId} 오름차순)
     */
    @Transactional
    public List<WrongResult> addWrongAnswers(
            long userId, Collection<Long> conceptIds, LocalDate firstDate) {
        return addAutoPlans(userId, conceptIds, firstDate, ReviewPlanReason.WRONG);
    }

    /**
     * {@link #addWrongAnswers}와 같은 규칙으로 사유만 바꿔 넣는다 (퀴즈 오답 WRONG, 면접 피드백 INTERVIEW I-1b AC5). 호출자의
     * 트랜잭션에 참여한다.
     */
    @Transactional
    public List<WrongResult> addAutoPlans(
            long userId,
            Collection<Long> conceptIds,
            LocalDate firstDate,
            ReviewPlanReason reason) {
        LocalDateTime now = now();
        List<WrongResult> results = new ArrayList<>();
        for (long conceptId : new TreeSet<>(conceptIds)) {
            Optional<ReviewPlan> todo = mapper.findTodoLocking(userId, conceptId);
            if (todo.isPresent()) {
                results.add(new WrongResult(conceptId, false, todo.get().getPlanDate()));
                continue;
            }
            results.add(insertAtFreeDate(userId, conceptId, firstDate, reason, now));
        }
        return results;
    }

    /**
     * {@code firstDate}부터 그 개념의 계획이 없는 가장 이른 날짜에 사유 {@code reason}의 TODO를 넣는다. 넣지 못한 날짜에 다른 트랜잭션(다른
     * 탭의 제출·찜)이 동시에 넣은 TODO가 있으면 다음 날짜로 가지 않고 그 TODO를 이미 있음으로 돌려준다 (한 회원·카드의 TODO는 하나, L-1c PR 리뷰).
     */
    private WrongResult insertAtFreeDate(
            long userId,
            long conceptId,
            LocalDate firstDate,
            ReviewPlanReason reason,
            LocalDateTime now) {
        for (int i = 0; i <= MAX_PLAN_AHEAD_DAYS; i++) {
            LocalDate date = firstDate.plusDays(i);
            if (mapper.insertIgnoringDuplicate(userId, conceptId, date, reason.name(), now) == 1) {
                return new WrongResult(conceptId, true, date);
            }
            Optional<ReviewPlan> todo = mapper.findTodoLocking(userId, conceptId);
            if (todo.isPresent()) {
                return new WrongResult(conceptId, false, todo.get().getPlanDate());
            }
            // INSERT IGNORE는 FK 오류(개념이 막 지워짐)도 0으로 바꾼다. 그 날짜에 계획이 없으면 다음 날짜도 같으므로 멈춘다
            if (mapper.findByDate(userId, conceptId, date).isEmpty()) {
                throw new IllegalStateException("복습 계획을 넣지 못했습니다: concept " + conceptId);
            }
        }
        // 한 개념의 DONE 계획이 1년 치 날짜를 모두 채운 경우만 온다 (TODO는 하나만 두므로 사실상 없다)
        throw new IllegalStateException("빈 복습 날짜가 없습니다: concept " + conceptId);
    }

    /**
     * 퀴즈로 처리한 TODO 하나. 완료(WP-7 AC5)면 완료한 계획 날짜, 평가, 평가로 생긴 다음 회차 날짜. {@code recheck}(#464 AC7)면
     * 완료하지 않고 옮긴 계획 날짜만 있다.
     */
    public record QuizCompletion(
            LocalDate planDate, ReviewGrade grade, LocalDate nextPlanDate, boolean recheck) {

        static QuizCompletion done(LocalDate planDate, ReviewGrade grade, LocalDate next) {
            return new QuizCompletion(planDate, grade, next, false);
        }

        static QuizCompletion recheck(LocalDate planDate) {
            return new QuizCompletion(planDate, null, null, true);
        }
    }

    /**
     * 이번 풀이에서 맞힌 개념 중 학습함이 된 개념마다 TODO를 완료(doneVia QUIZ, doneAt = 제출 시각)하고 (L-1c AC3), 체크로 "읽음"이던
     * 완료 계획을 퀴즈 완료로 바꾼다 (완료 시각은 그대로, PR 리뷰). 바뀐 완료 날짜마다 복습 챌린지를 한 번씩 다시 센다. 호출자의 트랜잭션(READ
     * COMMITTED)에 참여한다.
     *
     * <p>학습함 판정 전에 그 개념들의 계획 행을 잠근다. 같은 개념의 다른 퀴즈를 동시에 맞힌 제출은 앞선 제출이 커밋될 때까지 기다린 뒤 그 정답까지 보고 판정하므로,
     * 서로의 미커밋 정답을 못 봐 둘 다 TODO를 남기는 일이 없다 (PR #275 Codex 리뷰). 잠글 계획이 없으면 완료할 것도 없다.
     *
     * @param conceptIds 이번 풀이에서 맞히고 틀린 문항은 없는 개념 id (틀린 문항이 있으면 학습함이 될 수 없다). 제출은 {@link
     *     #lockForQuiz}로 먼저 잠근다
     * @param doneAt 제출 시각
     *     <p>WP-7: 완료한 TODO는 확신 여부로 평가하고 다음 회차를 만든다. 단 평가로 생긴 다음 회차({@code source_plan_id} 있음)는 그
     *     날짜가 되기 전에는 퀴즈로 끝내지 않는다. 그러지 않으면 "다시 풀기"로 같은 퀴즈를 연달아 맞힐 때마다 회차가 하나씩 끝나 간격이 1분 만에 30일까지 오르고
     *     복습 챌린지도 그만큼 오른다 (PR 리뷰). 원래 계획(오답·찜·직접 추가)은 L-1c처럼 날짜와 상관없이 끝낸다.
     * @return TODO를 완료한 개념 id → 완료 내용
     */
    @Transactional
    public Map<Long, QuizCompletion> completeByQuiz(
            long userId,
            Collection<Long> conceptIds,
            LocalDateTime doneAt,
            Map<Long, ReviewGrade> grades,
            Set<Long> recheck) {
        if (conceptIds.isEmpty()) {
            return Map.of();
        }
        Set<Long> locked = new TreeSet<>(mapper.lockQuizCompletable(userId, conceptIds));
        if (locked.isEmpty()) {
            return Map.of();
        }
        Set<Long> learned =
                learningQueryService.states(userId, locked).values().stream()
                        .filter(ConceptLearningState::learned)
                        .map(ConceptLearningState::conceptId)
                        .collect(Collectors.toCollection(TreeSet::new));
        Map<Long, QuizCompletion> completed = new HashMap<>();
        Set<LocalDate> doneDates = new TreeSet<>();
        for (long conceptId : learned) {
            Optional<ReviewPlan> todo =
                    mapper.findTodo(userId, conceptId)
                            .filter(plan -> quizMayComplete(plan, doneAt.toLocalDate()));
            if (todo.isPresent() && recheck.contains(conceptId)) {
                // #464 AC7: 같은 날 틀린 뒤 맞혔다. 끝내지 않고 내일(빈 날)로 옮긴다. 체크 완료도 퀴즈 완료로 바꾸지 않는다
                completed.put(
                        conceptId,
                        QuizCompletion.recheck(
                                moveTodoFrom(
                                        userId, todo.get(), doneAt.toLocalDate().plusDays(1))));
                continue;
            }
            if (todo.isPresent()) {
                // WP-7 AC5: 확신하고 맞히면 알았음, 아니면 어려움으로 평가하고 다음 회차를 만든다
                ReviewGrade grade = grades.getOrDefault(conceptId, ReviewGrade.HARD);
                ReviewPlan plan = todo.get();
                mapper.markGraded(
                        userId, plan.getId(), grade, doneAt, ReviewPlanDoneVia.QUIZ, false);
                plan.setStatus(ReviewPlanStatus.DONE);
                ReviewPlan next = scheduleNext(userId, plan, grade, doneAt);
                completed.put(
                        conceptId,
                        QuizCompletion.done(plan.getPlanDate(), grade, next.getPlanDate()));
                doneDates.add(doneAt.toLocalDate());
            }
            List<LocalDate> checked = mapper.findCheckedDoneDates(userId, conceptId);
            if (!checked.isEmpty()) {
                mapper.markCheckedAsQuiz(userId, conceptId);
                doneDates.addAll(checked);
            }
        }
        doneDates.forEach(
                date ->
                        challengeProgressService.refresh(
                                userId, ChallengeGoalType.REVIEW_COUNT, date));
        // #464 AC2: 퀴즈로 끝낸 복습은 그 답이 이미 퀴즈 수에 들어가므로 복습 수에 다시 더하지 않는다 (하루 목표 이중 집계)
        return completed;
    }

    /**
     * TODO가 {@code firstDate}보다 이르면 {@code firstDate}부터 그 카드의 빈 날로 옮기고(단계는 그대로), 아니면 그대로 둔다 (#464
     * AC7).
     *
     * @return 옮긴 뒤 계획 날짜
     */
    private LocalDate moveTodoFrom(long userId, ReviewPlan plan, LocalDate firstDate) {
        if (!plan.getPlanDate().isBefore(firstDate)) {
            return plan.getPlanDate();
        }
        for (int i = 0; i <= MAX_PLAN_AHEAD_DAYS; i++) {
            LocalDate date = firstDate.plusDays(i);
            if (mapper.findByDate(userId, plan.getConceptId(), date).isEmpty()) {
                mapper.updatePlanDate(userId, plan.getId(), date);
                return date;
            }
        }
        throw new IllegalStateException("빈 복습 날짜가 없습니다: concept " + plan.getConceptId());
    }

    /**
     * 퀴즈 정답으로 이 TODO를 끝내도 되는지. 오답·찜·직접 추가로 생긴 원래 계획(단계 0, 원본 없음)은 L-1c처럼 날짜와 상관없이 끝낸다. 평가로 생긴 다음
     * 회차는 그날이 오기 전에는 끝내지 않는다 (AC5, PR 리뷰). 원본 계획을 지우면 {@code source_plan_id}가 NULL이 되므로 단계가 1 이상이면
     * 원본이 없어도 다음 회차로 본다 (Codex 리뷰). 단계 0 다음 회차는 내일 날짜라 원래 계획과 같게 다뤄도 된다.
     */
    private static boolean quizMayComplete(ReviewPlan plan, LocalDate doneDate) {
        boolean original = plan.getSourcePlanId() == null && plan.getStep() == 0;
        return original || !plan.getPlanDate().isAfter(doneDate);
    }

    /**
     * 확신하고 틀린 개념의 TODO를 단계 0·{@code firstDate}부터 빈 날로 당긴다 (WP-7 AC5, "다시"). TODO가 없는 개념은 건드리지 않는다
     * (호출자가 {@link #addWrongAnswers}로 넣는다). {@link #lockForQuiz} 뒤에 부른다. 호출자의 트랜잭션에 참여한다.
     *
     * @return 당긴 개념 id → 새 날짜
     */
    @Transactional
    public Map<Long, LocalDate> resetForConfidentWrong(
            long userId, Collection<Long> conceptIds, LocalDate firstDate) {
        Map<Long, LocalDate> reset = new HashMap<>();
        for (long conceptId : new TreeSet<>(conceptIds)) {
            Optional<ReviewPlan> todo = mapper.findTodoLocking(userId, conceptId);
            if (todo.isEmpty()) {
                continue;
            }
            ReviewPlan plan = todo.get();
            // 이미 그 날짜 이전(밀린·오늘·내일)이면 날짜는 두고 단계만 0으로
            if (!plan.getPlanDate().isAfter(firstDate)) {
                mapper.resetTodo(userId, plan.getId(), plan.getPlanDate());
                reset.put(conceptId, plan.getPlanDate());
                continue;
            }
            for (int i = 0; i <= MAX_PLAN_AHEAD_DAYS; i++) {
                LocalDate date = firstDate.plusDays(i);
                // 옮길 계획 자신이 있는 날은 빈 날로 본다 (새 행이 아니라 옮기기, Codex 리뷰)
                if (mapper.findByDate(userId, conceptId, date)
                        .filter(other -> !other.getId().equals(plan.getId()))
                        .isEmpty()) {
                    mapper.resetTodo(userId, plan.getId(), date);
                    reset.put(conceptId, date);
                    break;
                }
            }
        }
        return reset;
    }

    /**
     * 찜한 카드를 내일의 TODO 계획(reason WISH)으로 넣는다 (F-15 AC8, F-12가 부른다). 그 카드의 TODO가 이미 있거나 내일 날짜의 계획이
     * 있으면 넣지 않는다. 호출자의 트랜잭션에 참여한다. 카드가 PUBLISHED인지는 호출자가 확인한다.
     *
     * @return 넣었으면 그 계획, 아니면 비어 있다
     */
    @Transactional
    public Optional<Added> addWish(long userId, long conceptId) {
        LocalDate tomorrow = today().plusDays(1);
        if (addIfNoTodo(userId, conceptId, tomorrow, ReviewPlanReason.WISH, now())) {
            return Optional.of(new Added(conceptId, tomorrow));
        }
        return Optional.empty();
    }

    /**
     * 그 카드의 TODO가 없고 같은 날짜의 계획도 없으면 넣는다. 확인은 잠그지 않고 읽으므로, 다른 요청이 다른 날짜로 같은 카드의 TODO를 동시에 넣으면 DB
     * UNIQUE {@code uk_review_plans_one_todo}(회원·카드당 TODO 하나, V27 #329)가 막는다: INSERT IGNORE는 앞 요청이
     * 커밋할 때까지 기다렸다가 0을 돌려준다. @return 넣었으면 true
     */
    private boolean addIfNoTodo(
            long userId,
            long conceptId,
            LocalDate planDate,
            ReviewPlanReason reason,
            LocalDateTime now) {
        if (mapper.existsTodo(userId, conceptId)) {
            return false;
        }
        return mapper.insertIgnoringDuplicate(userId, conceptId, planDate, reason.name(), now) == 1;
    }

    // ── WP-7 간격 복습 (AC1~AC4·AC9) ──

    /**
     * TODO 계획을 평가로 완료하고 다음 회차 TODO를 만든다 (AC1). 다음 단계·날짜는 {@link ReviewSchedule}(목표일 당김 포함)이고, 그 날짜에
     * 그 개념의 계획이 있으면 다음 빈 날로 넣는다 (AC2). 계획 행을 잠그므로 같은 계획의 두 평가 중 하나만 성공한다.
     *
     * @throws BusinessException REVIEW_PLAN_404 없는·남의·비공개 카드의 계획, REVIEW_PLAN_002 이미 DONE
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReviewGradeResponse grade(long userId, long planId, ReviewGrade grade) {
        Visible visible = findVisible(userId, planId);
        ReviewPlan plan = visible.plan();
        if (plan.getStatus() != ReviewPlanStatus.TODO) {
            throw new BusinessException(ErrorCode.REVIEW_PLAN_002);
        }
        // 오늘·밀린 복습만 평가한다. 미래 회차를 연달아 평가해 간격을 끝까지 올리는 것을 막는다 (WP-7 PR 리뷰)
        if (plan.getPlanDate().isAfter(today())) {
            throw new BusinessException(ErrorCode.REVIEW_PLAN_003);
        }
        LocalDateTime now = now();
        ReviewPlanDoneVia doneVia = doneVia(userId, plan.getConceptId());
        if (mapper.markGraded(userId, planId, grade, now, doneVia, true) != 1) {
            throw new BusinessException(ErrorCode.REVIEW_PLAN_002);
        }
        plan.setStatus(ReviewPlanStatus.DONE);
        plan.setDoneAt(now);
        plan.setDoneVia(doneVia);
        plan.setGrade(grade);
        ReviewPlan next = scheduleNext(userId, plan, grade, now);
        refreshChallenges(userId, now);
        learningDayService.recordReviews(userId, now.toLocalDate(), 1); // WP-7 AC22
        return new ReviewGradeResponse(
                item(userId, plan, visible.concept()), item(userId, next, visible.concept()));
    }

    /**
     * 평가한 계획 다음 회차를 넣는다 (AC1·AC5). 호출자가 {@code plan}을 DONE으로 바꾼 뒤 부른다 (회원·카드당 TODO 하나). 그 사이 다른 요청이
     * 같은 카드의 TODO를 넣었으면 그것을 돌려준다.
     */
    private ReviewPlan scheduleNext(
            long userId, ReviewPlan plan, ReviewGrade grade, LocalDateTime now) {
        int step = ReviewSchedule.nextStep(plan.getStep(), grade);
        LocalDate first = ReviewSchedule.nextDate(today(), step, targetDate(userId));
        for (int i = 0; i <= MAX_PLAN_AHEAD_DAYS; i++) {
            LocalDate date = first.plusDays(i);
            if (mapper.insertNext(
                            userId,
                            plan.getConceptId(),
                            date,
                            plan.getReason().name(),
                            step,
                            plan.getId(),
                            now)
                    == 1) {
                return mapper.findByDate(userId, plan.getConceptId(), date).orElseThrow();
            }
            Optional<ReviewPlan> todo = mapper.findTodoLocking(userId, plan.getConceptId());
            if (todo.isPresent()) {
                return todo.get();
            }
        }
        throw new IllegalStateException("빈 복습 날짜가 없습니다: concept " + plan.getConceptId());
    }

    /**
     * 평가를 되돌린다 (AC4): 평가로 생긴 다음 회차 TODO를 지우고 계획을 TODO로 돌린다. 다음 회차를 이미 평가했으면 REVIEW_PLAN_002.
     *
     * @throws BusinessException REVIEW_PLAN_404, REVIEW_PLAN_002 평가로 끝낸 계획이 아니거나 다음 회차가 DONE,
     *     REVIEW_PLAN_409 그 카드의 다른 TODO가 있음 (퀴즈 오답으로 새로 생김)
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReviewGradeResponse undoGrade(long userId, long planId) {
        Visible visible = findVisible(userId, planId);
        ReviewPlan plan = visible.plan();
        if (plan.getStatus() != ReviewPlanStatus.DONE || plan.getGrade() == null) {
            throw new BusinessException(ErrorCode.REVIEW_PLAN_002);
        }
        Optional<ReviewPlan> next = mapper.findNextOf(userId, planId);
        if (next.isPresent()) {
            if (next.get().getStatus() == ReviewPlanStatus.DONE) {
                throw new BusinessException(ErrorCode.REVIEW_PLAN_002);
            }
            mapper.deleteOwned(userId, next.get().getId());
        }
        if (mapper.existsOtherTodo(userId, plan.getConceptId(), planId)) {
            throw new BusinessException(ErrorCode.REVIEW_PLAN_409);
        }
        LocalDateTime doneAt = plan.getDoneAt();
        mapper.revertGrade(userId, planId);
        refreshChallenges(userId, doneAt);
        // WP-7 AC22. 퀴즈 제출로 끝낸 계획은 복습 수에 더하지 않았으므로 빼지도 않는다 (#464 AC2). done_via QUIZ는 복습 화면 평가에도
        // 붙으므로(퀴즈로 학습한 카드) 셌는지는 review_counted로 본다 (리뷰 반영)
        if (plan.isReviewCounted()) {
            learningDayService.undoReview(userId, doneAt.toLocalDate());
        }
        plan.setStatus(ReviewPlanStatus.TODO);
        plan.setDoneAt(null);
        plan.setDoneVia(null);
        plan.setGrade(null);
        return new ReviewGradeResponse(item(userId, plan, visible.concept()), null);
    }

    /** 네 버튼의 다음 날짜 (AC3). 저장하지 않고 잠그지도 않는다. @throws BusinessException REVIEW_PLAN_404 */
    @Transactional(readOnly = true)
    public GradePreviewResponse gradePreview(long userId, long planId) {
        ReviewPlan plan = findVisible(userId, planId, false).plan();
        LocalDate target = targetDate(userId);
        return new GradePreviewResponse(
                planId,
                plan.getStep(),
                target,
                ReviewSchedule.preview(today(), plan.getStep(), target));
    }

    /** 밀린 TODO와 오늘 TODO를 날짜·id 순으로, 카드는 내 수준 요약·본문으로 (AC9). 공개되지 않은 카드의 계획은 뺀다. */
    @Transactional(readOnly = true)
    public TodayReviewResponse today(long userId) {
        LocalDate today = today();
        User user = userService.getActiveMember(userId);
        List<ReviewPlan> due = mapper.findDue(userId, today);
        Map<Long, Concept> cards =
                conceptQueryService.findPublishedFull(
                        due.stream().map(ReviewPlan::getConceptId).distinct().toList());
        Set<Long> quizRequired =
                cards.isEmpty()
                        ? Set.of()
                        : learningQueryService.quizRequired(userId, List.copyOf(cards.keySet()));
        Map<Long, MyLearningResponse> learning =
                learningQueryService.myLearning(userId, cards.keySet());
        Map<Long, List<PrerequisiteItem>> prerequisites =
                conceptPrerequisiteService.find(userId, cards.keySet());
        Map<Long, List<MyQuestionItem>> myQuestions =
                myQuestionService.findByConcepts(userId, cards.keySet());
        // NU-3 AC3: 카드마다 내 분석의 가장 최근 등장 위치 (한 번에)
        Map<Long, ConceptAppearanceResponse> myCode =
                conceptQueryService.findLatestAppearances(userId, cards.keySet());
        List<TodayReviewItem> items =
                due.stream()
                        .filter(plan -> cards.containsKey(plan.getConceptId()))
                        .map(
                                plan -> {
                                    Concept card = cards.get(plan.getConceptId());
                                    return new TodayReviewItem(
                                            ReviewPlanItemResponse.of(
                                                    plan,
                                                    ConceptSummaryResponse.from(card),
                                                    quizRequired.contains(card.getId()),
                                                    learning.get(card.getId())),
                                            plan.getPlanDate().isBefore(today),
                                            ReviewCardResponse.of(card, user.getLevel()),
                                            ReviewSchedule.preview(
                                                    today, plan.getStep(), user.getTargetDate()),
                                            prerequisites.getOrDefault(card.getId(), List.of()),
                                            myQuestions.getOrDefault(card.getId(), List.of()),
                                            myCode.containsKey(card.getId())
                                                    ? MyCodeResponse.from(myCode.get(card.getId()))
                                                    : null);
                                })
                        .toList();
        return new TodayReviewResponse(today, items.size(), items);
    }

    /** 공개 카드의 밀린·오늘 복습 수 (WP-7 AC27). {@link #today}의 {@code totalCount}와 같다. */
    @Transactional(readOnly = true)
    public int countDue(long userId) {
        return mapper.countDue(userId, today());
    }

    /** 활성 회원별 오늘 복습할 공개 카드 수 (0보다 큰 것만, NT-2 AC5 복습 알림 작업). */
    @Transactional(readOnly = true)
    public List<DueCount> findDueCounts(LocalDate today) {
        return mapper.findDueCounts(today);
    }

    /** 오늘 다음으로 잡힌 복습 날짜와 그날 공개 카드 수, 없으면 null (UX-7 AC19·AC20). */
    @Transactional(readOnly = true)
    public com.vibenote.reviewplan.domain.NextReview findNextReview(long userId) {
        return mapper.findNextReview(userId, today());
    }

    /** 공개 카드의 TODO 중 {@code before} 전날까지 잡힌 수 (WP-7 AC25). */
    @Transactional(readOnly = true)
    public int countTodoBefore(long userId, LocalDate before) {
        return mapper.countTodoBefore(userId, before);
    }

    private LocalDate targetDate(long userId) {
        return userService.getActiveMember(userId).getTargetDate();
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
