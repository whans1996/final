package com.vibenote.interview;

import com.vibenote.analysis.QuickExecutorConfig;
import com.vibenote.common.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 답 접수 트랜잭션이 커밋된 뒤 피드백 생성을 짧은 작업 실행기({@code quickExecutor}, 퀴즈 재생성과 같이 씀. WP-2 AC27에서 흐름 실행기에서 옮김)에
 * 넘긴다. 큐가 차서 거절되면 그 답만 FAILED·ANALYSIS_500 (I-1b AC11).
 */
@Component
class InterviewFeedbackLauncher {

    private static final Logger log = LoggerFactory.getLogger(InterviewFeedbackLauncher.class);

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
        long id = event.answerId();
        try {
            executor.execute(
                    () -> {
                        try {
                            saveService.markStarted(id);
                        } catch (RuntimeException e) {
                            // 시작 시각을 못 남겨도 생성은 한다. 실패는 생성기가 기록한다 (UC-1 리뷰)
                            log.warn("작업 {} 시작 시각을 기록하지 못함", id, e);
                        }
                        generator.generate(id);
                    });
        } catch (TaskRejectedException e) {
            log.warn("짧은 작업 실행기가 가득 차 면접 답 {}의 피드백을 시작하지 못함", id);
            saveService.markFailed(id, ErrorCode.ANALYSIS_500);
        }
    }
}
