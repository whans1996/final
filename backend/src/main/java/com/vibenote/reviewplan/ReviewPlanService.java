package com.vibenote.reviewplan;

import com.vibenote.challenge.ChallengeGoalType;
import com.vibenote.challenge.ChallengeProgressService;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import com.vibenote.concept.ncs.NcsUnitService;
import com.vibenote.learning.LearningQueryService;
import com.vibenote.learning.domain.ConceptLearningState;
import com.vibenote.reviewplan.domain.NcsCandidate;
import com.vibenote.reviewplan.domain.ReviewPlan;
import com.vibenote.reviewplan.dto.NcsPlanAddResponse;
import com.vibenote.reviewplan.dto.ReviewPlanItemResponse;
import com.vibenote.reviewplan.dto.ReviewPlanListResponse;
import com.vibenote.user.UserService;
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
    private final Clock clock;

    public ReviewPlanService(
            ReviewPlanMapper mapper,
            ConceptQueryService conceptQueryService,
            ChallengeProgressService challengeProgressService,
            LearningQueryService learningQueryService,
            NcsUnitService ncsUnitService,
            UserService userService,
            Clock clock) {
        this.ncsUnitService = ncsUnitService;
        this.userService = userService;
        this.mapper = mapper;
        this.conceptQueryService = conceptQueryService;
        this.challengeProgressService = challengeProgressService;
        this.learningQueryService = learningQueryService;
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
        return new ReviewPlanListResponse(
                today,
                from,
                to,
                toItems(overdue, concepts, quizRequired),
                toItems(items, concepts, quizRequired));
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
            Set<Long> quizRequired) {
        return plans.stream()
                .filter(plan -> concepts.containsKey(plan.getConceptId()))
                .map(
                        plan ->
                                ReviewPlanItemResponse.of(
                                        plan,
                                        concepts.get(plan.getConceptId()),
                                        quizRequired.contains(plan.getConceptId())))
                .toList();
    }

    private ReviewPlanItemResponse item(
            long userId, ReviewPlan plan, ConceptSummaryResponse concept) {
        return ReviewPlanItemResponse.of(
                plan,
                concept,
                !learningQueryService.quizRequired(userId, List.of(plan.getConceptId())).isEmpty());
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
        lockMember(userId);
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
        lockMember(userId);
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
        List<ReviewPlanItemResponse> added =
                addedIds.stream()
                        .map(
                                id ->
                                        ReviewPlanItemResponse.of(
                                                mapper.findByDate(userId, id, date).orElseThrow(),
                                                concepts.get(id),
                                                quizRequired.contains(id)))
                        .toList();
        return new NcsPlanAddResponse(
                added, skippedLearned, skippedPlanned, open.size() - picked.size());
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
        lockMember(userId); // 되돌림(DONE→TODO)도 TODO를 만든다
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
        mapper.updateStatus(userId, planId, status, doneAt, doneVia);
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
        ReviewPlan plan =
                mapper.findOwned(userId, planId)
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
        lockMember(userId);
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
        lockMember(userId);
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
     * @return TODO를 완료한 개념 id → 그 계획 날짜
     */
    @Transactional
    public Map<Long, LocalDate> completeByQuiz(
            long userId, Collection<Long> conceptIds, LocalDateTime doneAt) {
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
        Map<Long, LocalDate> completed = new HashMap<>();
        Set<LocalDate> doneDates = new TreeSet<>();
        for (long conceptId : learned) {
            Optional<ReviewPlan> todo = mapper.findTodo(userId, conceptId);
            if (todo.isPresent()) {
                mapper.updateStatus(
                        userId,
                        todo.get().getId(),
                        ReviewPlanStatus.DONE,
                        doneAt,
                        ReviewPlanDoneVia.QUIZ);
                completed.put(conceptId, todo.get().getPlanDate());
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
        return completed;
    }

    /**
     * 찜한 카드를 내일의 TODO 계획(reason WISH)으로 넣는다 (F-15 AC8, F-12가 부른다). 그 카드의 TODO가 이미 있거나 내일 날짜의 계획이
     * 있으면 넣지 않는다. 호출자의 트랜잭션에 참여한다. 카드가 PUBLISHED인지는 호출자가 확인한다.
     *
     * @return 넣었으면 그 계획, 아니면 비어 있다
     */
    @Transactional
    public Optional<Added> addWish(long userId, long conceptId) {
        lockMember(userId);
        LocalDate tomorrow = today().plusDays(1);
        if (addIfNoTodo(userId, conceptId, tomorrow, ReviewPlanReason.WISH, now())) {
            return Optional.of(new Added(conceptId, tomorrow));
        }
        return Optional.empty();
    }

    /**
     * 같은 회원의 TODO 만들기를 줄 세운다 (#329, 한 회원·카드의 TODO는 하나). DB UNIQUE는 같은 날짜만 막고 TODO 있음 확인은 잠그지 않고
     * 읽으므로, 다른 날짜로 동시에 넣으면 TODO가 둘 생길 수 있었다. 회원 행을 배타 잠금해 같은 회원의 다른 요청은 이 트랜잭션이 끝날 때까지 기다리고, 그 뒤
     * 커밋된 TODO를 본다.
     *
     * <p><b>트랜잭션의 첫 잠금이어야 한다</b>: 자식 행 INSERT의 외래 키 검사는 회원 행에 공유 잠금을 잡는다. 그 뒤에 배타 잠금으로 올리면 같은 회원의 두
     * 트랜잭션이 서로 기다릴 수 있다. 그래서 TODO를 만들 수 있는 요청(퀴즈 제출, 찜)은 다른 쓰기 전에 이것을 먼저 부른다. 같은 트랜잭션 안에서 다시 불러도
     * 된다.
     */
    @Transactional
    public void lockMember(long userId) {
        mapper.lockMember(userId);
    }

    /** 그 카드의 TODO가 없고 같은 날짜의 계획도 없으면 넣는다. @return 넣었으면 true */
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

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
