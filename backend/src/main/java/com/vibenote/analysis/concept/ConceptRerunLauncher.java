package com.vibenote.analysis.concept;

import com.vibenote.analysis.QuickExecutorConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 다시 뽑기 접수가 커밋된 뒤 짧은 작업 실행기({@code quickExecutor})에 넘긴다 (WP-5 AC35). 큐가 차면 FAILED. */
@Component
class ConceptRerunLauncher {

    private static final Logger log = LoggerFactory.getLogger(ConceptRerunLauncher.class);

    private final ConceptRerunJob job;
    private final ConceptRerunService service;
    private final TaskExecutor executor;

    ConceptRerunLauncher(
            ConceptRerunJob job,
            ConceptRerunService service,
            @Qualifier(QuickExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.job = job;
        this.service = service;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(ConceptRerunRequestedEvent event) {
        long id = event.analysisId();
        try {
            executor.execute(() -> job.run(id));
        } catch (TaskRejectedException e) {
            log.warn("짧은 작업 실행기가 가득 차 분석 {} 개념 다시 뽑기를 시작하지 못함", id);
            service.markFailed(id);
        }
    }
}
