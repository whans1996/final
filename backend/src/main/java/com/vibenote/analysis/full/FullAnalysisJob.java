package com.vibenote.analysis.full;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.concept.ExpandedLink;
import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ApiDetector;
import com.vibenote.analysis.explain.ExplainProperties;
import com.vibenote.analysis.explain.FileExplainer;
import com.vibenote.analysis.explain.FileExplanation;
import com.vibenote.analysis.flow.unit.FlowUnitGenerator;
import com.vibenote.analysis.flow.unit.FlowUnitPicker;
import com.vibenote.analysis.flow.unit.FlowUnitProperties;
import com.vibenote.analysis.flow.unit.FlowUnitSaver;
import com.vibenote.analysis.pipeline.Layer;
import com.vibenote.analysis.qa.FullEmbedder;
import com.vibenote.analysis.structure.AnalysisStructureResponse;
import com.vibenote.analysis.structure.StructureAnalyzer;
import com.vibenote.analysis.structure.StructureProperties;
import com.vibenote.analysis.structure.http.ContextPathReader;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptDraftService;
import com.vibenote.llm.LlmBudget;
import com.vibenote.llm.LlmModelNames;
import com.vibenote.llm.LlmStage;
import com.vibenote.quiz.GeneratedQuestion;
import com.vibenote.quiz.QuizDifficulty;
import com.vibenote.quiz.QuizGenerator;
import com.vibenote.quiz.QuizSaveService;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 전체 파일 해설 작업 한 번 (AX-1 AC3~AC17, AC22~AC25, UX-8a AC1·AC19). 분석이 DONE이 된 뒤 실행기에서 돈다: DIGEST(모든 코드
 * 파일 요약) → MODULE(모듈·층 요약) → ROUTE(요청 경로) → FLOWS(흐름 단원) → EXPAND(개념·퀴즈 보강) → EMBED(저장소 전체 임베딩, 쓸 수
 * 없으면 SKIPPED) → EXPLAIN(선별 밖 파일 자세한 해설, 상한까지). 주인이 흐름만 다시 만들면 FLOWS만 돈다 ({@link #runFlows}).
 *
 * <p>LLM은 트랜잭션 밖에서 부르고 결과만 짧은 트랜잭션으로 저장한다. 저장·진행률 갱신은 시작 때 읽은 실행 번호로만 한다 (watchdog·다시 채우기 뒤 늦게 끝난
 * 작업이 덮어쓰지 않게). 묶음 하나가 실패하면 그 묶음만 failed로 세고 계속하며(AC5), 하루 토큰 예산이 다 되면 멈추고 PARTIAL·LLM_BUDGET이다
 * (AC17).
 */
@Component
public class FullAnalysisJob {

    static final String LLM_BUDGET = "LLM_BUDGET";

    private static final Logger log = LoggerFactory.getLogger(FullAnalysisJob.class);

    private final FullRunMapper mapper;
    private final AnalysisService analysisService;
    private final DigestGenerator digestGenerator;
    private final ModuleSummarizer moduleSummarizer;
    private final RouteNarrator routeNarrator;
    private final ConceptExpander conceptExpander;
    private final AnalysisConceptService analysisConceptService;
    private final ConceptDraftService conceptDraftService;
    private final QuizGenerator quizGenerator;
    private final QuizSaveService quizSaveService;
    private final FullEmbedder fullEmbedder;
    private final StructureAnalyzer structureAnalyzer;
    private final FlowUnitGenerator flowUnitGenerator;
    private final FlowUnitSaver flowUnitSaver;
    private final FlowUnitProperties flowUnitProperties;
    private final FileExplainer fileExplainer;
    private final ExplainProperties explainProperties;
    private final FullRunProperties properties;
    private final LlmBudget budget;
    private final LlmModelNames modelNames;
    private final TransactionTemplate tx;
    private final Clock clock;

    FullAnalysisJob(
            FullRunMapper mapper,
            AnalysisService analysisService,
            DigestGenerator digestGenerator,
            ModuleSummarizer moduleSummarizer,
            RouteNarrator routeNarrator,
            ConceptExpander conceptExpander,
            AnalysisConceptService analysisConceptService,
            ConceptDraftService conceptDraftService,
            QuizGenerator quizGenerator,
            QuizSaveService quizSaveService,
            FullEmbedder fullEmbedder,
            StructureProperties structureProperties,
            FlowUnitGenerator flowUnitGenerator,
            FlowUnitSaver flowUnitSaver,
            FlowUnitProperties flowUnitProperties,
            FileExplainer fileExplainer,
            ExplainProperties explainProperties,
            FullRunProperties properties,
            LlmBudget budget,
            LlmModelNames modelNames,
            TransactionTemplate tx,
            Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.digestGenerator = digestGenerator;
        this.moduleSummarizer = moduleSummarizer;
        this.routeNarrator = routeNarrator;
        this.conceptExpander = conceptExpander;
        this.analysisConceptService = analysisConceptService;
        this.conceptDraftService = conceptDraftService;
        this.quizGenerator = quizGenerator;
        this.quizSaveService = quizSaveService;
        this.fullEmbedder = fullEmbedder;
        // 뒤에서 도는 작업이라 요청 때보다 시간 상한을 넉넉히 둔다. 간선은 자르지 않는다
        this.structureAnalyzer =
                new StructureAnalyzer(
                        Integer.MAX_VALUE,
                        structureProperties.maxUnresolved(),
                        structureProperties.maxWorkSteps(),
                        Duration.ofSeconds(30));
        this.flowUnitGenerator = flowUnitGenerator;
        this.flowUnitSaver = flowUnitSaver;
        this.flowUnitProperties = flowUnitProperties;
        this.fileExplainer = fileExplainer;
        this.explainProperties = explainProperties;
        this.properties = properties;
        this.budget = budget;
        this.modelNames = modelNames;
        this.tx = tx;
        this.clock = clock;
    }

    /** 단계 하나. 꺼져 있으면 SKIPPED로 적는다. */
    private record PhaseStep(FullRunPhase phase, boolean enabled, Runnable work) {}

    /** 실행 번호 {@code attempt}의 PENDING 실행을 돌린다. 이미 다른 실행이 잡았으면 아무것도 하지 않는다. */
    public void run(long analysisId, int attempt) {
        if (mapper.markRunning(analysisId, attempt, now()) != 1) {
            return;
        }
        Run run = new Run(analysisId, attempt, null);
        // 다시 채우기가 앞 실행의 끝난 FLOWS를 남겼으면 흐름 단원을 다시 만들지 않는다 (FullRunService#restartPhases).
        // 첫 진행 저장(DIGEST)보다 먼저 넣어야 중간에 멈춰도 실행 행의 FLOWS DONE이 PENDING으로 덮이지 않는다
        PhaseProgress keptFlows = doneFlows(analysisId);
        if (keptFlows != null) {
            run.put(keptFlows);
        }
        try {
            Analysis analysis = analysisService.findForPipeline(analysisId);
            List<FullRunFile> files = mapper.findFiles(analysisId);
            DigestGenerator.Context ctx = context(analysis, files);
            List<PhaseStep> steps =
                    List.of(
                            new PhaseStep(
                                    FullRunPhase.DIGEST,
                                    properties.digest(),
                                    () -> digest(run, ctx, files)),
                            new PhaseStep(
                                    FullRunPhase.MODULE,
                                    properties.module(),
                                    () -> module(run, ctx, files)),
                            new PhaseStep(
                                    FullRunPhase.ROUTE,
                                    properties.route(),
                                    () -> route(run, ctx, files)),
                            new PhaseStep(
                                    FullRunPhase.FLOWS,
                                    properties.flows(),
                                    () -> flows(run, ctx, analysis, files)),
                            new PhaseStep(
                                    FullRunPhase.EXPAND,
                                    properties.expand(),
                                    () -> expand(run, ctx, analysis, files)),
                            new PhaseStep(
                                    FullRunPhase.EMBED,
                                    properties.embed(),
                                    () -> embed(run, analysis)),
                            new PhaseStep(
                                    FullRunPhase.EXPLAIN,
                                    properties.explain().enabled(),
                                    () -> explain(run, analysis, files)));
            for (PhaseStep step : steps) {
                if (run.stopped.get()) {
                    // 분석 삭제·감시·다시 채우기가 이 실행을 끝냈다. 지운 코드를 LLM에 더 보내지 않는다
                    log.info("분석 {} 전체 실행 {}이 이미 끝나 멈춤", analysisId, attempt);
                    return;
                }
                if (run.budgetOut.get()) {
                    break;
                }
                if (step.phase() == FullRunPhase.FLOWS && keptFlows != null) {
                    continue; // 앞 실행이 끝낸 흐름 단원은 그대로 둔다 (위에서 넣은 진행)
                }
                if (step.enabled()) {
                    step.work().run();
                } else {
                    run.set(step.phase(), "SKIPPED", 0, 0, 0);
                }
            }
            String status;
            String errorCode = null;
            if (run.budgetOut.get()) {
                status = FullRunStatus.PARTIAL.name();
                errorCode = LLM_BUDGET;
            } else {
                status =
                        run.failedTotal() == 0
                                ? FullRunStatus.DONE.name()
                                : FullRunStatus.PARTIAL.name();
            }
            mapper.finish(analysisId, attempt, status, errorCode, run.json(), now());
        } catch (RuntimeException e) {
            if (run.budgetOut.get()) {
                // 예산 소진이 어느 단계에서 예외로 올라와도 일반 실패가 아니라 PARTIAL·LLM_BUDGET이다 (AC17, Codex 리뷰)
                run.haltRunning();
                mapper.finish(
                        analysisId,
                        attempt,
                        FullRunStatus.PARTIAL.name(),
                        LLM_BUDGET,
                        run.json(),
                        now());
                return;
            }
            log.warn("분석 {} 전체 파일 해설 실패", analysisId, e);
            mapper.finish(
                    analysisId,
                    attempt,
                    FullRunStatus.FAILED.name(),
                    "FULL_RUN_500",
                    run.json(),
                    now());
        }
    }

    /**
     * 주인이 흐름 단원만 다시 만든다 (UX-8a AC10). 실행 행은 FLOWS만 PENDING으로 돌린 것이고 다른 단계 진행은 그대로 둔다. 끝나면 남은 단계 중
     * 끝나지 않은 것이 있으면 PARTIAL이다.
     */
    public void runFlows(long analysisId, int attempt) {
        if (mapper.markRunning(analysisId, attempt, now()) != 1) {
            return;
        }
        Run run =
                new Run(
                        analysisId,
                        attempt,
                        mapper.findRun(analysisId).map(FullRunRow::phases).orElse(null));
        try {
            Analysis analysis = analysisService.findForPipeline(analysisId);
            List<FullRunFile> files = mapper.findFiles(analysisId);
            flows(run, context(analysis, files), analysis, files);
            String status =
                    !run.budgetOut.get() && run.failedTotal() == 0 && run.allEnded()
                            ? FullRunStatus.DONE.name()
                            : FullRunStatus.PARTIAL.name();
            mapper.finish(
                    analysisId,
                    attempt,
                    status,
                    run.budgetOut.get() ? LLM_BUDGET : null,
                    run.json(),
                    now());
        } catch (RuntimeException e) {
            run.haltRunning();
            if (run.budgetOut.get()) {
                mapper.finish(
                        analysisId,
                        attempt,
                        FullRunStatus.PARTIAL.name(),
                        LLM_BUDGET,
                        run.json(),
                        now());
                return;
            }
            log.warn("분석 {} 흐름 단원 다시 만들기 실패", analysisId, e);
            mapper.finish(
                    analysisId,
                    attempt,
                    FullRunStatus.FAILED.name(),
                    "FULL_RUN_500",
                    run.json(),
                    now());
        }
    }

    private DigestGenerator.Context context(Analysis analysis, List<FullRunFile> files) {
        Set<String> known = new LinkedHashSet<>();
        Set<String> paths = new LinkedHashSet<>();
        for (FullRunFile f : files) {
            paths.add(f.path());
            String name = f.path().substring(f.path().lastIndexOf('/') + 1);
            int dot = name.indexOf('.');
            known.add(dot > 0 ? name.substring(0, dot) : name);
        }
        return new DigestGenerator.Context(
                analysis.getId(),
                analysis.getUserId(),
                analysis.getProjectName(),
                analysis.getStackSummary(),
                known,
                paths);
    }

    // ── DIGEST (AC8~AC12, AC15, AC16) ──

    private void digest(Run run, DigestGenerator.Context ctx, List<FullRunFile> files) {
        List<FullRunFile> todo = files.stream().filter(f -> f.digestHash() == null).toList();
        int total = files.size();
        int already = total - todo.size();
        AtomicInteger done = new AtomicInteger(already);
        AtomicInteger failed = new AtomicInteger();
        run.set(FullRunPhase.DIGEST, "RUNNING", done.get(), total, 0);
        run.progress(FullRunPhase.DIGEST, 0);

        // AC15: 같은 (내용 해시, 프롬프트 버전, 모델) 요약은 다시 만들지 않는다
        String model = modelNames.modelFor(LlmStage.DIGEST);
        Map<String, DigestRow> cached = new HashMap<>();
        List<String> hashes = todo.stream().map(FullRunFile::contentHash).distinct().toList();
        for (int i = 0; i < hashes.size(); i += 500) {
            mapper.findDigests(
                            hashes.subList(i, Math.min(hashes.size(), i + 500)),
                            DigestPrompts.PROMPT_VERSION,
                            model)
                    .forEach(d -> cached.put(d.contentHash(), d));
        }
        List<DigestTarget> targets = new ArrayList<>();
        for (FullRunFile f : todo) {
            DigestRow hit = cached.get(f.contentHash());
            if (hit != null) {
                mapper.attachDigest(f.id(), hit.contentHash(), hit.promptVersion(), hit.model());
                done.incrementAndGet();
            } else {
                targets.add(f.target());
            }
        }
        run.set(FullRunPhase.DIGEST, "RUNNING", done.get(), total, 0);
        run.progress(FullRunPhase.DIGEST, 0);

        int size = Math.max(1, properties.batchSize());
        List<List<DigestTarget>> batches = new ArrayList<>();
        for (int i = 0; i < targets.size(); i += size) {
            batches.add(targets.subList(i, Math.min(targets.size(), i + size)));
        }
        // 묶음을 한꺼번에 띄우면 모두 시작 때 멈춤 검사를 통과한 뒤 호출 문 앞에서 기다린다. 동시 호출 수만큼만 돌려 멈춤(분석 삭제·예산)을
        // 실제로 부르기 직전에 다시 보게 한다 (PR 리뷰)
        Semaphore running = new Semaphore(Math.max(1, properties.concurrency()), true);
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new ArrayList<>();
            for (List<DigestTarget> batch : batches) {
                futures.add(
                        pool.submit(
                                () -> {
                                    running.acquireUninterruptibly();
                                    try {
                                        digestBatch(run, ctx, batch, done, failed, total);
                                    } finally {
                                        running.release();
                                    }
                                }));
            }
            for (Future<?> f : futures) {
                try {
                    f.get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("전체 실행 중단", e);
                } catch (java.util.concurrent.ExecutionException e) {
                    log.warn("분석 {} 요약 묶음 예외", run.analysisId, e.getCause());
                }
            }
        }
        run.set(
                FullRunPhase.DIGEST,
                phaseStatus(run, failed.get()),
                done.get(),
                total,
                failed.get());
        run.progress(FullRunPhase.DIGEST, 0);
    }

    private void digestBatch(
            Run run,
            DigestGenerator.Context ctx,
            List<DigestTarget> batch,
            AtomicInteger done,
            AtomicInteger failed,
            int total) {
        if (run.budgetOut.get() || run.stopped.get()) {
            failed.addAndGet(batch.size());
            return;
        }
        DigestGenerator.Result result;
        try {
            result = digestGenerator.generate(ctx, batch);
        } catch (RuntimeException e) {
            budgetCheck(run, e);
            failed.addAndGet(batch.size());
            run.set(FullRunPhase.DIGEST, "RUNNING", done.get(), total, failed.get());
            run.progress(FullRunPhase.DIGEST, 0);
            return;
        }
        if (result.retryError() != null) {
            // 재시도에서 예산이 다 됐으면 받은 초안은 저장하고 실행은 PARTIAL·LLM_BUDGET으로 멈춘다 (AC17, Codex 리뷰)
            budgetCheck(run, result.retryError());
        }
        LocalDateTime now = now();
        String requested = modelNames.modelFor(LlmStage.DIGEST);
        tx.executeWithoutResult(
                s -> {
                    if (!run.holdIfActive()) {
                        return;
                    }
                    for (DigestTarget t : batch) {
                        FileDigest found = result.digests().get(t.fileId());
                        if (found == null) {
                            continue;
                        }
                        // AC15: 응답 모델 이름(날짜 붙음)이 아니라 조회에 쓰는 요청 모델 이름으로 저장한다
                        FileDigest d =
                                found.withModel(LlmModelNames.cacheModel(requested, found.model()));
                        mapper.insertDigest(row(d), now);
                        mapper.attachDigest(
                                t.fileId(), d.contentHash(), d.promptVersion(), d.model());
                    }
                });
        done.addAndGet(result.digests().size());
        failed.addAndGet(batch.size() - result.digests().size());
        run.set(FullRunPhase.DIGEST, "RUNNING", done.get(), total, failed.get());
        run.progress(FullRunPhase.DIGEST, result.tokens());
    }

    static DigestRow row(FileDigest d) {
        return new DigestRow(
                d.contentHash(),
                d.promptVersion(),
                d.model(),
                d.kind().name(),
                d.role(),
                d.summary(),
                FullRunJson.write(d.tags()),
                FullRunJson.write(d.symbols()),
                FullRunJson.write(d.evidence()),
                FullRunJson.write(d.extra()),
                d.grounded(),
                d.inputTokens(),
                d.outputTokens());
    }

    // ── MODULE (AC13~AC15) ──

    private void module(Run run, DigestGenerator.Context ctx, List<FullRunFile> files) {
        List<ModuleGrouper.Module> modules = ModuleGrouper.group(files);
        Map<Long, DigestBrief> briefs = new HashMap<>();
        mapper.findBriefs(run.analysisId).forEach(b -> briefs.put(b.fileId(), b));
        Map<LayerGroup, List<ModuleGrouper.Module>> byGroup =
                new java.util.EnumMap<>(LayerGroup.class);
        modules.forEach(m -> byGroup.computeIfAbsent(m.group(), g -> new ArrayList<>()).add(m));
        // 모듈 요약과 층 요약을 함께 센다: 층 요약이 빠져도 PARTIAL이 되어 다시 채우기로 복구한다 (AC13, Codex 리뷰)
        int total = modules.size() + byGroup.size();
        run.set(FullRunPhase.MODULE, "RUNNING", 0, total, 0);
        run.progress(FullRunPhase.MODULE, 0);
        List<ModuleRow> rows = new ArrayList<>();
        Map<String, List<ModuleRow>> existing =
                mapper.findModules(run.analysisId).stream()
                        .collect(java.util.stream.Collectors.groupingBy(ModuleRow::layerGroup));
        int done = 0;
        int failed = 0;
        for (Map.Entry<LayerGroup, List<ModuleGrouper.Module>> e : byGroup.entrySet()) {
            if (run.budgetOut.get() || run.stopped.get()) {
                failed += e.getValue().size() + 1;
                // 이번에 못 만든 층은 앞 실행의 요약을 그대로 둔다 (아래에서 전부 지우고 다시 넣는다)
                rows.addAll(existing.getOrDefault(e.getKey().name(), List.of()));
                continue;
            }
            ModuleSummarizer.Result r =
                    moduleSummarizer.summarize(
                            ctx, e.getKey(), e.getValue(), briefs, ex -> budgetCheck(run, ex));
            rows.addAll(r.rows());
            failed += r.failed() + r.layerFailed();
            done += e.getValue().size() - r.failed() + 1 - r.layerFailed();
            run.set(FullRunPhase.MODULE, "RUNNING", done, total, failed);
            run.progress(FullRunPhase.MODULE, r.tokens());
        }
        tx.executeWithoutResult(
                s -> {
                    if (!run.holdIfActive()) {
                        return;
                    }
                    mapper.deleteModules(run.analysisId);
                    rows.forEach(mapper::insertModule);
                    for (ModuleGrouper.Module m : modules) {
                        mapper.attachModule(
                                m.files().stream().map(FullRunFile::id).toList(), m.key());
                    }
                });
        run.set(FullRunPhase.MODULE, phaseStatus(run, failed), done, total, failed);
        run.progress(FullRunPhase.MODULE, 0);
    }

    // ── ROUTE (AC22~AC25) ──

    private void route(Run run, DigestGenerator.Context ctx, List<FullRunFile> files) {
        List<AnalysisFile> all = files.stream().map(FullAnalysisJob::analysisFile).toList();
        ApiDetector.Detection detection =
                ApiDetector.scan(
                        all.stream()
                                .filter(f -> Layer.CONTROLLER.value().equals(f.getLayer()))
                                .toList());
        if (detection.apis().isEmpty()) {
            // AC25: 엔드포인트가 없는 저장소(FE만·라이브러리)는 건너뛴다
            tx.executeWithoutResult(s -> mapper.deleteRoutes(run.analysisId));
            run.set(FullRunPhase.ROUTE, "SKIPPED", 0, 0, 0);
            run.progress(FullRunPhase.ROUTE, 0);
            return;
        }
        AnalysisStructureResponse structure =
                structureAnalyzer.analyze(
                        all,
                        detection.edgeCandidates(),
                        ContextPathReader.read(
                                all.stream().filter(AnalysisFile::isSelected).toList()),
                        detection.incomplete(),
                        structureAnalyzer.newBudget());
        List<StaticRoute> routes = StaticRouteBuilder.build(all, structure, detection.apis());
        int total = routes.size();
        run.set(FullRunPhase.ROUTE, "RUNNING", 0, total, 0);
        run.progress(FullRunPhase.ROUTE, 0);
        Map<Long, FullRunFile> byId = new HashMap<>();
        files.forEach(f -> byId.put(f.id(), f));
        RouteNarrator.Result result =
                routeNarrator.narrate(
                        ctx,
                        routes,
                        byId,
                        () -> run.stopped.get(),
                        ex -> budgetCheck(run, ex),
                        (done, failed, tokens) -> {
                            run.set(FullRunPhase.ROUTE, "RUNNING", done, total, failed);
                            run.progress(FullRunPhase.ROUTE, tokens);
                        });
        LocalDateTime now = now();
        tx.executeWithoutResult(
                s -> {
                    if (!run.holdIfActive()) {
                        return;
                    }
                    mapper.deleteRoutes(run.analysisId);
                    for (RouteNarrator.Narrated n : result.routes()) {
                        mapper.insertRoute(
                                new RouteRow(
                                        0,
                                        run.analysisId,
                                        n.route().method(),
                                        n.route().path(),
                                        FullRunJson.write(n.route().steps()),
                                        n.route().grounded(),
                                        n.cacheKey()),
                                now);
                    }
                });
        run.set(
                FullRunPhase.ROUTE,
                phaseStatus(run, result.failed()),
                total - result.failed(),
                total,
                result.failed());
        run.progress(FullRunPhase.ROUTE, 0);
    }

    // ── FLOWS (UX-8a AC1~AC8·AC17) ──

    /** 실행 행에 저장된 FLOWS가 DONE이면 그 진행, 아니면 null. 첫 실행·다시 채우기 모두 실행 행은 이 실행이 쓴 단계 JSON이다. */
    private PhaseProgress doneFlows(long analysisId) {
        return mapper
                .findRun(analysisId)
                .map(FullRunRow::phases)
                .map(FullRunJson::phases)
                .orElse(List.of())
                .stream()
                .filter(p -> FullRunPhase.FLOWS.name().equals(p.phase()))
                .filter(p -> "DONE".equals(p.status()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 저장된 요청 경로에서 흐름 단원을 코드로 고르고(AC1~AC3) {@code flow_unit} 한 번으로 이름·문항·질문을 받아(AC4·AC5) 저장한다. 고를
     * 흐름이 없으면 이전 흐름을 지우고 total=0으로 건너뛴다 (AC3).
     */
    private void flows(
            Run run, DigestGenerator.Context ctx, Analysis analysis, List<FullRunFile> files) {
        List<StaticRoute> routes =
                mapper.findRoutes(run.analysisId).stream()
                        .map(
                                r ->
                                        new StaticRoute(
                                                r.method(),
                                                r.path(),
                                                FullRunJson.routeSteps(r.steps())))
                        .toList();
        List<StaticRoute> picked = FlowUnitPicker.pick(routes, flowUnitProperties.max());
        Map<Long, String> contents = new HashMap<>();
        // AC7과 같게 설정 파일은 값을 지운 본문 (예측 문항 코드·프롬프트)
        files.forEach(f -> contents.put(f.id(), ConfigValueStripper.strip(f.path(), f.content())));
        if (picked.isEmpty()) {
            tx.executeWithoutResult(
                    s -> {
                        if (run.holdIfActive()) {
                            flowUnitSaver.save(
                                    run.analysisId,
                                    new FlowUnitGenerator.Result(List.of(), false, 0, null),
                                    Map.of());
                        }
                    });
            run.set(FullRunPhase.FLOWS, "SKIPPED", 0, 0, 0);
            run.progress(FullRunPhase.FLOWS, 0);
            return;
        }
        int total = picked.size();
        run.set(FullRunPhase.FLOWS, "RUNNING", 0, total, 0);
        run.progress(FullRunPhase.FLOWS, 0);
        FlowUnitGenerator.Result result =
                flowUnitGenerator.generate(
                        new FlowUnitGenerator.Input(
                                run.analysisId,
                                analysis.getUserId(),
                                ctx.projectName(),
                                ctx.stack(),
                                analysis.getLevel(),
                                ctx.knownNames()),
                        picked,
                        contents,
                        ex -> budgetCheck(run, ex));
        tx.executeWithoutResult(
                s -> {
                    if (run.holdIfActive()) {
                        flowUnitSaver.save(run.analysisId, result, contents);
                    }
                });
        int failed = (int) result.flows().stream().filter(g -> g.draft() == null).count();
        run.set(FullRunPhase.FLOWS, phaseStatus(run, failed), total - failed, total, failed);
        run.progress(FullRunPhase.FLOWS, result.tokens());
    }

    // ── EXPAND (AC28·AC29) ──

    /**
     * 두 걸음: 개념 보강(1) → 보강 개념 문항(1). 문항 걸음의 대상은 이번에 찾은 개념과, 앞 실행에서 연결만 되고 문항 생성이 실패해 보강 문항이 0개인 개념이다
     * (#540, 다시 채우기로 복구). 대상이 없으면 문항 걸음은 바로 끝난다.
     */
    private void expand(
            Run run, DigestGenerator.Context ctx, Analysis analysis, List<FullRunFile> files) {
        run.set(FullRunPhase.EXPAND, "RUNNING", 0, 2, 0);
        run.progress(FullRunPhase.EXPAND, 0);
        Map<Long, DigestBrief> briefs = new HashMap<>();
        mapper.findBriefs(run.analysisId).forEach(b -> briefs.put(b.fileId(), b));
        List<FullRunFile> candidates =
                files.stream()
                        .filter(f -> !f.selected() && !Layer.DOC.value().equals(f.layer()))
                        .toList();
        ConceptExpander.Result found =
                conceptExpander.expand(
                        ctx,
                        conceptDraftService.findAllForMatching(),
                        analysisConceptService.findLinkedIds(run.analysisId),
                        mapper.findModules(run.analysisId),
                        candidates,
                        briefs,
                        ex -> budgetCheck(run, ex));
        if (found.failed()) {
            run.set(FullRunPhase.EXPAND, phaseStatus(run, 2), 0, 2, 2);
            run.progress(FullRunPhase.EXPAND, found.tokens());
            return;
        }
        List<ExpandedLink> links =
                found.concepts().stream()
                        .map(
                                c ->
                                        new ExpandedLink(
                                                c.conceptId(),
                                                c.fileId(),
                                                c.lineHint(),
                                                c.contextNote()))
                        .toList();
        analysisConceptService.saveExpanded(run.analysisId, links);
        run.set(FullRunPhase.EXPAND, "RUNNING", 1, 2, 0);
        run.progress(FullRunPhase.EXPAND, found.tokens());
        // 새로 넣은 연결도 문항이 0개라 여기에 들어간다 (INSERT IGNORE로 빠진 연결은 빠진다)
        List<ExpandedLink> targets = mapper.findExpandedWithoutQuestions(run.analysisId);
        if (targets.isEmpty() || run.budgetOut.get() || run.stopped.get()) {
            run.set(FullRunPhase.EXPAND, phaseStatus(run, 0), 2, 2, 0);
            run.progress(FullRunPhase.EXPAND, 0);
            return;
        }
        // 한 호출에 max-concepts개까지 (프롬프트·문항 수 상한). 남은 개념은 실패로 세어 PARTIAL이고 다음 다시 채우기가 이어 채운다
        boolean more = targets.size() > properties.maxConcepts();
        if (more) {
            targets = targets.subList(0, properties.maxConcepts());
        }
        int failed = expandQuiz(run, analysis, files, targets) && !more ? 0 : 1;
        run.set(FullRunPhase.EXPAND, phaseStatus(run, failed), 2 - failed, 2, failed);
        run.progress(FullRunPhase.EXPAND, 0);
    }

    /**
     * AC29: 보강 개념마다 문항 2개까지, 근거 파일만 보여 주고 지금 퀴즈에 덧붙인다. 문항 생성 호출이 실패하면 false다: 실행이 PARTIAL로 남고 다음 다시
     * 채우기가 문항 0개 개념을 다시 채운다 (#540). 검수에서 모두 버려진 것은 실패가 아니다.
     */
    private boolean expandQuiz(
            Run run, Analysis analysis, List<FullRunFile> files, List<ExpandedLink> links) {
        Set<Long> conceptIds = new java.util.HashSet<>();
        Set<Long> fileIds = new java.util.HashSet<>();
        links.forEach(
                l -> {
                    conceptIds.add(l.conceptId());
                    fileIds.add(l.fileId());
                });
        List<LinkedConcept> concepts =
                analysisConceptService.findForQuiz(run.analysisId).stream()
                        .filter(c -> conceptIds.contains(c.conceptId()))
                        .toList();
        if (concepts.isEmpty()) {
            return true;
        }
        List<AnalysisFile> sources =
                files.stream()
                        .filter(f -> fileIds.contains(f.id()))
                        .map(FullAnalysisJob::analysisFile)
                        .toList();
        List<GeneratedQuestion> questions;
        try {
            questions =
                    quizGenerator.generateMoreOrThrow(
                            analysis,
                            concepts,
                            sources,
                            Math.min(2 * concepts.size(), 2 * properties.maxConcepts()),
                            QuizDifficulty.NORMAL,
                            List.of());
        } catch (RuntimeException e) {
            budgetCheck(run, e);
            log.warn("분석 {} 보강 문항 생성 실패", run.analysisId, e);
            return false;
        }
        Map<Long, Integer> perConcept = new HashMap<>();
        List<GeneratedQuestion> kept =
                questions.stream()
                        .filter(q -> q.conceptId() != null && conceptIds.contains(q.conceptId()))
                        .filter(q -> perConcept.merge(q.conceptId(), 1, Integer::sum) <= 2)
                        .toList();
        if (!kept.isEmpty()) {
            // 이 실행이 아직 RUNNING일 때만 덧붙인다: watchdog이 끝낸 옛 실행과 다시 채우기가 같은 0문항 개념에 겹쳐 붙이지 않게 (#540 리뷰)
            tx.executeWithoutResult(
                    s -> {
                        if (run.holdIfActive()) {
                            quizSaveService.appendExpanded(run.analysisId, kept);
                        }
                    });
        }
        return true;
    }

    // ── EMBED (AC30) ──

    private void embed(Run run, Analysis analysis) {
        if (!fullEmbedder.enabled()) {
            // mock·키 없음이면 건너뛴다. 묻기 탭은 지금 방식(키워드 + 지연 임베딩)이다
            run.set(FullRunPhase.EMBED, "SKIPPED", 0, 0, 0);
            run.progress(FullRunPhase.EMBED, 0);
            return;
        }
        FullEmbedder.Result r =
                fullEmbedder.embed(
                        analysis.getUserId(),
                        run.analysisId,
                        (done, total, failed) -> {
                            run.set(FullRunPhase.EMBED, "RUNNING", done, total, failed);
                            run.progress(FullRunPhase.EMBED, 0);
                        });
        if (r.budgetOut()) {
            // 예산 소진은 SKIPPED·일반 실패가 아니라 실행 전체의 PARTIAL·LLM_BUDGET이다 (AC17, Codex 리뷰)
            run.budgetOut.set(true);
        }
        if (r.skipped()) {
            run.set(FullRunPhase.EMBED, "SKIPPED", 0, 0, 0);
        } else {
            run.set(
                    FullRunPhase.EMBED,
                    phaseStatus(run, r.failed()),
                    r.done(),
                    r.total(),
                    r.failed());
        }
        run.progress(FullRunPhase.EMBED, 0);
    }

    // ── EXPLAIN (UX-8a AC19) ──

    /**
     * 선별 밖 코드 파일에 기존 파일 해설(F-28b와 같은 저장)을 중요도 순으로 만든다. 파일 수 {@code max-files}·토큰 {@code max-tokens}
     * 중 먼저 닿는 쪽에서 멈추고, 상한으로 못 한 파일 수는 {@code capped}에 적는다 (실패가 아니다). 하루 토큰 예산은 공급자 호출 앞에서 그대로 먼저
     * 본다.
     */
    private void explain(Run run, Analysis analysis, List<FullRunFile> files) {
        FullRunProperties.Explain cfg = properties.explain();
        Map<Long, FullRunFile> byId = new HashMap<>();
        files.forEach(f -> byId.put(f.id(), f));
        List<FullRunFile> targets =
                analysisService.findExplainTargetIds(run.analysisId).stream()
                        .map(byId::get)
                        .filter(Objects::nonNull)
                        .toList();
        int total = targets.size();
        run.set(FullRunPhase.EXPLAIN, "RUNNING", 0, total, 0);
        run.progress(FullRunPhase.EXPLAIN, 0);
        if (total == 0) {
            run.set(FullRunPhase.EXPLAIN, "DONE", 0, 0, 0);
            run.progress(FullRunPhase.EXPLAIN, 0);
            return;
        }
        AnalysisDetail detail = analysisService.findDetailForPipeline(run.analysisId);
        String overview =
                detail.getOverview() == null || detail.getOverview().summary() == null
                        ? ""
                        : detail.getOverview().summary();
        // 상한은 분석당이라 앞 실행에서 해설한 파일을 뺀다. 실행마다 새로 세면 다시 채우기로 끝없이 늘릴 수 있다 (자체 점검)
        int remaining = cfg.maxFiles() - mapper.countFullRunExplained(run.analysisId);
        int limit = Math.min(total, Math.max(0, remaining));
        int size = Math.max(1, explainProperties.batchSize());
        int done = 0;
        int failed = 0;
        long used = 0;
        int next = 0;
        boolean halted = false;
        while (next < limit) {
            if (run.budgetOut.get() || run.stopped.get()) {
                halted = true;
                break;
            }
            if (used >= cfg.maxTokens()) {
                break;
            }
            List<FullRunFile> batch = targets.subList(next, Math.min(limit, next + size));
            long estimate = estimateTokens(batch, explainProperties.maxFileChars());
            List<FileExplanation> out;
            try {
                out =
                        fileExplainer.explain(
                                detail,
                                overview,
                                detail.getOverview() == null
                                        ? null
                                        : detail.getOverview().metaphor(),
                                batch.stream().map(FullAnalysisJob::analysisFile).toList());
            } catch (RuntimeException e) {
                budgetCheck(run, e);
                out = List.of();
            }
            // 파일 해설기는 예산 소진(LLM_503)도 빈 결과로 바꾼다. 덜 받았으면 예산을 직접 보고 남은 묶음을 멈춘다 (AC19 = AX-1 AC17 그대로)
            if (out.size() < batch.size() && !budget.available()) {
                run.budgetOut.set(true);
            }
            List<FileExplanation> saved = out;
            if (!saved.isEmpty()) {
                tx.executeWithoutResult(
                        s -> {
                            if (run.holdIfActive()) {
                                analysisService.saveFullRunExplanations(run.analysisId, saved);
                            }
                        });
            }
            done += out.size();
            failed += batch.size() - out.size();
            used += estimate;
            next += batch.size();
            run.set(FullRunPhase.EXPLAIN, "RUNNING", done, total, failed);
            run.progress(FullRunPhase.EXPLAIN, estimate);
        }
        int capped = 0;
        if (halted) {
            failed += total - next;
        } else {
            capped = total - next;
        }
        run.setCapped(FullRunPhase.EXPLAIN, phaseStatus(run, failed), done, total, failed, capped);
        run.progress(FullRunPhase.EXPLAIN, 0);
    }

    /** EXPLAIN 묶음의 템플릿·지시문과 파일 하나의 출력에 드는 토큰 어림값. */
    private static final long EXPLAIN_TEMPLATE_TOKENS = 1_500;

    private static final long EXPLAIN_OUTPUT_TOKENS_PER_FILE = 800;

    /**
     * EXPLAIN 묶음 하나의 토큰 추정 (입력 + 출력). 파일 해설기는 응답 토큰 수를 돌려주지 않아 상한은 추정으로 센다: 템플릿 1,500 + 파일마다 (본문 글자
     * 수 상한까지 ÷ 2) + 출력 800.
     *
     * @param maxFileChars 파일 해설기가 프롬프트에 넣는 글자 상한 (analysis.explain.max-file-chars)
     */
    static long estimateTokens(List<FullRunFile> batch, int maxFileChars) {
        long tokens = EXPLAIN_TEMPLATE_TOKENS;
        for (FullRunFile f : batch) {
            int chars = f.content() == null ? 0 : f.content().length();
            tokens += Math.min(chars, maxFileChars) / 2 + EXPLAIN_OUTPUT_TOKENS_PER_FILE;
        }
        return tokens;
    }

    private static AnalysisFile analysisFile(FullRunFile f) {
        AnalysisFile a = new AnalysisFile();
        a.setId(f.id());
        a.setPath(f.path());
        a.setLayer(f.layer());
        a.setSelected(f.selected());
        // AC7: 보강 퀴즈 입력도 설정 파일은 값을 지운 본문 (PR 리뷰)
        a.setContent(ConfigValueStripper.strip(f.path(), f.content()));
        return a;
    }

    // ── 공통 ──

    /** 예산 소진·비상 스위치면 실행을 멈추게 표시한다 (AC17). 멈춰야 하면 true. */
    private boolean budgetCheck(Run run, RuntimeException e) {
        if (e instanceof BusinessException be
                && be.getErrorCode() == ErrorCode.LLM_503
                && !budget.available()) {
            run.budgetOut.set(true);
            return true;
        }
        return false;
    }

    private static String phaseStatus(Run run, int failed) {
        return failed == 0 && !run.budgetOut.get() ? "DONE" : "PARTIAL";
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /** 실행 하나의 진행 상태. 묶음 스레드들이 함께 고친다. */
    private final class Run {
        final long analysisId;
        final int attempt;
        final AtomicBoolean budgetOut = new AtomicBoolean();

        /** watchdog·다시 채우기가 이 실행을 가져갔다 (진행률 갱신 0행). 남은 묶음은 보내지 않는다. */
        final AtomicBoolean stopped = new AtomicBoolean();

        private final Map<FullRunPhase, PhaseProgress> phases =
                new java.util.EnumMap<>(FullRunPhase.class);
        private final AtomicLong pendingTokens = new AtomicLong();

        /**
         * @param previous 앞 실행의 단계 JSON (흐름만 다시 만들 때, UX-8a AC10). null이면 모두 PENDING
         */
        Run(long analysisId, int attempt, String previous) {
            this.analysisId = analysisId;
            this.attempt = attempt;
            for (FullRunPhase p : FullRunPhase.values()) {
                // 흐름만 다시 만들 때 앞 실행에 없던 단계(UX-8 전 실행의 FLOWS·EXPLAIN)는 건너뛴 것으로 본다
                phases.put(
                        p,
                        previous == null
                                ? PhaseProgress.pending(p)
                                : new PhaseProgress(p.name(), "SKIPPED", 0, 0, 0));
            }
            for (PhaseProgress p : FullRunJson.phases(previous)) {
                try {
                    phases.put(FullRunPhase.valueOf(p.phase()), p);
                } catch (IllegalArgumentException e) {
                    // 모르는 단계 이름은 버린다
                }
            }
        }

        synchronized void setCapped(
                FullRunPhase phase, String status, int done, int total, int failed, int capped) {
            phases.put(phase, new PhaseProgress(phase.name(), status, done, total, failed, capped));
        }

        /** 끝나지 않은(PENDING·RUNNING·PARTIAL) 단계가 없다. */
        synchronized boolean allEnded() {
            return phases.values().stream()
                    .map(PhaseProgress::status)
                    .noneMatch(
                            s -> s.equals("PENDING") || s.equals("RUNNING") || s.equals("PARTIAL"));
        }

        /**
         * 결과 저장 트랜잭션 안에서 부른다. 이 실행이 아직 RUNNING이면 그 행을 잠그고 true, 아니면(분석 삭제·watchdog·다시 채우기) 멈춤으로 두고
         * false라 저장하지 않는다.
         */
        boolean holdIfActive() {
            if (mapper.lockRunning(analysisId, attempt) == 1) {
                return true;
            }
            stopped.set(true);
            return false;
        }

        synchronized void put(PhaseProgress progress) {
            phases.put(FullRunPhase.valueOf(progress.phase()), progress);
        }

        synchronized void set(FullRunPhase phase, String status, int done, int total, int failed) {
            phases.put(phase, new PhaseProgress(phase.name(), status, done, total, failed));
        }

        /** 진행 중(RUNNING)으로 남은 단계를 PARTIAL로 닫는다. */
        synchronized void haltRunning() {
            phases.replaceAll(
                    (k, p) ->
                            "RUNNING".equals(p.status())
                                    ? new PhaseProgress(
                                            p.phase(), "PARTIAL", p.done(), p.total(), p.failed())
                                    : p);
        }

        synchronized String json() {
            return FullRunJson.write(new ArrayList<>(phases.values()));
        }

        synchronized int failedTotal() {
            return phases.values().stream().mapToInt(PhaseProgress::failed).sum();
        }

        void progress(FullRunPhase phase, long tokens) {
            long add = pendingTokens.addAndGet(tokens);
            String json = json();
            if (mapper.updateProgress(analysisId, attempt, phase.name(), json, add, now()) == 1) {
                pendingTokens.addAndGet(-add);
            } else {
                stopped.set(true);
            }
        }
    }
}
