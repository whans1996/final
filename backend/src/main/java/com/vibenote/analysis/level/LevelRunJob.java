package com.vibenote.analysis.level;

import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ApiDetector;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.explain.ExplainProperties;
import com.vibenote.analysis.explain.FileExplainer;
import com.vibenote.analysis.explain.FileExplanation;
import com.vibenote.analysis.explain.OverviewExplainer;
import com.vibenote.analysis.flow.AnalysisFlow;
import com.vibenote.analysis.flow.FlowService;
import com.vibenote.analysis.pipeline.AnalysisFailedException;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 수준 전환 작업 하나 (WP-6 AC3·AC4·AC7·AC8·AC9). 개요 → {@code focusFileId} 파일 → 나머지 파일(`batch-size` 묶음) →
 * 흐름 순으로 그 수준 프롬프트로 만들고 단위마다 바로 저장한다. 이미 만든 단위는 건너뛴다 (AC9). 단위를 시작하기 전마다 작업 상태를 다시 읽어 취소됐거나 같은 행이
 * 다시 요청됐으면(attempt가 바뀜, V34) 멈추고, 그 뒤에 온 응답은 저장하지 않는다 (AC8). 단위가 실패해도 끝까지 가고, 이번 요청에서 만든 단위가 있으면
 * DONE, 없으면 FAILED다 (AC7).
 *
 * <p>LLM 호출은 트랜잭션 밖에서 하고 단위 저장만 짧은 트랜잭션으로 한다 ({@link LevelRunService}).
 */
@Component
public class LevelRunJob {

    private static final Logger log = LoggerFactory.getLogger(LevelRunJob.class);

    private final LevelMapper levelMapper;
    private final AnalysisMapper analysisMapper;
    private final AnalysisService analysisService;
    private final LevelRunService service;
    private final OverviewExplainer overviewExplainer;
    private final FileExplainer fileExplainer;
    private final FlowLevelExplainer flowExplainer;
    private final ExplainProperties explainProperties;

    LevelRunJob(
            LevelMapper levelMapper,
            AnalysisMapper analysisMapper,
            AnalysisService analysisService,
            LevelRunService service,
            OverviewExplainer overviewExplainer,
            FileExplainer fileExplainer,
            FlowLevelExplainer flowExplainer,
            ExplainProperties explainProperties) {
        this.levelMapper = levelMapper;
        this.analysisMapper = analysisMapper;
        this.analysisService = analysisService;
        this.service = service;
        this.overviewExplainer = overviewExplainer;
        this.fileExplainer = fileExplainer;
        this.flowExplainer = flowExplainer;
        this.explainProperties = explainProperties;
    }

    public void run(long runId) {
        LevelRun run = null;
        try {
            Optional<LevelRun> found = levelMapper.findRunById(runId);
            if (found.isEmpty()
                    || found.get().getStatus() != LevelRunStatus.PENDING
                    || !service.start(found.get())) {
                return;
            }
            run = found.get();
            Optional<AnalysisDetail> analysis = analysisMapper.findDetailById(run.getAnalysisId());
            if (analysis.isEmpty() || analysis.get().getOverview() == null) {
                service.markFailed(run, ErrorCode.ANALYSIS_500);
                return;
            }
            Progress progress = new Progress();
            if (!units(run, analysis.get(), progress)) {
                return; // 취소됨 (AC8)
            }
            // 다시 연 작업(#465 DONE 마저 만들기, AC9 이어 만들기)은 이미 만든 단위가 있으면 이번에 모두 실패해도 DONE으로 닫는다.
            // FAILED로 닫으면 다 만든 수준이 "만들지 못했어요"가 되고 같은 날 이어 간 차감이 사라진다 (PR 리뷰). 빠진 단위는 화면이
            // "n개 없음 · 마저 만들기"로 보인다
            boolean made = progress.made > 0 || progress.attempted == 0 || run.getDoneUnits() > 0;
            service.finish(
                    run,
                    made ? LevelRunStatus.DONE : LevelRunStatus.FAILED,
                    made ? null : progress.error);
        } catch (RuntimeException e) {
            log.error("수준 전환 작업 {}: 예기치 못한 오류로 FAILED", runId, e);
            markFailed(run, runId);
        }
    }

