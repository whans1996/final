package com.vibenote.analysis.level;

import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.level.dto.LevelRunResponse;
import com.vibenote.analysis.level.dto.LevelsResponse;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 수준 전환 작업 접수·취소·상태 (WP-6 F3). 접수는 PENDING으로 두고 커밋 뒤 {@link LevelRunLauncher}가 {@link LevelRunJob}을
 * 실행한다. 작업이 단위를 저장·셀 때 부르는 짧은 트랜잭션도 여기 있다.
 */
@Service
public class LevelRunService {

    static final String LEVEL_INVALID = "수준은 BEGINNER·JUNIOR·SENIOR 중 하나여야 합니다.";
    static final String FOCUS_INVALID = "먼저 만들 파일은 이 분석에서 설명이 있는 파일이어야 합니다.";

    private final LevelMapper levelMapper;
    private final AnalysisMapper analysisMapper;
    private final AnalysisService analysisService;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    LevelRunService(
            LevelMapper levelMapper,
            AnalysisMapper analysisMapper,
            AnalysisService analysisService,
            UserService userService,
            AiUsageService aiUsageService,
            ApplicationEventPublisher events,
            Clock clock) {
        this.levelMapper = levelMapper;
        this.analysisMapper = analysisMapper;
        this.analysisService = analysisService;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.events = events;
        this.clock = clock;
    }

