package com.vibenote.interview;

import com.vibenote.analysis.QuickExecutorConfig;
import com.vibenote.common.async.JobSubmitter;
import com.vibenote.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 답 접수 트랜잭션이 커밋된 뒤 피드백 생성을 짧은 작업 실행기({@code quickExecutor}, 퀴즈 재생성과 같이 씀. WP-2 AC27에서 흐름 실행기에서 옮김)에
 * 넘긴다. 큐가 차서 거절되면 그 답만 FAILED·ANALYSIS_500 (I-1b AC11).
 */
@Component
class InterviewFeedbackLauncher {

    private final InterviewFeedbackGenerator generator;
    private final InterviewFeedbackSaveService saveService;
    private final TaskExecutor executor;

    InterviewFeedbackLauncher(
            InterviewFeedbackGenerator generator,
            InterviewFeedbackSaveService saveService,
            @Qualifier(QuickExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.saveService = saveService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(InterviewFeedbackRequestedEvent event) {
        JobSubmitter.submit(
                executor,
                "면접 답 피드백",
                event.answerId(),
                saveService::markStarted,
                generator::generate,
                id -> saveService.markFailed(id, ErrorCode.ANALYSIS_500));
    }
}
