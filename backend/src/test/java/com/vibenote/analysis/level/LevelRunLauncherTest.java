package com.vibenote.analysis.level;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.vibenote.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskRejectedException;

/** WP-6 AC11: 실행기 큐가 가득 차 거절되면 그 작업은 FAILED(ANALYSIS_500)이고 작업을 부르지 않는다. */
class LevelRunLauncherTest {

    @Test
    void AC11_거절하면_FAILED() {
        LevelRunJob job = mock(LevelRunJob.class);
        LevelRunService service = mock(LevelRunService.class);
        LevelRunLauncher launcher =
                new LevelRunLauncher(
                        job,
                        service,
                        task -> {
                            throw new TaskRejectedException("가득 참");
                        });

        launcher.launch(new LevelRunRequestedEvent(42L));

        verify(service).markFailed(42L, ErrorCode.ANALYSIS_500);
        verify(job, never()).run(42L);
    }

    @Test
    void AC2_실행기가_받으면_작업을_실행한다() {
        LevelRunJob job = mock(LevelRunJob.class);
        LevelRunService service = mock(LevelRunService.class);
        LevelRunLauncher launcher = new LevelRunLauncher(job, service, Runnable::run);

        launcher.launch(new LevelRunRequestedEvent(7L));

        verify(job).run(7L);
    }
}
