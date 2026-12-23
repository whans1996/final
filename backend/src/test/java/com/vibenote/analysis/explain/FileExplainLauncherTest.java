package com.vibenote.analysis.explain;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskRejectedException;

/** F-28b AC5: 실행기 큐가 가득 차 거절되면 그 파일만 FAILED로 표시하고 작업을 부르지 않는다. */
class FileExplainLauncherTest {

    @Test
    void AC5_실행기가_거절하면_markFailed() {
        FileExplainJob job = mock(FileExplainJob.class);
        FileExplainRequestService requestService = mock(FileExplainRequestService.class);
        FileExplainLauncher launcher =
                new FileExplainLauncher(
                        job,
                        requestService,
                        task -> {
                            throw new TaskRejectedException("가득 참");
                        });

        launcher.launch(new FileExplainRequestedEvent(42L));

        verify(requestService).markFailed(42L);
        verify(job, never()).run(42L);
    }

    @Test
    void AC3_실행기가_받으면_작업을_실행한다() {
        FileExplainJob job = mock(FileExplainJob.class);
        FileExplainRequestService requestService = mock(FileExplainRequestService.class);
        FileExplainLauncher launcher = new FileExplainLauncher(job, requestService, Runnable::run);

        launcher.launch(new FileExplainRequestedEvent(7L));

        verify(job).run(7L);
        verify(requestService, never()).markFailed(7L);
    }

    @Test
    void UC1_시작_시각을_못_남겨도_작업은_실행한다() {
        FileExplainJob job = mock(FileExplainJob.class);
        FileExplainRequestService requestService = mock(FileExplainRequestService.class);
        doThrow(new IllegalStateException("커넥션 없음")).when(requestService).markStarted(9L);
        FileExplainLauncher launcher = new FileExplainLauncher(job, requestService, Runnable::run);

        launcher.launch(new FileExplainRequestedEvent(9L));

        verify(job).run(9L);
    }
}