    /**
     * @return 끝까지 갔으면 true, 중간에 취소됐으면 false
     */
    private boolean units(LevelRun run, AnalysisDetail analysis, Progress progress) {
        long id = analysis.getId();
        Level level = run.getLevel();
        Map<ExplanationTarget, Map<Long, LevelContent>> made =
                byTarget(levelMapper.findExplanations(id, level));

        // 1. 개요. 파일·흐름 프롬프트에는 그 수준의 새 개요 요약(실패하면 원래 요약)과 입문 비유(F2 AC16)를 넣는다
        LevelContent overview = made.get(ExplanationTarget.OVERVIEW).get(id);
        if (overview == null) {
            if (canceled(run)) {
                return false;
            }
            overview = overviewUnit(run, analysis, progress);
        }
        String summary = overview == null ? analysis.getOverview().summary() : overview.summary();
        AnalysisOverview.Metaphor metaphor = overview == null ? null : overview.metaphor();

        // 2. 파일: focusFileId 먼저, 나머지는 batch-size 묶음
        List<AnalysisFile> files =
                levelMapper.findExplainedFiles(id).stream()
                        .filter(f -> !made.get(ExplanationTarget.FILE).containsKey(f.getId()))
                        .toList();
        for (List<AnalysisFile> batch :
                batches(files, run.getFocusFileId(), explainProperties.batchSize())) {
            if (canceled(run)) {
                return false;
            }
            fileUnits(run, analysis, summary, metaphor, batch, progress);
        }

        // 3. 흐름
        List<AnalysisFlow> flows =
                levelMapper.findDoneFlows(id).stream()
                        .filter(AnalysisFlow::hasSteps)
                        .filter(f -> !made.get(ExplanationTarget.FLOW).containsKey(f.getId()))
                        .toList();
        if (!flows.isEmpty()) {
            List<AnalysisFile> flowFiles = analysisService.findApiAndFlowFiles(id);
            Map<String, ApiEndpoint> apis =
                    analysis.getOverview().apis() == null
                            ? Map.of()
                            : analysis.getOverview().apis().stream()
                                    .collect(
                                            Collectors.toMap(
                                                    FlowService::key,
                                                    Function.identity(),
                                                    (a, b) -> a));
            for (AnalysisFlow flow : flows) {
                if (canceled(run)) {
                    return false;
                }
                flowUnit(
                        run,
                        analysis,
                        summary,
                        metaphor,
                        flow,
                        flowFiles,
                        apis.get(flow.getEndpoint()),
                        progress);
            }
        }
        return true;
    }

    /**
     * @return 새 개요. 실패하면 null
     */
    private LevelContent overviewUnit(LevelRun run, AnalysisDetail analysis, Progress progress) {
        progress.attempted++;
        long id = analysis.getId();
        try {
            AnalysisOverview o =
                    overviewExplainer.explain(
                            analysis,
                            run.getLevel(),
                            analysisService.findFiles(id),
                            analysisService.findIndexFiles(id),
                            ApiDetector.detect(analysisService.findApiAndFlowFiles(id)));
            LevelContent content =
                    LevelContent.overview(o.summary(), o.layers(), o.readingOrder(), o.metaphor());
            if (service.saveUnit(run, ExplanationTarget.OVERVIEW, id, content)) {
                progress.made++;
            }
            return content;
        } catch (AnalysisFailedException e) {
            log.warn("수준 전환 {}: 개요 실패 ({})", run.getId(), e.code());
            progress.fail(e.code());
        } catch (BusinessException e) {
            log.warn("수준 전환 {}: 개요 실패 ({})", run.getId(), e.getErrorCode());
            progress.fail(e.getErrorCode());
        }
        service.failUnit(run);
        return null;
    }

