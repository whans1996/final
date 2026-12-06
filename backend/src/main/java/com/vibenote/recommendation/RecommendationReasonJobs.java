package com.vibenote.recommendation;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.Level;
import com.vibenote.llm.LlmBudget;
import com.vibenote.recommendation.domain.RecommendationReason;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;

/**
 * 추천 이유 LLM 생성을 백그라운드로 돌리고 마감까지만 기다린다 (WP-4 AC1~AC4, N1·R18).
 *
 * <ul>
 *   <li>회원당 진행 중 생성은 1개다. 진행 중이면 새로 부르지 않고 "준비 중"으로 답한다 (AC2)
 *   <li>마감({@code recommendation.reason-deadline})이 지나면 "준비 중"으로 먼저 답하고, 늦게 끝난 결과도 이유 캐시에 저장한다
 *       (AC1)
 *   <li>하루 한도({@code ai-limits.recommendation})·실패 유예({@code recommendation.failure-backoff})·비상
 *       스위치·전체 하루 상한이면 부르지 않는다 (AC3·AC4). 이때는 "준비 중"이 아니다
 * </ul>
 *
 * <p>진행 중 표시는 서버 메모리에 둔다 (서버 1대 전제, 배포 계획 1.5절). 생성은 트랜잭션 밖에서 하고 결과 저장만 짧게 한다.
 */
@Component
class RecommendationReasonJobs {

    private static final Logger log = LoggerFactory.getLogger(RecommendationReasonJobs.class);

    /** 생성한 이유와 아직 만드는 중인지. */
    record Outcome(Map<Long, String> reasons, boolean pending) {
        static Outcome none() {
            return new Outcome(Map.of(), false);
        }

        static Outcome waiting() {
            return new Outcome(Map.of(), true);
        }
    }

    private final RecommendationReasonGenerator generator;
    private final RecommendationMapper mapper;
    private final AiUsageService aiUsageService;
    private final LlmBudget llmBudget;
    private final RecommendationProperties properties;
    private final TaskExecutor executor;
    private final Clock clock;
    private final Map<Long, CompletableFuture<Map<Long, String>>> running =
            new ConcurrentHashMap<>();

    RecommendationReasonJobs(
            RecommendationReasonGenerator generator,
            RecommendationMapper mapper,
            AiUsageService aiUsageService,
            LlmBudget llmBudget,
            RecommendationProperties properties,
            @Qualifier(RecommendationExecutorConfig.EXECUTOR) TaskExecutor executor,
            Clock clock) {
        this.generator = generator;
        this.mapper = mapper;
        this.aiUsageService = aiUsageService;
        this.llmBudget = llmBudget;
        this.properties = properties;
        this.executor = executor;
        this.clock = clock;
    }

    /**
     * 캐시가 없거나 신호 키가 바뀐 카드의 이유를 만든다.
     *
     * @param misses 이유가 필요한 카드 (비어 있지 않다)
     */
    Outcome fetch(long userId, Level level, List<ScoredConcept> misses) {
        // 회원별 슬롯을 먼저 잡고 한도·실패 유예를 본다. 거꾸로 하면 검사와 슬롯 사이에 같은 회원의 다른 요청이
        // 생성·실패 기록·슬롯 반납까지 끝내 유예 중에 다시 부를 수 있다 (AC3·AC4, Codex 리뷰)
        CompletableFuture<Map<Long, String>> future = new CompletableFuture<>();
        if (running.putIfAbsent(userId, future) != null) {
            return Outcome.waiting();
        }
        boolean allowed = false;
        try {
            allowed = mayCall(userId);
        } finally {
            // 거절이든 조회 예외든 슬롯을 돌려준다 (남으면 그 회원은 계속 "준비 중"이 된다)
            if (!allowed) {
                running.remove(userId, future);
                future.complete(Map.of());
            }
        }
        if (!allowed) {
            return Outcome.none();
        }
        try {
            executor.execute(() -> generate(userId, level, misses, future));
        } catch (TaskRejectedException e) {
            running.remove(userId, future);
            log.warn("추천 이유 실행기가 가득 차 회원 {}에게 규칙 이유를 줌", userId);
            return Outcome.none();
        }
        try {
            return new Outcome(
                    future.get(properties.reasonDeadline().toMillis(), TimeUnit.MILLISECONDS),
                    false);
        } catch (TimeoutException e) {
            return Outcome.waiting();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Outcome.waiting();
        } catch (ExecutionException e) {
            return Outcome.none();
        }
    }

    /** 테스트가 백그라운드 생성이 모두 끝났는지 볼 때 쓴다. */
    int runningCount() {
        return running.size();
    }

    private boolean mayCall(long userId) {
        if (!llmBudget.available()) {
            return false;
        }
        if (!aiUsageService.hasRemaining(userId, AiLimitKind.RECOMMENDATION)) {
            return false;
        }
        LocalDateTime lastFailure = mapper.findLastFailedLlmCallAt(userId);
        return lastFailure == null
                || !lastFailure.isAfter(now().minus(properties.failureBackoff()));
    }

    private void generate(
            long userId,
            Level level,
            List<ScoredConcept> misses,
            CompletableFuture<Map<Long, String>> future) {
        Map<Long, String> reasons = Map.of();
        boolean recorded = false;
        try {
            RecommendationReasonGenerator.Generated generated =
                    generator.generate(userId, level, misses);
            // 저장보다 먼저 센다: 저장이 실패해도 LLM은 이미 불렀으므로 한도·실패 유예에 잡혀야 한다 (AC3·R18, 리뷰 반영)
            // 비용 가드로 막혀 공급자를 부르지 않았으면 세지 않는다 (AC3 전체 상한, Codex 리뷰)
            recorded = !generated.called() || recordCall(userId, generated.succeeded());
            reasons = generated.reasons();
            save(userId, misses, reasons);
        } catch (RuntimeException e) {
            // 회원이 그사이 탈퇴(행 삭제)했거나 저장이 실패해도 요청 쪽은 규칙 이유로 답한다
            log.warn("회원 {} 추천 이유 백그라운드 생성·저장 실패", userId, e);
            if (!recorded) {
                recordCall(userId, false);
            }
        } finally {
            running.remove(userId, future);
            future.complete(reasons);
        }
    }

    /** 호출 1회를 남긴다. 회원이 그사이 탈퇴해 FK가 깨지면 남기지 못해도 된다. */
    private boolean recordCall(long userId, boolean succeeded) {
        try {
            mapper.insertLlmCall(userId, succeeded, now());
            return true;
        } catch (RuntimeException e) {
            log.warn("회원 {} 추천 이유 호출 기록 실패", userId, e);
            return false;
        }
    }

    private void save(long userId, List<ScoredConcept> misses, Map<Long, String> reasons) {
        List<RecommendationReason> fresh =
                misses.stream()
                        .filter(s -> reasons.containsKey(s.concept().id()))
                        .map(
                                s ->
                                        new RecommendationReason(
                                                s.concept().id(),
                                                reasons.get(s.concept().id()),
                                                s.signalKey()))
                        .toList();
        if (!fresh.isEmpty()) {
            mapper.upsertReasons(userId, fresh, now());
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
