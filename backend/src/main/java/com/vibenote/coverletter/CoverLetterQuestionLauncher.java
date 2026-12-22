package com.vibenote.coverletter;

import com.vibenote.analysis.flow.FlowExecutorConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 접수가 커밋된 뒤 자소서 면접 질문 만들기를 요청 시 생성 실행기에 넘긴다 (FR-1f AC67). 큐가 차면 그 접수만 FAILED. */
@Component
class CoverLetterQuestionLauncher {

    private static final Logger log = LoggerFactory.getLogger(CoverLetterQuestionLauncher.class);

    private final CoverLetterQuestionGenerator generator;
    private final CoverLetterQuestionService service;
    private final TaskExecutor executor;

    CoverLetterQuestionLauncher(
            CoverLetterQuestionGenerator generator,
            CoverLetterQuestionService service,
            @Qualifier(FlowExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.service = service;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(CoverLetterQuestionsRequestedEvent event) {
        try {
            executor.execute(() -> generator.generate(event.checkId(), event.requestedAt()));
        } catch (TaskRejectedException e) {
            log.warn("요청 시 생성 실행기가 가득 차 자소서 {}의 면접 질문을 시작하지 못함", event.checkId());
            service.markFailed(event.checkId(), event.requestedAt());
        }
    }
}
