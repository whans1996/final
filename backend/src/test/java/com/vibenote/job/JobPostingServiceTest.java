package com.vibenote.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.vibenote.job.dto.JobPostingResponse;
import com.vibenote.job.dto.JobPostingsResponse;
import com.vibenote.job.work24.Work24Client;
import com.vibenote.job.work24.Work24Exception;
import com.vibenote.job.work24.Work24Posting;
import com.vibenote.job.work24.Work24Properties;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;

/** WP-8 AC17~AC19 공채 선택·캐시·실패 처리 (고용24 대신 가짜 클라이언트). */
class JobPostingServiceTest {

    static final String KEY = "test-work24-secret-key";
    static final ZoneId KST = ZoneId.of("Asia/Seoul");

    /** 부른 직종코드를 기록하고 정해 둔 응답(또는 예외)을 주는 가짜. */
    static class FakeClient extends Work24Client {
        final List<String> calls = new CopyOnWriteArrayList<>();
        Function<String, List<Work24Posting>> answer = code -> List.of();

        FakeClient(Work24Properties props) {
            super(RestClient.builder(), props);
        }

        @Override
        public List<Work24Posting> fetch(String jobsCd) {
            calls.add(jobsCd);
            return answer.apply(jobsCd);
        }
    }

    static class MutableClock extends Clock {
        Instant now = LocalDate.of(2026, 12, 6).atTime(10, 0).atZone(KST).toInstant();

        @Override
        public ZoneId getZone() {
            return KST;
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

    final MutableClock clock = new MutableClock();
    final JobRoles roles = new JobRoles(null);
    ListAppender<ILoggingEvent> logs;

    private static Work24Properties props(String key) {
        return props(key, Duration.ofSeconds(3));
    }

    private static Work24Properties props(String key, Duration timeout) {
        return new Work24Properties(
                key, "https://work24.test", timeout, Duration.ofHours(1), Duration.ofMinutes(5));
    }

    private JobPostingService service(FakeClient client, String key) {
        return service(client, props(key));
    }

    private JobPostingService service(FakeClient client, Work24Properties props) {
        return new JobPostingService(roles, client, props, mock(UserService.class), clock);
    }

    private static List<Work24Posting> slow(long millis, List<Work24Posting> result) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return result;
    }

    private static Work24Posting posting(String id, String end, String url) {
        return new Work24Posting(id, "공고" + id, "회사" + id, "20261101", end, url);
    }

    @BeforeEach
    void captureLogs() {
        logs = new ListAppender<>();
        logs.start();
        ((Logger) LoggerFactory.getLogger(JobPostingService.class)).addAppender(logs);
    }

    @AfterEach
    void detachLogs() {
        ((Logger) LoggerFactory.getLogger(JobPostingService.class)).detachAppender(logs);
    }

    @Test
    void AC17_마감_전_공고를_마감일_순으로_5건_주고_http가_아닌_링크는_null() {
        FakeClient client = new FakeClient(props(KEY));
        client.answer =
                code ->
                        List.of(
                                posting("1", "20261220", "https://a.example/1"),
                                posting("2", "20261205", "https://a.example/2"), // 어제 마감
                                posting("3", "20261206", "javascript:alert(1)"), // 오늘 마감은 넣는다
                                posting("4", "20261210", "http://a.example/4"),
                                posting("5", "20261231", "https://a.example/5"),
                                posting("6", "20261208", null),
                                posting("7", "20261209", "https://a.example/7"),
                                posting("8", "상시", "https://a.example/8"));

        JobPostingsResponse r = service(client, KEY).getPostings(1L, "DB");

        assertThat(client.calls).containsExactly("026");
        assertThat(r.available()).isTrue();
        assertThat(r.source()).isEqualTo("고용24 공채속보");
        assertThat(r.searchUrl()).startsWith("https://www.work24.go.kr/");
        assertThat(r.fetchedAt().toString()).isEqualTo("2026-12-06T10:00+09:00");
        assertThat(r.items())
                .extracting(JobPostingResponse::title)
                .containsExactly("공고3", "공고6", "공고7", "공고4", "공고1");
        assertThat(r.items().get(0).url()).isNull();
        assertThat(r.items().get(0).endDate()).isEqualTo(LocalDate.of(2026, 12, 6));
        assertThat(r.items().get(0).company()).isEqualTo("회사3");
        assertThat(r.items().get(3).url()).isEqualTo("http://a.example/4");
    }

