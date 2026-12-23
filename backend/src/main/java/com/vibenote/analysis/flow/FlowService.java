package com.vibenote.analysis.flow;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 실행 흐름 요청 접수·조회와 생성 결과 저장 (F-07). LLM 호출은 FlowGenerator가 트랜잭션 밖에서 한다. */
@Service
public class FlowService {

    static final String DUPLICATE_ENDPOINT = "같은 API·시나리오를 두 번 고를 수 없습니다.";

    private final FlowMapper flowMapper;
    private final AnalysisService analysisService;
    private final FlowProperties properties;
    private final ApplicationEventPublisher events;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final Clock clock;

    public FlowService(
            FlowMapper flowMapper,
            AnalysisService analysisService,
            FlowProperties properties,
            ApplicationEventPublisher events,
            UserService userService,
            AiUsageService aiUsageService,
            Clock clock) {
        this.flowMapper = flowMapper;
        this.analysisService = analysisService;
        this.properties = properties;
        this.events = events;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.clock = clock;
    }

    /**
     * 흐름 생성을 접수한다 (AC1, AC6~AC9). 분석 행을 잠근 채 개수를 세고 행을 만들며, 커밋된 뒤 생성이 시작된다 (FlowLauncher).
     *
     * @return 이 분석의 흐름 전체 (id 오름차순)
     */
    @Transactional
    public List<FlowResponse> request(
            long userId, long analysisId, List<CreateFlowsRequest.Endpoint> endpoints) {
        // WP-5 AC23: (API, 시나리오)가 흐름 하나다. 같은 API의 NORMAL과 FAILURE는 따로 만든다
        Map<String, CreateFlowsRequest.Endpoint> requested = new LinkedHashMap<>();
        for (CreateFlowsRequest.Endpoint e : endpoints) {
            if (requested.putIfAbsent(e.key(), e) != null) {
                throw new BusinessException(
                        ErrorCode.COMMON_400, Map.of("endpoints", DUPLICATE_ENDPOINT));
            }
        }
        // #458: 회원 → 분석 순으로 잠가(파일 설명 요청과 같은 순서) 같은 회원의 동시 요청이 하루 한도를 함께 넘지 못한다
        User user = userService.lockActiveMember(userId);
        AnalysisDetail analysis =
                flowMapper
                        .lockOwnedAnalysis(analysisId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_409);
        }
        Set<String> apis =
                analysis.getOverview() == null
                        ? Set.of()
                        : analysis.getOverview().apis().stream()
                                .map(FlowService::key)
                                .collect(Collectors.toSet());
        if (!requested.values().stream()
                .map(CreateFlowsRequest.Endpoint::endpoint)
                .allMatch(apis::contains)) {
            throw new BusinessException(ErrorCode.ANALYSIS_002);
        }

        Map<String, AnalysisFlow> existing =
                flowMapper.findByAnalysis(analysisId).stream()
                        .collect(Collectors.toMap(AnalysisFlow::key, Function.identity()));
        long active =
                existing.values().stream().filter(f -> f.getStatus() != FlowStatus.FAILED).count();
        List<CreateFlowsRequest.Endpoint> created = new ArrayList<>();
        List<AnalysisFlow> retried = new ArrayList<>();
        for (Map.Entry<String, CreateFlowsRequest.Endpoint> e : requested.entrySet()) {
            AnalysisFlow flow = existing.get(e.getKey());
            if (flow == null) {
                created.add(e.getValue());
            } else if (flow.getStatus() == FlowStatus.FAILED) {
                retried.add(flow);
            }
            // PENDING·DONE은 캐시: 다시 만들지 않고 그대로 돌려준다 (AC6)
        }
        if (active + created.size() + retried.size() > properties.maxPerAnalysis()) {
            throw new BusinessException(
                    ErrorCode.ANALYSIS_003,
                    "실행 흐름은 분석 하나에 " + properties.maxPerAnalysis() + "개까지 만들 수 있습니다.",
                    null);
        }

        // WP-2b (#383)·#458: 비상 스위치·하루 상한이면 새 흐름·다시 시도가 섞인 요청 전체를 접수하지 않는다(행·횟수 그대로).
        // 회원 하루 한도는 새 흐름과 다시 시도를 합쳐 본다 (FAILED는 세지 않았으므로 다시 시도는 다시 센다)
        int needed = created.size() + retried.size();
        if (needed > 0) {
            aiUsageService.checkAvailable(user, AiLimitKind.FLOW, needed);
        }