    /**
     * 다른 수준 설명을 요청한다 (AC2·AC9·AC10). 잠금 순서는 회원 → 분석이라 같은 회원의 동시 요청이 한도를 함께 넘지 못하고, 같은 분석의 두 요청은 하나만
     * 시작한다. 검사 순서는 AC10.
     */
    @Transactional
    public LevelRunResponse request(
            long userId, long analysisId, String levelText, Long focusFileId) {
        User user = userService.lockActiveMember(userId);
        AnalysisDetail analysis =
                analysisMapper
                        .lockOwnedDetail(analysisId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        Level level = parseLevel(levelText);
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_014);
        }
        if (level == analysis.getLevel()) {
            throw new BusinessException(ErrorCode.ANALYSIS_015);
        }
        List<LevelRun> runs = levelMapper.findRuns(analysisId);
        Optional<LevelRun> existing = runs.stream().filter(r -> r.getLevel() == level).findFirst();
        if (existing.isPresent() && existing.get().getStatus().inProgress()) {
            throw new BusinessException(ErrorCode.ANALYSIS_015);
        }
        Units units = units(analysisId, level);
        // #465: DONE 뒤 생긴 단위(선별 밖 파일 설명·나중에 넣은 파일·새 흐름)가 있으면 빠진 단위만 다시 만든다
        boolean done = existing.isPresent() && existing.get().getStatus() == LevelRunStatus.DONE;
        if (done && units.done() >= units.total()) {
            throw new BusinessException(ErrorCode.ANALYSIS_015);
        }
        if (runs.stream().anyMatch(r -> r.getStatus().inProgress())) {
            throw new BusinessException(ErrorCode.ANALYSIS_016);
        }
        if (focusFileId != null && !units.fileIds().contains(focusFileId)) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("focusFileId", FOCUS_INVALID));
        }
        LocalDateTime now = LocalDateTime.now(clock);
        // 같은 날 만든 단위가 있는 취소를 다시 요청하면 그 차감을 이어 간다. 0으로 되돌리면 다시 요청 → 바로 취소로 앞의 차감이 사라진다
        // #465: 같은 날 끝낸 DONE을 마저 만들 때도 앞의 차감을 이어 간다
        int carried =
                existing.filter(
                                r ->
                                        r.getStatus() == LevelRunStatus.CANCELED
                                                || r.getStatus() == LevelRunStatus.DONE)
                        .filter(r -> r.getRequestedAt().toLocalDate().equals(now.toLocalDate()))
                        .map(LevelRun::getMadeUnits)
                        .orElse(0);
        if (existing.isPresent() && units.done() == units.total()) {
            // 취소·실패 뒤 빠진 단위가 없으면 만들 것이 없으므로 한도를 쓰지 않고 DONE으로 닫는다
            LevelRun run = existing.get();
            fill(run, LevelRunStatus.DONE, focusFileId, units, userId, run.getRequestedAt());
            run.setMadeUnits(carried);
            run.setFinishedAt(now);
            levelMapper.resetRun(run);
            return LevelRunResponse.from(run);
        }
        aiUsageService.checkAvailable(user, AiLimitKind.ANALYSIS);
        LevelRun run = existing.orElseGet(LevelRun::new);
        run.setAnalysisId(analysisId);
        run.setLevel(level);
        fill(run, LevelRunStatus.PENDING, focusFileId, units, userId, now);
        run.setMadeUnits(carried);
        run.setFinishedAt(null);
        if (existing.isPresent()) {
            levelMapper.resetRun(run);
        } else {
            levelMapper.insertRun(run);
        }
        events.publishEvent(new LevelRunRequestedEvent(run.getId()));
        return LevelRunResponse.from(run);
    }

    private static void fill(
            LevelRun run,
            LevelRunStatus status,
            Long focusFileId,
            Units units,
            long userId,
            LocalDateTime requestedAt) {
        run.setStatus(status);
        run.setFocusFileId(focusFileId);
        run.setTotalUnits(units.total());
        run.setDoneUnits(units.done());
        run.setMadeUnits(0);
        run.setFailedUnits(0);
        run.setErrorCode(null);
        run.setRequestedBy(userId);
        run.setRequestedAt(requestedAt);
    }

    /** 진행 중인 작업을 취소한다 (AC8). 실행기는 다음 단위를 시작하기 전에 멈춘다. */
    @Transactional
    public void cancel(long userId, long analysisId, String levelText) {
        analysisMapper
                .lockOwnedDetail(analysisId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        Level level = parseLevel(levelText);
        LevelRun run =
                levelMapper
                        .findRun(analysisId, level)
                        .filter(r -> r.getStatus().inProgress())
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_017));
        levelMapper.cancelRun(run.getId(), LocalDateTime.now(clock));
    }

    /** 수준 3개의 상태 (AC5). 분석 상세를 볼 수 있는 누구나. */
    @Transactional(readOnly = true)
    public LevelsResponse levels(AnalysisViewer viewer, long analysisId) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        Map<Level, LevelRun> runs =
                levelMapper.findRuns(analysisId).stream()
                        .collect(Collectors.toMap(LevelRun::getLevel, Function.identity()));
        // DONE 수준이 있을 때만 한 번 센다 (수준 2개가 같이 쓴다)
        Supplier<UnitIds> ids = memoize(() -> unitIds(analysisId));
        List<LevelRunResponse> levels =
                Arrays.stream(Level.values())
                        .map(
                                l ->
                                        l == analysis.getLevel()
                                                ? LevelRunResponse.original(l)
                                                : Optional.ofNullable(runs.get(l))
                                                        .map(r -> current(analysisId, r, ids))
                                                        .orElseGet(() -> LevelRunResponse.none(l)))
                        .toList();
        boolean canRequest =
                viewer.isOwnerOf(analysis.getUserId())
                        && analysis.getStatus() == AnalysisStatus.DONE
                        && aiUsageService.hasRemaining(viewer.userId(), AiLimitKind.ANALYSIS);
        return new LevelsResponse(analysis.getLevel(), canRequest, levels);
    }

    /**
     * DONE 수준은 지금 단위 수로 답한다 (#465). 끝난 뒤 생긴 파일 설명·흐름이 있으면 doneUnits &lt; totalUnits라 화면이 "마저 만들기"를
     * 보인다. 진행 중·실패·취소는 작업 행 그대로다.
     */
    private LevelRunResponse current(long analysisId, LevelRun run, Supplier<UnitIds> ids) {
        if (run.getStatus() != LevelRunStatus.DONE) {
            return LevelRunResponse.from(run);
        }
        Units units = ids.get().units(analysisId, run.getLevel());
        return LevelRunResponse.from(run).withUnits(units.done(), units.total());
    }

    private static <T> Supplier<T> memoize(Supplier<T> source) {
        Object[] box = new Object[1];
        return () -> {
            if (box[0] == null) {
                box[0] = source.get();
            }
            @SuppressWarnings("unchecked")
            T value = (T) box[0];
            return value;
        };
    }

    /** 경로의 수준 글자. 틀리면 COMMON_400. */
    static Level parseLevel(String levelText) {
        return Arrays.stream(Level.values())
                .filter(l -> l.name().equals(levelText))
                .findFirst()
                .orElseThrow(
                        () ->
                                new BusinessException(
                                        ErrorCode.COMMON_400, Map.of("level", LEVEL_INVALID)));
    }

    /** 전체 단위(개요 1 + 설명 있는 파일 + 단계 있는 DONE 흐름)와 그중 그 수준에서 이미 만든 수. */
    private Units units(long analysisId, Level level) {
        return unitIds(analysisId).units(analysisId, level);
    }

    /** 단위 id와 만든 설명 자리. 글·JSON을 읽지 않는 가벼운 쿼리 3개다 (수준 목록 폴링, #465 PR 리뷰). */
    private UnitIds unitIds(long analysisId) {
        return new UnitIds(
                Set.copyOf(levelMapper.findExplainedFileIds(analysisId)),
                Set.copyOf(levelMapper.findDoneFlowIdsWithSteps(analysisId)),
                levelMapper.findExplanationKeys(analysisId));
    }

    private record UnitIds(Set<Long> fileIds, Set<Long> flowIds, List<ExplanationKey> made) {
        Units units(long analysisId, Level level) {
            Set<String> current = new HashSet<>();
            for (ExplanationKey e : made) {
                if (e.level() != level) {
                    continue;
                }
                boolean live =
                        switch (e.targetType()) {
                            case OVERVIEW -> e.targetId() == analysisId;
                            case FILE -> fileIds.contains(e.targetId());
                            case FLOW -> flowIds.contains(e.targetId());
                        };
                if (live) {
                    current.add(e.targetType() + ":" + e.targetId());
                }
            }
            return new Units(1 + fileIds.size() + flowIds.size(), current.size(), fileIds);
        }
    }

    private record Units(int total, int done, Set<Long> fileIds) {}

    // ── 작업(LevelRunJob)이 부르는 짧은 트랜잭션 ──

    // 아래는 모두 작업이 시작 때 읽은 attempt가 아직 RUNNING일 때만 쓴다 (V34). 취소됐거나 같은 행이 다시 요청됐으면
    // 옛 작업은 아무것도 바꾸지 않는다

    /** PENDING → RUNNING. 그사이 취소·다시 요청됐으면 false. */
    @Transactional
    public boolean start(LevelRun run) {
        return levelMapper.startRun(run.getId(), run.getAttempt(), LocalDateTime.now(clock)) == 1;
    }

    /**
     * 단위 하나를 세고 저장한다 (AC3). 잠금은 취소·삭제·다시 요청과 같은 순서로 분석 행(공유) → 작업 행이다. 셈을 먼저 해 작업 행을 잠그므로 취소와 겹쳐도 둘
     * 중 하나만 된다. 취소된 뒤에 온 응답은 버린다 (AC8).
     *
     * @return 저장했으면 true
     */
    @Transactional
    public boolean saveUnit(
            LevelRun run, ExplanationTarget type, long targetId, LevelContent content) {
        levelMapper.lockAnalysisShared(run.getAnalysisId());
        if (levelMapper.addDone(run.getId(), run.getAttempt()) != 1) {
            return false;
        }
        // WP-5 AC27: LLM을 기다리는 사이 주인이 흐름을 지웠으면 단위는 센 채 설명은 남기지 않는다 (흐름 삭제도 분석 행을 잠근다)
        if (type == ExplanationTarget.FLOW
                && !levelMapper.existsFlow(run.getAnalysisId(), targetId)) {
            return true;
        }
        levelMapper.upsertExplanation(
                run.getAnalysisId(),
                run.getLevel(),
                type,
                targetId,
                content,
                LocalDateTime.now(clock));
        return true;
    }

    @Transactional
    public void failUnit(LevelRun run) {
        levelMapper.addFailed(run.getId(), run.getAttempt());
    }

    /** 이 작업이 아직 계속해도 되는가 (취소·다시 요청이면 false, AC8). */
    @Transactional(readOnly = true)
    public boolean isCurrent(LevelRun run) {
        return levelMapper.isCurrent(run.getId(), run.getAttempt());
    }

    /** RUNNING이면 끝낸다 (AC3·AC7). */
    @Transactional
    public void finish(LevelRun run, LevelRunStatus status, ErrorCode errorCode) {
        levelMapper.finishRun(
                run.getId(),
                run.getAttempt(),
                status,
                errorCode == null ? null : errorCode.name(),
                LocalDateTime.now(clock));
    }

    /**
     * PENDING·RUNNING이면 FAILED (AC11). 실행기가 거절할 때 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 새 트랜잭션으로 쓴다 (F-28b
     * {@code markFailed}와 같은 이유).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long runId, ErrorCode errorCode) {
        levelMapper.failRun(runId, null, errorCode.name(), LocalDateTime.now(clock));
    }

    /** 작업 중 예기치 못한 오류: 그 attempt일 때만 FAILED (다시 요청된 새 작업은 건드리지 않는다). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(LevelRun run, ErrorCode errorCode) {
        levelMapper.failRun(
                run.getId(), run.getAttempt(), errorCode.name(), LocalDateTime.now(clock));
    }

    /** 재시작으로 중단된 작업을 FAILED로 (AC11). FAILED는 한도에서 빠진다. */
    @Transactional
    public int failInterrupted() {
        return failInterrupted(null);
    }

    /** 그 시각보다 먼저 요청한 것만 FAILED·ANALYSIS_500으로 (WP-2 AC25 감시). {@code null}이면 모두. */
    @Transactional
    public int failInterrupted(LocalDateTime before) {
        return levelMapper.failInterrupted(
                ErrorCode.ANALYSIS_500.name(), LocalDateTime.now(clock), before);
    }
}
