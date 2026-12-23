package com.vibenote.quiz;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.QuickExecutorConfig;
import com.vibenote.common.async.JobSubmitter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 재생성 요청이 커밋된 뒤 짧은 작업 실행기({@code quickExecutor}, WP-2 AC27에서 분석 실행기에서 옮김)에 넘긴다 (L-1a AC5,
 * AnalysisPipelineLauncher와 같은 패턴). 큐가 차서 거절되면 FAILED (AC6).
 */
@Component
class QuizRegenerationLauncher {

    private final QuizRegenerationRunner runner;
    private final AnalysisService analysisService;
    private final TaskExecutor executor;

    QuizRegenerationLauncher(
            QuizRegenerationRunner runner,
            AnalysisService analysisService,
            @Qualifier(QuickExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.runner = runner;
        this.analysisService = analysisService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(QuizRegenerationRequestedEvent event) {
        JobSubmitter.submit(
                executor,
                "퀴즈 재생성",
                event.analysisId(),
                analysisService::markQuizStarted,
                id -> runner.run(id, event.count(), event.difficulty()),
                analysisService::failQuizRegeneration);
    }
}
