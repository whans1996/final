package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.flow.unit.dto.FlowUnitCustomRequest;
import com.vibenote.analysis.flow.unit.dto.FlowUnitCustomResponse;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmBudget;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 선택 단원 만들기 접수 (FR-1d AC46·AC47). 분석 주인이 지도에서 고른 파일 1~5개(또는 모듈 경로 아래 최대 5개)로 단원 행을 PENDING으로 만들고,
 * 커밋 뒤 {@link FlowUnitCustomGenerator}가 채운다. 하루 3개(KST, 실패 제외)까지다.
 */
@Service
public class FlowUnitCustomService {

    /** 선택 단원의 {@code method} 칸 값. 화면은 {@code source}로 구분한다. */
    public static final String METHOD = "CUSTOM";

    static final int MAX_FILES = 5;
    static final int DAILY_LIMIT = 3;

    /** 이보다 오래 PENDING이면 멈춘 것으로 본다 (멈춘 작업 감시의 요청 시 작업 기준과 같다). */
    static final Duration STALE = Duration.ofMinutes(15);

    static final String PENDING_TITLE = "내가 고른 코드";

    private final FlowUnitMapper mapper;
    private final AnalysisService analysisService;
    private final UserService userService;
    private final LlmBudget llmBudget;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    FlowUnitCustomService(
            FlowUnitMapper mapper,
            AnalysisService analysisService,
            UserService userService,
            LlmBudget llmBudget,
            ApplicationEventPublisher events,
            Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.userService = userService;
        this.llmBudget = llmBudget;
        this.events = events;
        this.clock = clock;
    }

    /**
     * @throws BusinessException COMMON_400 고른 파일 0개·6개 이상·둘 다 없음·둘 다 있음·모듈 아래 파일 없음, ANALYSIS_404
     *     남의·없는 분석, ANALYSIS_033 DONE이 아니거나 전체 실행을 끈·퀴즈가 없는 분석, ANALYSIS_001 그 분석의 파일이 아님,
     *     ANALYSIS_038 하루 한도, LLM_001 서비스 전체 한도
     */
    @Transactional
    public FlowUnitCustomResponse create(
            long userId, long analysisId, FlowUnitCustomRequest request) {
        Target target = target(request);
        // 회원 잠금을 첫 조회로 둔다: 같은 회원의 동시 요청이 한도 셈에서 앞 요청의 행을 보게
        userService.lockActiveMember(userId);
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        // 확인 3문항을 담을 퀴즈가 없으면(퀴즈 만들기 실패) 4단계를 끝낼 수 없다 (AC46, PR #592 Codex)
        if (analysis.getStatus() != AnalysisStatus.DONE
                || !analysis.isFullAnalysis()
                || !mapper.hasQuiz(analysisId)) {
            throw new BusinessException(ErrorCode.ANALYSIS_033);
        }
        List<FlowUnitMapper.CustomFile> files = files(analysisId, target);
        LocalDateTime now = now();
        mapper.failStaleCustom(userId, now.minus(STALE));
        if (mapper.countCustomSince(userId, LocalDate.now(clock).atStartOfDay()) >= DAILY_LIMIT) {
            throw new BusinessException(ErrorCode.ANALYSIS_038);
        }
        if (!llmBudget.available()) {
            throw new BusinessException(ErrorCode.LLM_001);
        }
        List<FlowUnitStep> picked = new ArrayList<>();
        for (FlowUnitMapper.CustomFile f : files) {
            picked.add(
                    new FlowUnitStep(
                            picked.size() + 1,
                            f.layer(),
                            f.id(),
                            f.path(),
                            null,
                            null,
                            null,
                            null,
                            null,
                            true,
                            null));
        }
        String path = target.modulePath() != null ? target.modulePath() : files.get(0).path();
        NewFlowUnit unit =
                NewFlowUnit.pendingCustom(
                        analysisId,
                        mapper.nextCustomNo(analysisId),
                        FlowUnitGenerator.clip(path, FlowUnitCustomRequest.MODULE_PATH_MAX),
                        PENDING_TITLE,
                        FlowUnitJson.write(picked),
                        userId,
                        now);
        mapper.insertUnit(unit);
        events.publishEvent(
                new FlowUnitCustomRequestedEvent(analysisId, unit.getId(), analysis.getLevel()));
        return new FlowUnitCustomResponse(unit.getId(), unit.getStatus());
    }

    /** 고른 대상: 파일 ID(중복 없이 요청 순서) 또는 모듈 경로(끝 / 없이). */
    record Target(List<Long> fileIds, String modulePath) {}

    static Target target(FlowUnitCustomRequest request) {
        List<Long> ids = request == null ? null : request.fileIds();
        String module = request == null ? null : request.modulePath();
        String modulePath = module == null ? null : stripSlash(module.strip());
        boolean hasModule = modulePath != null && !modulePath.isEmpty();
        if (ids != null && !ids.isEmpty() && hasModule) {
            throw invalid("fileIds", "파일과 모듈 중 하나만 골라 주세요.");
        }
        if (hasModule) {
            if (modulePath.length() > FlowUnitCustomRequest.MODULE_PATH_MAX) {
                throw invalid(
                        "modulePath",
                        "모듈 경로는 " + FlowUnitCustomRequest.MODULE_PATH_MAX + "자까지 쓸 수 있어요.");
            }
            return new Target(null, modulePath);
        }
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)) {
            throw invalid("fileIds", "파일을 1~" + MAX_FILES + "개 골라 주세요.");
        }
        List<Long> distinct = new ArrayList<>(new LinkedHashSet<>(ids));
        if (distinct.size() > MAX_FILES) {
            throw invalid("fileIds", "파일은 " + MAX_FILES + "개까지 고를 수 있어요.");
        }
        return new Target(distinct, null);
    }

    private List<FlowUnitMapper.CustomFile> files(long analysisId, Target target) {
        List<Long> ids = target.fileIds();
        if (target.modulePath() != null) {
            ids =
                    mapper.findModuleFileIds(
                            analysisId, target.modulePath(), target.modulePath() + "/", MAX_FILES);
            if (ids.isEmpty()) {
                throw invalid("modulePath", "그 경로 아래에 고를 파일이 없어요.");
            }
        }
        Map<Long, FlowUnitMapper.CustomFile> byId = new HashMap<>();
        mapper.findCustomFiles(analysisId, ids).forEach(f -> byId.put(f.id(), f));
        if (byId.size() != ids.size()) {
            throw new BusinessException(ErrorCode.ANALYSIS_001);
        }
        return ids.stream().map(byId::get).toList();
    }

    private static String stripSlash(String path) {
        String p = path;
        while (p.endsWith("/")) {
            p = p.substring(0, p.length() - 1);
        }
        return p;
    }

    private static BusinessException invalid(String field, String message) {
        return new BusinessException(ErrorCode.COMMON_400, Map.of(field, message));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