        LocalDateTime now = now();
        List<Long> started = new ArrayList<>();
        for (AnalysisFlow flow : retried) {
            // WP-2 AC23: 다시 시도 상한이면 이 요청 전체를 거절한다 (트랜잭션이라 앞서 바꾼 흐름도 되돌아간다)
            if (flowMapper.resetFailed(flow.getId(), properties.maxRetries(), now) != 1) {
                throw new BusinessException(
                        ErrorCode.ANALYSIS_019,
                        ErrorCode.ANALYSIS_019
                                .message()
                                .replace("{limit}", String.valueOf(properties.maxRetries())),
                        null);
            }
            flowMapper.recordRequest(userId, analysisId, flow.getId(), now);
            started.add(flow.getId());
        }
        for (CreateFlowsRequest.Endpoint e : created) {
            AnalysisFlow flow =
                    AnalysisFlow.pending(analysisId, e.endpoint(), e.scenarioOrNormal(), now);
            flowMapper.insert(flow);
            flowMapper.recordRequest(userId, analysisId, flow.getId(), now);
            started.add(flow.getId());
        }
        if (!started.isEmpty()) {
            events.publishEvent(new FlowRequestedEvent(started));
        }
        return responses(analysisId, true);
    }

    /**
     * 끝난(DONE·FAILED) 흐름을 지운다 (WP-5 AC27). 그 흐름의 다른 수준 설명(WP-6)도 지워 상한 칸이 빈다. 분석 행을 잠가 같은 분석의 흐름
     * 요청과 차례로 돈다.
     */
    @Transactional
    public void delete(long userId, long analysisId, long flowId) {
        flowMapper
                .lockOwnedAnalysis(analysisId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        AnalysisFlow flow =
                flowMapper
                        .findById(flowId)
                        .filter(f -> f.getAnalysisId() == analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_028));
        if (flow.getStatus() == FlowStatus.PENDING
                || flowMapper.deleteFinished(analysisId, flowId) == 0) {
            throw new BusinessException(ErrorCode.ANALYSIS_027);
        }
        flowMapper.deleteLevelExplanations(analysisId, flowId);
        flowMapper.deleteExplanationNotes(analysisId, flowId);
    }

    /** 볼 수 있는 분석(내 것 또는 공개·완료된 남의 것, F-19)의 흐름 전체 (AC10). 분석이 진행 중이어도 조회는 된다. */
    @Transactional(readOnly = true)
    public List<FlowResponse> list(long userId, long analysisId) {
        return list(AnalysisViewer.member(userId), analysisId);
    }

    /** 비회원도 받는 공개 GET (WP-1 AC4). */
    @Transactional(readOnly = true)
    public List<FlowResponse> list(AnalysisViewer viewer, long analysisId) {
        var analysis = analysisService.checkViewable(viewer, analysisId);
        return responses(analysisId, viewer.isOwnerOf(analysis.getUserId()));
    }

    /** 아직 PENDING인 흐름 (생성기 입력). 이미 끝났거나 없으면 empty. */
    public Optional<AnalysisFlow> findPending(long flowId) {
        return flowMapper.findById(flowId).filter(f -> f.getStatus() == FlowStatus.PENDING);
    }

    /** 생성기 입력용 분석 + overview. */
    public Optional<AnalysisDetail> findAnalysis(long analysisId) {
        return flowMapper.findAnalysis(analysisId);
    }

    /** 생성 결과 저장. LLM 호출과 분리한 짧은 트랜잭션. 그 사이 재시작 복구 등으로 이미 끝났으면 바꾸지 않는다. */
    @Transactional
    public void complete(long flowId, FlowResult result) {
        complete(flowId, result, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절)
     */
    @Transactional
    public void complete(long flowId, FlowResult result, Integer attempt) {
        flowMapper.complete(
                flowId, result.summary(), result.steps().toArray(FlowStep[]::new), now(), attempt);
    }

    /** PENDING 흐름을 FAILED로. 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 새 트랜잭션으로 쓴다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long flowId, ErrorCode code) {
        markFailed(flowId, code, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long flowId, ErrorCode code, Integer attempt) {
        flowMapper.markFailed(flowId, code.name(), now(), attempt);
    }

    /** PENDING 흐름을 모두 FAILED·ANALYSIS_500으로 (서버 재시작, AC11). 바꾼 수를 돌려준다. */
    @Transactional
    public int failInterrupted() {
        return failInterrupted(null);
    }

    /** 그 시각보다 오래 멈춘 것만 FAILED·ANALYSIS_500으로 (WP-2 AC25 감시). {@code null}이면 모두. */
    @Transactional
    public int failInterrupted(LocalDateTime before) {
        return flowMapper.failAllPending(ErrorCode.ANALYSIS_500.name(), now(), before);
    }

    /**
     * 흐름 전체. 단계의 파일 정보는 보는 사람에 맞춘다 (#468, {@link FlowStepScope}): 주인은 선별 밖 파일 단계에도 fileId가 붙고, 남에게는
     * 선별 밖 파일 단계의 경로·symbol이 없다.
     */
    private List<FlowResponse> responses(long analysisId, boolean owner) {
        List<FlowResponse> responses =
                flowMapper.findByAnalysis(analysisId).stream().map(FlowResponse::from).toList();
        if (responses.stream().allMatch(r -> r.steps() == null || r.steps().isEmpty())) {
            return responses;
        }
        List<AnalysisFile> files = analysisService.findFileRefs(analysisId);
        return responses.stream()
                .map(r -> r.withSteps(FlowStepScope.apply(r.steps(), owner, files)))
                .toList();
    }

    /** 흐름 endpoint 문자열 ({@code "{METHOD} {path}"}). 수준 전환(WP-6)도 같은 규칙으로 API를 찾는다. */
    public static String key(ApiEndpoint api) {
        return api.method() + " " + api.path();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    /** 실행기에서 시작할 때 (UC-1 S2). 감시는 이 시각부터 잰다. */
    @Transactional
    public void markStarted(long id) {
        flowMapper.markStarted(id, now());
    }
}
