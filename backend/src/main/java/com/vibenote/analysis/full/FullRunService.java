package com.vibenote.analysis.full;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.full.dto.AnalysisMapResponse;
import com.vibenote.analysis.full.dto.FileDigestResponse;
import com.vibenote.analysis.full.dto.FullRunResponse;
import com.vibenote.analysis.full.dto.RoutesResponse;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmBudget;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;

/** 전체 파일 해설 조회·다시 채우기와 지도 (AX-1 AC2·AC4·AC5·AC6·AC18·AC21). */
@Service
public class FullRunService {

    static final String STUCK = "STUCK";
    static final String INTERRUPTED = "INTERRUPTED";

    private final FullRunMapper mapper;
    private final AnalysisService analysisService;
    private final FullRunLauncher launcher;
    private final LlmBudget budget;
    private final Clock clock;

    FullRunService(
            FullRunMapper mapper,
            AnalysisService analysisService,
            FullRunLauncher launcher,
            LlmBudget budget,
            Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.launcher = launcher;
        this.budget = budget;
        this.clock = clock;
    }

    static String initialPhases() {
        return FullRunJson.write(
                Arrays.stream(FullRunPhase.values()).map(PhaseProgress::pending).toList());
    }

    /**
     * 다시 채우기의 단계 JSON: 모두 PENDING이되, 앞 실행의 FLOWS가 DONE이면 그 진행을 그대로 둔다. FLOWS가 다시 돌면 흐름 행을 지우고 새로
     * 만들어 FLOW 문항·풀이·면접 답·읽음이 CASCADE로 사라지기 때문이다 (UX-8a AC4 "경로를 다시 만들어도 단원은 그대로", spec 4절). 흐름만 다시
     * 만들기는 {@link #restartFlows}(PARTIAL·없음일 때만)다.
     */
    String restartPhases(long analysisId) {
        Optional<PhaseProgress> doneFlows =
                mapper.findRun(analysisId).map(FullRunRow::phases).map(FullRunJson::phases).stream()
                        .flatMap(List::stream)
                        .filter(p -> FullRunPhase.FLOWS.name().equals(p.phase()))
                        .filter(p -> "DONE".equals(p.status()))
                        .findFirst();
        return FullRunJson.write(
                Arrays.stream(FullRunPhase.values())
                        .map(
                                p ->
                                        p == FullRunPhase.FLOWS && doneFlows.isPresent()
                                                ? doneFlows.get()
                                                : PhaseProgress.pending(p))
                        .toList());
    }

