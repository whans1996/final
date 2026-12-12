package com.vibenote.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.notification.NotificationType;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * NT-2 AC4 견고성 (리뷰 P3): 서버 재시작 복구·멈춘 작업 감시가 분석 한 건의 실패 알림을 넣지 못해도 그 분석만 그대로 두고 나머지 분석은 FAILED와 알림이
 * 남는다. 알림 서비스 spy가 있는 이 컨텍스트(일괄 작업 테스트와 같은 것)를 같이 쓰려고 여기 둔다.
 */
class InterruptedAnalysisNotificationTest extends NotificationJobTestSupport {

    private static final LocalDateTime LONG_AGO = LocalDateTime.of(1990, 1, 1, 0, 0);

    @Autowired AnalysisService analysisService;

    private long stuckAnalysis(long userId) {
        analysis(userId, "EXPLAINING", LONG_AGO, false);
        long id = lastId();
        jdbc.update("UPDATE analyses SET updated_at = ? WHERE id = ?", LONG_AGO, id);
        return id;
    }

    private String status(long analysisId) {
        return jdbc.queryForObject(
                "SELECT status FROM analyses WHERE id = ?", String.class, analysisId);
    }

    @Test
    void AC4_분석_한_건의_실패_알림이_실패해도_나머지_분석은_FAILED와_알림이_남는다() {
        long a = user("nt2stuck");
        long b = user("nt2stuck");
        long aid = stuckAnalysis(a);
        long bid = stuckAnalysis(b);
        doThrow(new IllegalStateException("알림 실패"))
                .when(notificationService)
                .notify(
                        eq(a),
                        eq(NotificationType.ANALYSIS_FAILED),
                        any(),
                        anyString(),
                        anyString());

        // 1990년 기준이라 다른 테스트의 분석은 걸리지 않는다
        int changed = analysisService.failInterrupted("멈춤", LONG_AGO.plusDays(1));

        assertThat(changed).isEqualTo(1);
        assertThat(status(aid)).isEqualTo("EXPLAINING");
        assertThat(status(bid)).isEqualTo("FAILED");
        assertThat(messages(a, "ANALYSIS_FAILED")).isEmpty();
        assertThat(messages(b, "ANALYSIS_FAILED")).hasSize(1);
    }
}
