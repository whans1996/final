package com.vibenote.concept.ncs.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

/** O-1a AC10 (#327): 관리자 NCS 동기화 전체 받기에 마감을 둔다. 넘으면 남은 쪽을 받지 않고 502 NCS_002, DB는 그대로다. */
class NcsSyncServiceTest {

    /** 쪽을 받을 때마다 시계를 그만큼 앞으로 민다. */
    static final class StepClock extends Clock {
        private Instant now = Instant.parse("2026-12-10T00:00:00Z");

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("Asia/Seoul");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private static NcsApiItem item(int n) {
        return new NcsApiItem(
                "20010202%02d_23v6".formatted(n),
                "능력단위 " + n,
                5,
                "정의",
                "정보통신",
                "정보기술",
                "정보기술개발",
                "응용SW엔지니어링",
                LocalDate.of(2026, 1, 1));
    }

    private static NcsProperties props(Duration totalTimeout) {
        return new NcsProperties(
                "https://example.test/NcsInfo",
                "key",
                1,
                Duration.ofSeconds(5),
                Duration.ofSeconds(30),
                totalTimeout);
    }

    @Test
    void AC10_전체_마감을_넘으면_NCS_002_DB_무변경() {
        StepClock clock = new StepClock();
        int[] fetched = {0};
        // 쪽마다 40초 걸리고 전체 10쪽이다: 100초 마감이면 80초에 남은 20초가 한 쪽 상한(연결 5초 + 읽기 30초)보다 짧아 3쪽을 받지 않는다
        NcsClient slow =
                (pageNo, rows) -> {
                    fetched[0]++;
                    clock.advance(Duration.ofSeconds(40));
                    return new NcsPage(10, List.of(item(pageNo)));
                };
        NcsSyncMapper mapper = mock(NcsSyncMapper.class);
        TransactionTemplate tx = mock(TransactionTemplate.class);
        NcsSyncService service =
                new NcsSyncService(props(Duration.ofSeconds(100)), slow, mapper, tx, clock);

        assertThatThrownBy(service::sync)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.NCS_002);
        assertThat(fetched[0]).isEqualTo(2);
        verifyNoInteractions(mapper, tx);
    }

    /** 마지막 쪽이 마감 뒤에 도착하면 그대로 커밋하지 않는다: 화면은 시간 초과인데 서버는 저장하는 어긋남을 막는다 (PR 리뷰) */
    @Test
    void AC10_마지막_쪽이_마감_뒤에_도착해도_NCS_002_DB_무변경() {
        StepClock clock = new StepClock();
        int[] fetched = {0};
        // 전체 2쪽, 쪽마다 60초: 60초에 남은 40초는 한 쪽 상한 35초보다 길어 받기 시작하지만 120초에 도착한다
        NcsClient slow =
                (pageNo, rows) -> {
                    fetched[0]++;
                    clock.advance(Duration.ofSeconds(60));
                    return new NcsPage(2, List.of(item(pageNo)));
                };
        NcsSyncMapper mapper = mock(NcsSyncMapper.class);
        TransactionTemplate tx = mock(TransactionTemplate.class);
        NcsSyncService service =
                new NcsSyncService(props(Duration.ofSeconds(100)), slow, mapper, tx, clock);

        assertThatThrownBy(service::sync)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.NCS_002);
        assertThat(fetched[0]).isEqualTo(2);
        verifyNoInteractions(mapper, tx);
    }

    /** 남은 시간이 한 쪽 상한(연결 + 읽기)보다 짧으면 다음 쪽을 받기 시작하지 않는다: 서버가 마감을 한 쪽만큼 넘겨 끝나지 않게 (PR 리뷰) */
    @Test
    void AC10_남은_시간이_한_쪽_상한보다_짧으면_다음_쪽을_받지_않고_NCS_002() {
        StepClock clock = new StepClock();
        int[] fetched = {0};
        // 쪽마다 10초, 전체 100쪽: 70초에 남은 30초 < 35초라 8쪽째를 받지 않는다
        NcsClient steady =
                (pageNo, rows) -> {
                    fetched[0]++;
                    clock.advance(Duration.ofSeconds(10));
                    return new NcsPage(100, List.of(item(pageNo)));
                };
        NcsSyncMapper mapper = mock(NcsSyncMapper.class);
        TransactionTemplate tx = mock(TransactionTemplate.class);
        NcsSyncService service =
                new NcsSyncService(props(Duration.ofSeconds(100)), steady, mapper, tx, clock);

        assertThatThrownBy(service::sync)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.NCS_002);
        assertThat(fetched[0]).isEqualTo(7);
        verifyNoInteractions(mapper, tx);
    }

    @Test
    void AC10_마감_기본값은_100초이고_FE_대기_120초보다_짧다() {
        NcsProperties defaults =
                new NcsProperties(
                        "https://example.test/NcsInfo",
                        "key",
                        1000,
                        Duration.ofSeconds(5),
                        Duration.ofSeconds(30),
                        null);

        assertThat(defaults.totalTimeout()).isEqualTo(Duration.ofSeconds(100));
        assertThat(defaults.totalTimeout()).isLessThan(Duration.ofSeconds(120));
    }
}