    private void fileUnits(
            LevelRun run,
            AnalysisDetail analysis,
            String summary,
            AnalysisOverview.Metaphor metaphor,
            List<AnalysisFile> batch,
            Progress progress) {
        progress.attempted += batch.size();
        Map<Long, FileExplanation> result =
                fileExplainer.explain(analysis, run.getLevel(), summary, metaphor, batch).stream()
                        .collect(
                                Collectors.toMap(
                                        FileExplanation::fileId, Function.identity(), (a, b) -> a));
        for (AnalysisFile f : batch) {
            FileExplanation e = result.get(f.getId());
            if (e == null) {
                progress.fail(ErrorCode.LLM_502);
                service.failUnit(run);
                continue;
            }
            if (service.saveUnit(
                    run,
                    ExplanationTarget.FILE,
                    f.getId(),
                    LevelContent.file(
                            e.role(), e.summary(), e.whyThisWay(), e.commonMisconception()))) {
                progress.made++;
            }
        }
    }

    private void flowUnit(
            LevelRun run,
            AnalysisDetail analysis,
            String summary,
            AnalysisOverview.Metaphor metaphor,
            AnalysisFlow flow,
            List<AnalysisFile> files,
            ApiEndpoint api,
            Progress progress) {
        progress.attempted++;
        try {
            Optional<LevelContent> content =
                    flow.getSteps() == null || flow.getSteps().length == 0
                            ? Optional.empty()
                            : flowExplainer.explain(
                                    analysis, run.getLevel(), summary, metaphor, flow, files, api);
            if (content.isPresent()) {
                if (service.saveUnit(run, ExplanationTarget.FLOW, flow.getId(), content.get())) {
                    progress.made++;
                }
                return;
            }
            log.warn("수준 전환 {}: 흐름 {} 형식 오류", run.getId(), flow.getId());
            progress.fail(ErrorCode.LLM_502);
        } catch (BusinessException e) {
            log.warn("수준 전환 {}: 흐름 {} 실패 ({})", run.getId(), flow.getId(), e.getErrorCode());
            progress.fail(e.getErrorCode());
        }
        service.failUnit(run);
    }

    /** focus 파일이 있으면 그 파일 하나를 첫 묶음으로, 나머지는 {@code size}개씩 (AC3). */
    static List<List<AnalysisFile>> batches(List<AnalysisFile> files, Long focusFileId, int size) {
        List<List<AnalysisFile>> result = new ArrayList<>();
        List<AnalysisFile> rest = new ArrayList<>();
        for (AnalysisFile f : files) {
            if (focusFileId != null && focusFileId.equals(f.getId())) {
                result.add(List.of(f));
            } else {
                rest.add(f);
            }
        }
        for (int i = 0; i < rest.size(); i += size) {
            result.add(List.copyOf(rest.subList(i, Math.min(i + size, rest.size()))));
        }
        return result;
    }

    /** 취소됐거나(분석 삭제 포함) 같은 행이 다시 요청됐으면 true. 단위를 시작하기 전마다 본다 (AC8). */
    private boolean canceled(LevelRun run) {
        return !service.isCurrent(run);
    }

    private void markFailed(LevelRun run, long runId) {
        try {
            if (run == null) {
                service.markFailed(runId, ErrorCode.ANALYSIS_500);
            } else {
                service.markFailed(run, ErrorCode.ANALYSIS_500);
            }
        } catch (RuntimeException e) {
            log.error("수준 전환 작업 {}: FAILED 기록 실패", runId, e);
        }
    }

    private static Map<ExplanationTarget, Map<Long, LevelContent>> byTarget(
            List<LevelExplanation> rows) {
        Map<ExplanationTarget, Map<Long, LevelContent>> result =
                new EnumMap<>(ExplanationTarget.class);
        for (ExplanationTarget t : ExplanationTarget.values()) {
            result.put(t, new HashMap<>());
        }
        rows.forEach(r -> result.get(r.targetType()).put(r.targetId(), r.content()));
        return result;
    }

    /** 이번 요청에서 시도·만든 단위 수와 마지막 실패 코드. */
    private static final class Progress {
        private int attempted;
        private int made;
        private ErrorCode error = ErrorCode.LLM_502;

        private void fail(ErrorCode code) {
            error = code;
        }
    }
}
