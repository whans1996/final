package com.vibenote.analysis.full;

import com.vibenote.analysis.AnalysisCompletedEvent;
import com.vibenote.analysis.AnalysisService;
import java.time.Clock;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 분석이 DONE이 되면 전체 파일 해설을 뒤에서 시작한다 (AX-1 AC3). 분석 DONE을 늦추지 않도록 커밋 뒤에 실행기에 넣기만 한다. 분석이 끔(AC2)이거나
 * {@code analysis.full.enabled=false}면 시작하지 않는다.
 */
@Component
public class FullRunLauncher {

    static final String REJECTED = "FULL_RUN_BUSY";

    private static final Logger log = LoggerFactory.getLogger(FullRunLauncher.class);

    private final FullRunMapper mapper;
    private final FullAnalysisJob job;
    private final AnalysisService analysisService;
    private final FullRunProperties properties;
    private final TaskExecutor executor;
    private final Clock clock;

    FullRunLauncher(
            FullRunMapper mapper,
            FullAnalysisJob job,
            AnalysisService analysisService,
            FullRunProperties properties,
            @Qualifier(FullRunExecutorConfig.EXECUTOR) TaskExecutor executor,
            Clock clock) {
        this.mapper = mapper;
        this.job = job;
        this.analysisService = analysisService;
        this.properties = properties;
        this.executor = executor;
        this.clock = clock;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onCompleted(AnalysisCompletedEvent event) {
        try {
            if (!properties.enabled()
                    || !analysisService.findForPipeline(event.analysisId()).isFullAnalysis()) {
                return;
            }
            if (mapper.insertRun(event.analysisId(), FullRunService.initialPhases(), now()) == 1) {
                submit(event.analysisId(), 1);
            }
        } catch (RuntimeException e) {
            log.warn("분석 {} 전체 파일 해설 시작 실패", event.analysisId(), e);
        }
    }

    /** PENDING 실행을 실행기에 넣는다. 대기열이 가득 차면 FAILED로 둔다. */
    void submit(long analysisId, int attempt) {
        try {
            executor.execute(() -> job.run(analysisId, attempt));
        } catch (TaskRejectedException e) {
            log.warn("분석 {} 전체 파일 해설 대기열이 가득 참", analysisId);
            mapper.finish(analysisId, attempt, FullRunStatus.FAILED.name(), REJECTED, null, now());
        }
    }

    /** 흐름 단원만 다시 만드는 PENDING 실행을 실행기에 넣는다 (UX-8a AC10). 대기열이 가득 차면 FAILED로 둔다. */
    void submitFlows(long analysisId, int attempt) {
        try {
            executor.execute(() -> job.runFlows(analysisId, attempt));
        } catch (TaskRejectedException e) {
            log.warn("분석 {} 흐름 단원 대기열이 가득 참", analysisId);
            mapper.finish(analysisId, attempt, FullRunStatus.FAILED.name(), REJECTED, null, now());
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