    /** AC4: 볼 수 있으면 누구나. 토큰 수는 주인에게만. */
    public FullRunResponse get(AnalysisViewer viewer, long analysisId) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        return response(analysisId, viewer.isOwnerOf(analysis.getUserId()));
    }

    /** 분석 하나를 실행할 수 있는 횟수 (처음 실행·흐름 다시 만들기 포함). 한 회원이 서비스 전체 하루 토큰을 다 쓰지 못하게 한다 (자체 점검). */
    static final int MAX_ATTEMPTS = 10;

    /**
     * 주인이 끈 분석을 켜거나 PARTIAL·FAILED에서 빠진 것만 다시 채운다 (AC5). 이미 요약이 붙은 파일은 다시 보내지 않는다. 빠진 것 없이 끝났으면
     * ANALYSIS_039, {@value #MAX_ATTEMPTS}번을 다 썼으면 ANALYSIS_040.
     */
    public FullRunResponse restart(long userId, long analysisId) {
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_033);
        }
        if (!budget.available()) {
            throw new BusinessException(ErrorCode.LLM_001);
        }
        mapper.findRun(analysisId)
                .ifPresent(
                        run -> {
                            if (FullRunStatus.DONE.name().equals(run.status())) {
                                throw new BusinessException(ErrorCode.ANALYSIS_039);
                            }
                            if (!FullRunStatus.valueOf(run.status()).inProgress()
                                    && run.attempts() >= MAX_ATTEMPTS) {
                                throw new BusinessException(ErrorCode.ANALYSIS_040);
                            }
                        });
        LocalDateTime now = LocalDateTime.now(clock);
        int attempt;
        if (mapper.insertRun(analysisId, initialPhases(), now) == 1) {
            attempt = 1;
        } else if (mapper.restartRun(analysisId, restartPhases(analysisId), now) == 1) {
            attempt = mapper.findRun(analysisId).map(FullRunRow::attempts).orElseThrow();
        } else {
            throw new BusinessException(ErrorCode.ANALYSIS_034);
        }
        launcher.submit(analysisId, attempt);
        return response(analysisId, true);
    }

    /**
     * 실행 상태와 단계별 상태 (UX-8a 흐름 단원 목록·만들기). 실행 행이 없으면 empty.
     *
     * @param phases 단계 이름 → 상태 (PENDING·RUNNING·DONE·PARTIAL·SKIPPED)
     */
    public record Snapshot(String status, Map<String, String> phases) {

        /** 단계 상태. 실행이 끝났는데 RUNNING으로 남은 단계는 끊긴 것이라 돌지 않은 것(PENDING)으로 본다. */
        public String phase(FullRunPhase phase) {
            String value = phases.getOrDefault(phase.name(), "PENDING");
            return "RUNNING".equals(value) && !inProgress() ? "PENDING" : value;
        }

        public boolean inProgress() {
            return FullRunStatus.valueOf(status).inProgress();
        }
    }

    /** 선별 파일 ID (비주인에게 보일 흐름·경로를 거를 때, AX-1 AC21·UX-8a AC11). */
    public Set<Long> selectedFileIds(long analysisId) {
        Set<Long> selected = new HashSet<>();
        mapper.findMapFiles(analysisId).stream()
                .filter(MapFileRow::selected)
                .forEach(f -> selected.add(f.id()));
        return selected;
    }

    public Optional<Snapshot> snapshot(long analysisId) {
        return mapper.findRun(analysisId)
                .map(
                        r -> {
                            Map<String, String> phases = new HashMap<>();
                            FullRunJson.phases(r.phases())
                                    .forEach(p -> phases.put(p.phase(), p.status()));
                            return new Snapshot(r.status(), phases);
                        });
    }

    /**
     * 흐름 단원만 다시 만든다 (UX-8a AC10). 호출자가 주인·DONE·ROUTE 끝남을 확인한 뒤 부른다. 실행이 진행 중이면 ANALYSIS_034,
     * {@value #MAX_ATTEMPTS}번을 다 썼으면 ANALYSIS_040, 서비스 전체 한도면 LLM_001.
     */
    public void restartFlows(long analysisId) {
        if (!budget.available()) {
            throw new BusinessException(ErrorCode.LLM_001);
        }
        FullRunRow row =
                mapper.findRun(analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_036));
        if (!FullRunStatus.valueOf(row.status()).inProgress() && row.attempts() >= MAX_ATTEMPTS) {
            throw new BusinessException(ErrorCode.ANALYSIS_040);
        }
        List<PhaseProgress> phases = new ArrayList<>();
        boolean seen = false;
        for (PhaseProgress p : FullRunJson.phases(row.phases())) {
            if (p.phase().equals(FullRunPhase.FLOWS.name())) {
                phases.add(PhaseProgress.pending(FullRunPhase.FLOWS));
                seen = true;
            } else {
                phases.add(p);
            }
        }
        if (!seen) {
            phases.add(PhaseProgress.pending(FullRunPhase.FLOWS));
        }
        if (mapper.restartFlows(analysisId, FullRunJson.write(phases), LocalDateTime.now(clock))
                != 1) {
            throw new BusinessException(ErrorCode.ANALYSIS_034);
        }
        launcher.submitFlows(
                analysisId, mapper.findRun(analysisId).map(FullRunRow::attempts).orElseThrow());
    }

    private FullRunResponse response(long analysisId, boolean owner) {
        return mapper.findRun(analysisId)
                .map(
                        r ->
                                new FullRunResponse(
                                        r.status(),
                                        r.phase(),
                                        FullRunJson.phases(r.phases()),
                                        owner ? r.tokensUsed() : null,
                                        r.errorCode(),
                                        r.startedAt(),
                                        r.updatedAt()))
                .orElseGet(
                        () ->
                                new FullRunResponse(
                                        FullRunStatus.OFF.name(),
                                        null,
                                        List.of(),
                                        null,
                                        null,
                                        null,
                                        null));
    }

    /** AC6 watchdog: before 이후 갱신이 없는 진행 중 실행을 FAILED·STUCK으로. */
    public int failInterrupted(LocalDateTime before) {
        return mapper.failStuck(STUCK, before, LocalDateTime.now(clock));
    }

    /** 재기동 복구: 진행 중이던 실행은 모두 FAILED·INTERRUPTED (주인이 POST로 다시 채운다). */
    public int failInterrupted() {
        return mapper.failStuck(INTERRUPTED, null, LocalDateTime.now(clock));
    }

    // ── 지도 (AC18·AC21) ──

    public AnalysisMapResponse map(AnalysisViewer viewer, long analysisId) {
        return map(viewer, analysisId, false);
    }

    /** 주인이면 기준 분석(AC32)과 원문 해시를 비교해 파일·모듈 변화와 지워진 파일(AC33)을 붙인다. changedOnly면 바뀐 파일과 그 모듈·층만 준다. */
    public AnalysisMapResponse map(AnalysisViewer viewer, long analysisId, boolean changedOnly) {
        return map(viewer, analysisId, changedOnly, null);
    }

    /**
     * baseId(예전 바뀐 부분 주소의 기준, AC42)가 고를 수 있는 이전 분석이면 그것과 비교하고, 아니면 기본 기준(AC32)을 쓴다. 주인이 아니면 무시한다.
     */
    public AnalysisMapResponse map(
            AnalysisViewer viewer, long analysisId, boolean changedOnly, Long baseId) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        boolean owner = viewer.isOwnerOf(analysis.getUserId());
        List<MapFileRow> rows = mapper.findMapFiles(analysisId);
        Map<Long, MapFileRow> byId = new HashMap<>();
        rows.forEach(r -> byId.put(r.id(), r));
        List<ModuleGrouper.Module> modules =
                ModuleGrouper.group(rows.stream().map(MapFileRow::asFile).toList());
        Map<String, ModuleRow> saved = new HashMap<>();
        mapper.findModules(analysisId).forEach(m -> saved.put(m.moduleKey(), m));

        MapBase base =
                !owner
                        ? null
                        : (baseId == null
                                        ? java.util.Optional.<MapBase>empty()
                                        : mapper.findChosenMapBase(analysisId, baseId))
                                .or(() -> mapper.findMapBase(analysisId))
                                .orElse(null);
        List<MapFileRow> baseRows =
                base == null ? List.of() : mapper.findMapFiles(base.analysisId());
        Map<String, String> baseHashes = new HashMap<>();
        baseRows.forEach(r -> baseHashes.put(r.path(), r.contentHash()));

        Map<LayerGroup, List<AnalysisMapResponse.Module>> layers = new EnumMap<>(LayerGroup.class);
        for (ModuleGrouper.Module m : modules) {
            List<AnalysisMapResponse.File> files = new ArrayList<>();
            int changed = 0;
            int added = 0;
            for (FullRunFile f : m.files()) {
                MapFileRow r = byId.get(f.id());
                if (!owner && !r.selected()) {
                    continue;
                }
                String change = base == null ? null : change(r, baseHashes);
                if (change != null) {
                    changed++;
                    added += "ADDED".equals(change) ? 1 : 0;
                }
                if (!changedOnly || change != null) {
                    files.add(file(r, change));
                }
            }
            if (files.isEmpty()) {
                continue;
            }
            String moduleChange =
                    changed == 0 ? null : added == m.files().size() ? "ADDED" : "MODIFIED";
            ModuleRow s = saved.get(m.key());
            layers.computeIfAbsent(m.group(), g -> new ArrayList<>())
                    .add(
                            new AnalysisMapResponse.Module(
                                    m.key(),
                                    s == null ? null : s.name(),
                                    s == null ? null : s.summary(),
                                    s == null || s.grounded(),
                                    files.size(),
                                    moduleChange,
                                    files));
        }
        List<AnalysisMapResponse.Layer> out = new ArrayList<>();
        layers.forEach(
                (g, ms) -> {
                    ModuleRow s = saved.get(ModuleRow.layerKey(g));
                    out.add(
                            new AnalysisMapResponse.Layer(
                                    g.name(),
                                    g.label(),
                                    s == null ? null : s.summary(),
                                    s == null || s.grounded(),
                                    ms.stream()
                                            .mapToInt(AnalysisMapResponse.Module::fileCount)
                                            .sum(),
                                    ms));
                });
        String status =
                mapper.findRun(analysisId).map(FullRunRow::status).orElse(FullRunStatus.OFF.name());
        return new AnalysisMapResponse(
                status,
                base == null
                        ? null
                        : new AnalysisMapResponse.Base(base.analysisId(), base.versionNumber()),
                out,
                deletedFiles(rows, baseRows));
    }

    private static String change(MapFileRow r, Map<String, String> baseHashes) {
        String before = baseHashes.get(r.path());
        if (before == null) {
            return "ADDED";
        }
        return before.equals(r.contentHash()) ? null : "MODIFIED";
    }

    /** AC33: 기준 분석에만 있는 경로. 모듈 키는 기준 분석의 파일로 묶은 것이다. */
    private static List<AnalysisMapResponse.DeletedFile> deletedFiles(
            List<MapFileRow> rows, List<MapFileRow> baseRows) {
        if (baseRows.isEmpty()) {
            return List.of();
        }
        Set<String> paths = new HashSet<>();
        rows.forEach(r -> paths.add(r.path()));
        List<AnalysisMapResponse.DeletedFile> out = new ArrayList<>();
        for (ModuleGrouper.Module m :
                ModuleGrouper.group(baseRows.stream().map(MapFileRow::asFile).toList())) {
            for (FullRunFile f : m.files()) {
                if (!paths.contains(f.path())) {
                    out.add(new AnalysisMapResponse.DeletedFile(f.path(), m.key()));
                }
            }
        }
        out.sort(Comparator.comparing(AnalysisMapResponse.DeletedFile::path));
        return out;
    }

    private static AnalysisMapResponse.File file(MapFileRow r, String change) {
        String name = r.path().substring(r.path().lastIndexOf('/') + 1);
        boolean explained = r.selected() && r.role() != null;
        String role = explained ? r.role() : r.digestRole();
        String source = explained ? "EXPLANATION" : r.digestKind() != null ? "DIGEST" : null;
        return new AnalysisMapResponse.File(
                r.id(),
                r.path(),
                name,
                r.layer(),
                r.digestKind() != null ? r.digestKind() : FileKind.of(r.layer()).name(),
                r.selected(),
                role,
                source,
                FullRunJson.strings(r.digestTags()),
                explained || r.digestGrounded() == null || r.digestGrounded(),
                change);
    }

    // ── 파일 간단 해설 (AC8) ──

    /** 주인, 또는 선별 파일이면 볼 수 있는 사람. 파일이 없거나 요약이 아직 없으면 ANALYSIS_001. */
    public FileDigestResponse digest(AnalysisViewer viewer, long analysisId, long fileId) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        MapFileRow file =
                mapper.findMapFile(analysisId, fileId)
                        .filter(f -> f.selected() || viewer.isOwnerOf(analysis.getUserId()))
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_001));
        DigestRow d =
                mapper.findFileDigest(file.id())
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_001));
        DigestExtra extra = FullRunJson.extra(d.extra());
        boolean owner = viewer.isOwnerOf(analysis.getUserId());
        List<FileDigestResponse.TestedBy> testedBy =
                mapper.findTestedBy(analysisId, file.path()).stream()
                        .filter(t -> owner || t.selected())
                        .map(
                                t ->
                                        new FileDigestResponse.TestedBy(
                                                t.fileId(), t.path(), t.verifies()))
                        .toList();
        FileDigestResponse.Previous previous = owner ? previous(analysisId, file) : null;
        return new FileDigestResponse(
                file.id(),
                d.kind(),
                d.role(),
                d.summary(),
                FullRunJson.strings(d.tags()),
                FullRunJson.strings(d.symbols()),
                FullRunJson.evidence(d.evidence()),
                d.grounded(),
                extra.verifies(),
                targets(analysisId, extra.targets(), owner),
                extra.schemaChange(),
                testedBy,
                previous);
    }

    /** 테스트가 겨냥한 파일 경로. 주인이 아니면 선별 파일 경로만 보인다 (선별 밖 경로가 새지 않게, PR 리뷰). */
    private List<String> targets(long analysisId, List<String> targets, boolean owner) {
        if (targets == null || targets.isEmpty()) {
            return List.of();
        }
        if (owner) {
            return targets;
        }
        java.util.Set<String> selected =
                mapper.findMapFiles(analysisId).stream()
                        .filter(MapFileRow::selected)
                        .map(MapFileRow::path)
                        .collect(java.util.stream.Collectors.toSet());
        return targets.stream().filter(selected::contains).toList();
    }

    /** AC32: 기준 분석의 같은 경로 파일 원문이 달랐으면 그 원문의 요약 (캐시에서, LLM 호출 없음). */
    private FileDigestResponse.Previous previous(long analysisId, MapFileRow file) {
        return mapper.findMapBase(analysisId)
                .flatMap(
                        b ->
                                mapper.findPreviousSummary(
                                                b.analysisId(), file.path(), file.contentHash())
                                        .map(
                                                summary ->
                                                        new FileDigestResponse.Previous(
                                                                summary, b.analysisId())))
                .orElse(null);
    }

    // ── 요청 경로 (AC24) ──

    /** 볼 수 있으면 누구나. 주인이 아니면 단계 파일이 모두 선별 파일인 경로만 준다. */
    public RoutesResponse routes(AnalysisViewer viewer, long analysisId) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        boolean owner = viewer.isOwnerOf(analysis.getUserId());
        Optional<FullRunRow> run = mapper.findRun(analysisId);
        String status =
                run.map(
                                r -> {
                                    String phase =
                                            FullRunJson.phases(r.phases()).stream()
                                                    .filter(
                                                            p ->
                                                                    p.phase()
                                                                            .equals(
                                                                                    FullRunPhase
                                                                                            .ROUTE
                                                                                            .name()))
                                                    .map(PhaseProgress::status)
                                                    .findFirst()
                                                    .orElse("PENDING");
                                    boolean ended =
                                            !r.status().equals(FullRunStatus.PENDING.name())
                                                    && !r.status()
                                                            .equals(FullRunStatus.RUNNING.name());
                                    // 실행이 끝났는데 이 단계가 못 끝났으면 실행 상태(FAILED·PARTIAL)를 준다
                                    return ended
                                                    && (phase.equals("PENDING")
                                                            || phase.equals("RUNNING"))
                                            ? r.status()
                                            : phase;
                                })
                        .orElse(FullRunStatus.OFF.name());
        Set<Long> selected = new HashSet<>();
        if (!owner) {
            mapper.findMapFiles(analysisId).stream()
                    .filter(MapFileRow::selected)
                    .forEach(f -> selected.add(f.id()));
        }
        List<RoutesResponse.Route> routes = new ArrayList<>();
        for (RouteRow r : mapper.findRoutes(analysisId)) {
            List<RouteStep> steps = FullRunJson.routeSteps(r.steps());
            if (!owner) {
                steps = RouteStep.withoutHiddenTail(steps, selected);
            }
            if (steps.isEmpty()
                    || (!owner && !steps.stream().allMatch(s -> selected.contains(s.fileId())))) {
                continue;
            }
            routes.add(new RoutesResponse.Route(r.method(), r.path(), r.grounded(), steps));
        }
        return new RoutesResponse(status, routes);
    }
}