    @Test
    void AC17_직종코드가_둘이면_둘_다_부르고_같은_공고는_한_번() {
        FakeClient client = new FakeClient(props(KEY));
        client.answer =
                code -> List.of(posting("1", "20261220", null), posting(code, "20261221", null));
        JobPostingsResponse r = service(client, KEY).getPostings(1L, "UI_UX");
        assertThat(client.calls).containsExactlyInAnyOrder("024", "056");
        assertThat(r.items())
                .extracting(JobPostingResponse::title)
                .containsExactly("공고1", "공고024", "공고056");
    }

    @Test
    void 이슈396_제목에_직무_키워드가_있는_공고를_먼저_주고_그_안에서_마감일_순() {
        FakeClient client = new FakeClient(props(KEY));
        client.answer =
                code ->
                        List.of(
                                // 같은 024를 부르는 응용SW 공고는 UI_UX에서 앞에 오지 않는다 (직무끼리 목록이 같아지지 않게)
                                new Work24Posting(
                                        "8", "백엔드 개발자 신입", "회사8", "20261101", "20261206", null),
                                new Work24Posting(
                                        "1", "HR 인턴 채용", "회사1", "20261101", "20261207", null),
                                new Work24Posting(
                                        "2", "온라인영업 신입", "회사2", "20261101", "20261208", null),
                                new Work24Posting(
                                        "3", "프론트엔드 개발자 채용", "회사3", "20261101", "20261230", null),
                                new Work24Posting(
                                        "4", "UI/UX 디자이너", "회사4", "20261101", "20261220", null),
                                new Work24Posting(
                                        "5", "경영지원 사무", "회사5", "20261101", "20261209", null),
                                new Work24Posting(
                                        "6", "회계 담당", "회사6", "20261101", "20261210", null),
                                new Work24Posting(
                                        "7", "웹 퍼블리셔 경력", "회사7", "20261101", "20261225", null));

        JobPostingsResponse r = service(client, KEY).getPostings(1L, "UI_UX");

        // 키워드 공고 3건(마감일 순) 다음에 나머지를 마감일 순으로 채운다. 제목·값은 고치지 않는다
        assertThat(r.items())
                .extracting(JobPostingResponse::title)
                .containsExactly(
                        "UI/UX 디자이너", "웹 퍼블리셔 경력", "프론트엔드 개발자 채용", "백엔드 개발자 신입", "HR 인턴 채용");
    }

    @Test
    void 이슈396_직무마다_제목_키워드가_있다() {
        for (JobRole role : JobRole.values()) {
            assertThat(roles.get(role).titleKeywords()).as(role.name()).isNotEmpty();
        }
        assertThat(JobPostingService.matches("백엔드 Java 개발자", List.of("java"))).isTrue();
        assertThat(JobPostingService.matches("HR 인턴", List.of("개발"))).isFalse();
        assertThat(JobPostingService.matches("DB손해보험 IT 신입", roles.get(JobRole.DB).titleKeywords()))
                .as("회사명 DB는 DB 직무 키워드에 걸리지 않는다")
                .isFalse();
    }

    @Test
    void AC18_한_시간_안에는_다시_부르지_않고_다른_직무는_따로_부른다() {
        FakeClient client = new FakeClient(props(KEY));
        client.answer = code -> List.of(posting("1", "20261220", null));
        JobPostingService service = service(client, KEY);

        JobPostingsResponse first = service.getPostings(1L, "DB");
        clock.now = clock.now.plus(Duration.ofMinutes(59));
        JobPostingsResponse again = service.getPostings(2L, "DB");
        assertThat(again).isSameAs(first);
        assertThat(client.calls).containsExactly("026");

        service.getPostings(1L, "SECURITY");
        assertThat(client.calls).containsExactly("026", "025");

        clock.now = clock.now.plus(Duration.ofMinutes(2));
        JobPostingsResponse later = service.getPostings(1L, "DB");
        assertThat(client.calls).containsExactly("026", "025", "026");
        assertThat(later.fetchedAt()).isAfter(first.fetchedAt());
    }

