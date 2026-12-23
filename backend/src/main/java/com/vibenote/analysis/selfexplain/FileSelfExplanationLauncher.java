package com.vibenote.analysis.selfexplain;

import com.vibenote.analysis.QuickExecutorConfig;
import com.vibenote.common.async.JobSubmitter;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.selfexplain.SelfExplanationSaveService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 커밋 뒤 파일 단위 첨삭을 짧은 작업 실행기에 넘긴다 (AX-1 AC35, 카드 단위 실행기와 같은 방식). */
@Component
class FileSelfExplanationLauncher {

    private final FileSelfExplanationGenerator generator;
    private final SelfExplanationSaveService saveService;
    private final TaskExecutor executor;

    FileSelfExplanationLauncher(
            FileSelfExplanationGenerator generator,
            SelfExplanationSaveService saveService,
            @Qualifier(QuickExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.saveService = saveService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(FileSelfExplanationRequestedEvent event) {
        JobSubmitter.submit(
                executor,
                "파일 설명 첨삭",
                event.explanationId(),
                saveService::markStarted,
                generator::generate,
                id -> saveService.markFailed(id, ErrorCode.ANALYSIS_500));
    }
}
