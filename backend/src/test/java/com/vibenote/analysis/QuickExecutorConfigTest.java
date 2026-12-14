package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.util.ReflectionTestUtils;

/** WP-2 AC27 (N5): 면접 답 피드백·퀴즈 재생성은 긴 작업과 나눈 quickExecutor에서 돈다. */
class QuickExecutorConfigTest extends IntegrationTestBase {

    @Autowired ApplicationContext context;

    @Autowired
    @Qualifier(QuickExecutorConfig.EXECUTOR)
    ThreadPoolTaskExecutor quickExecutor;

    @Test
    void WP2_AC27_quickExecutor는_core_2_max_2_queue_20이다() {
        assertThat(quickExecutor.getCorePoolSize()).isEqualTo(2);
        assertThat(quickExecutor.getMaxPoolSize()).isEqualTo(2);
        assertThat(quickExecutor.getQueueCapacity()).isEqualTo(20);
        assertThat(quickExecutor.getThreadNamePrefix()).isEqualTo("quick-");
    }

    @Test
    void WP2_AC27_면접_답_피드백과_퀴즈_재생성_Launcher가_quickExecutor를_쓰고_흐름_실행기와_다르다() {
        Object feedback = context.getBean("interviewFeedbackLauncher");
        Object quiz = context.getBean("quizRegenerationLauncher");

        assertThat(ReflectionTestUtils.getField(feedback, "executor")).isSameAs(quickExecutor);
        assertThat(ReflectionTestUtils.getField(quiz, "executor")).isSameAs(quickExecutor);
        assertThat(context.getBean("flowExecutor")).isNotSameAs(quickExecutor);
        assertThat(context.getBean(AnalysisExecutorConfig.EXECUTOR)).isNotSameAs(quickExecutor);
    }

    @Test
    void UC1_AC7_분석과_흐름_실행기는_설정_기본값_3_100과_4_100이다() {
        ThreadPoolTaskExecutor analysis =
                (ThreadPoolTaskExecutor) context.getBean(AnalysisExecutorConfig.EXECUTOR);
        ThreadPoolTaskExecutor flow = (ThreadPoolTaskExecutor) context.getBean("flowExecutor");
        assertThat(analysis.getCorePoolSize()).isEqualTo(3);
        assertThat(analysis.getMaxPoolSize()).isEqualTo(3);
        assertThat(analysis.getQueueCapacity()).isEqualTo(100);
        assertThat(flow.getCorePoolSize()).isEqualTo(4);
        assertThat(flow.getQueueCapacity()).isEqualTo(100);
    }
}