    @Test
    void AC19_키가_없으면_부르지_않고_검색_링크만() {
        FakeClient client = new FakeClient(props(""));
        JobPostingsResponse r = service(client, "").getPostings(1L, "DB");
        assertThat(r.available()).isFalse();
        assertThat(r.items()).isEmpty();
        assertThat(r.searchUrl()).startsWith("https://www.work24.go.kr/");
        assertThat(client.calls).isEmpty();
    }

    @Test
    void AC19_실패하면_available_false로_5분만_캐시하고_로그에_키가_없다() {
        FakeClient client = new FakeClient(props(KEY));
        client.answer =
                code -> {
                    throw new Work24Exception("TIMEOUT");
                };
        JobPostingService service = service(client, KEY);

        JobPostingsResponse r = service.getPostings(1L, "DB");
        assertThat(r.available()).isFalse();
        assertThat(r.items()).isEmpty();
        assertThat(r.searchUrl()).isNotBlank();

        clock.now = clock.now.plus(Duration.ofMinutes(4));
        service.getPostings(1L, "DB");
        assertThat(client.calls).hasSize(1);
        clock.now = clock.now.plus(Duration.ofMinutes(2));
        service.getPostings(1L, "DB");
        assertThat(client.calls).hasSize(2);

        assertThat(logs.list).hasSize(2);
        for (ILoggingEvent e : logs.list) {
            assertThat(e.getLevel().toString()).isEqualTo("WARN");
            assertThat(e.getFormattedMessage()).contains("TIMEOUT").doesNotContain(KEY);
        }
        assertThat(r.toString()).doesNotContain(KEY);
    }

    @Test
    void AC19_직종코드를_다_합쳐_시간_상한을_넘으면_실패로_답한다() {
        FakeClient client = new FakeClient(props(KEY));
        client.answer = code -> slow(2_000, List.of(posting(code, "20261220", null)));
        JobPostingService service = service(client, props(KEY, Duration.ofMillis(300)));

        long start = System.nanoTime();
        JobPostingsResponse r = service.getPostings(1L, "UI_UX");
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertThat(r.available()).isFalse();
        assertThat(elapsedMs).isLessThan(1_500);
        assertThat(client.calls).containsExactlyInAnyOrder("024", "056");
        assertThat(logs.list.get(0).getFormattedMessage()).contains("TIMEOUT");
    }

    @Test
    void AC18_같은_직무를_동시에_물어도_고용24는_한_번만_부른다() throws Exception {
        FakeClient client = new FakeClient(props(KEY));
        client.answer = code -> slow(300, List.of(posting("1", "20261220", null)));
        JobPostingService service = service(client, KEY);
        CountDownLatch ready = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            List<Future<JobPostingsResponse>> results = new java.util.ArrayList<>();
            for (int i = 0; i < 4; i++) {
                results.add(
                        pool.submit(
                                () -> {
                                    ready.await();
                                    return service.getPostings(1L, "DB");
                                }));
            }
            ready.countDown();
            for (Future<JobPostingsResponse> f : results) {
                assertThat(f.get().available()).isTrue();
            }
        }
        assertThat(client.calls).containsExactly("026");
    }

    @Test
    void AC18_자정을_넘기면_한_시간이_안_됐어도_다시_부른다() {
        clock.now = LocalDate.of(2026, 12, 6).atTime(23, 40).atZone(KST).toInstant();
        FakeClient client = new FakeClient(props(KEY));
        client.answer =
                code -> List.of(posting("1", "20261206", null), posting("2", "20261220", null));
        JobPostingService service = service(client, KEY);

        assertThat(service.getPostings(1L, "DB").items()).hasSize(2);
        clock.now = clock.now.plus(Duration.ofMinutes(30)); // 12-07 00:10
        assertThat(service.getPostings(1L, "DB").items())
                .extracting(JobPostingResponse::title)
                .containsExactly("공고2");
        assertThat(client.calls).hasSize(2);
    }
}
