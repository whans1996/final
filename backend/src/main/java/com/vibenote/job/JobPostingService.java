package com.vibenote.job;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.job.dto.JobPostingResponse;
import com.vibenote.job.dto.JobPostingsResponse;
import com.vibenote.job.work24.Work24Client;
import com.vibenote.job.work24.Work24Exception;
import com.vibenote.job.work24.Work24Posting;
import com.vibenote.job.work24.Work24Properties;
import com.vibenote.user.UserService;
import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 직무별 공채 (WP-8 H5 AC17~AC19, DS-11). 고용24 공채속보를 직무의 직종코드마다 불러 마감 전 공고를 최대 {@value #LIMIT}건 준다 (제목에
 * 직무 키워드가 있는 공고 먼저, 그 안에서 마감일 순, #396). DB에 저장하지 않고 직무별로 메모리에만 캐시한다(성공 1시간·실패 5분). 키가 없거나 실패하면
 * available=false로 검색 링크만 준다.
 */
@Service
public class JobPostingService {

    static final int LIMIT = 5;
    private static final Logger log = LoggerFactory.getLogger(JobPostingService.class);
    private static final DateTimeFormatter YMD = DateTimeFormatter.BASIC_ISO_DATE;

    private final JobRoles jobRoles;
    private final Work24Client client;
    private final Work24Properties props;
    private final UserService userService;
    private final Clock clock;
    private final Map<JobRole, Cached> cache = new ConcurrentHashMap<>();
    private final Map<JobRole, ReentrantLock> locks = new EnumMap<>(JobRole.class);
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    private record Cached(JobPostingsResponse response, LocalDateTime expiresAt) {}

    public JobPostingService(
            JobRoles jobRoles,
            Work24Client client,
            Work24Properties props,
            UserService userService,
            Clock clock) {
        this.jobRoles = jobRoles;
        this.client = client;
        this.props = props;
        this.userService = userService;
        this.clock = clock;
        for (JobRole role : JobRole.values()) {
            locks.put(role, new ReentrantLock());
        }
    }

    /** 회원만 (탈퇴 회원 AUTH_401). {@code code}가 6종 밖이면 COMMON_400(details.code). */
    public JobPostingsResponse getPostings(long userId, String code) {
        JobRole role =
                JobRole.parse(code)
                        .orElseThrow(
                                () ->
                                        new BusinessException(
                                                ErrorCode.COMMON_400,
                                                Map.of("code", JobRole.CODE_MESSAGE)));
        userService.getActiveMember(userId);
        JobDefinition def = jobRoles.get(role);
        LocalDateTime now = LocalDateTime.now(clock);
        if (!props.enabled()) {
            return new JobPostingsResponse(
                    false,
                    JobPostingsResponse.SOURCE,
                    offset(now),
                    jobRoles.searchUrl(def),
                    List.of());
        }
        Cached hit = cache.get(role);
        if (hit != null && now.isBefore(hit.expiresAt())) {
            return hit.response();
        }
        // 같은 직무를 동시에 물어도 고용24는 한 번만 부른다. 다른 직무는 막지 않는다
        ReentrantLock lock = locks.get(role);
        lock.lock();
        try {
            return refresh(role, def);
        } finally {
            lock.unlock();
        }
    }

    private JobPostingsResponse refresh(JobRole role, JobDefinition def) {
        LocalDateTime now = LocalDateTime.now(clock);
        Cached hit = cache.get(role);
        if (hit != null && now.isBefore(hit.expiresAt())) {
            return hit.response();
        }
        JobPostingsResponse response;
        LocalDateTime expiresAt;
        try {
            response =
                    new JobPostingsResponse(
                            true,
                            JobPostingsResponse.SOURCE,
                            offset(now),
                            jobRoles.searchUrl(def),
                            select(fetchAll(def), now.toLocalDate(), def.titleKeywords()));
            // 마감일 필터는 받을 때 한 번 하므로 자정을 넘겨 어제 마감한 공고가 남지 않게 한다
            LocalDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay();
            expiresAt = min(now.plus(props.successTtl()), midnight);
        } catch (Work24Exception e) {
            // 키·요청 주소는 남기지 않는다 (AC19). 사유는 Work24Client가 만든 짧은 종류뿐이다
            log.warn("고용24 공채속보 조회 실패: job={} reason={}", role, e.getMessage());
            response =
                    new JobPostingsResponse(
                            false,
                            JobPostingsResponse.SOURCE,
                            offset(now),
                            jobRoles.searchUrl(def),
                            List.of());
            expiresAt =
                    min(now.plus(props.failureTtl()), now.toLocalDate().plusDays(1).atStartOfDay());
        }
        cache.put(role, new Cached(response, expiresAt));
        return response;
    }

    /**
     * 직종코드마다 동시에 부르고 직무 전체에 {@code app.work24.timeout} 상한을 둔다 (AC19 "3초 안에 답하지 않으면"). 넘으면 TIMEOUT으로
     * 끝내고 남은 호출은 클라이언트 자체 시간 제한까지 가상 스레드에서 정리된다.
     */
    private List<Work24Posting> fetchAll(JobDefinition def) {
        List<CompletableFuture<List<Work24Posting>>> calls =
                def.work24JobsCd().stream()
                        .map(
                                code ->
                                        CompletableFuture.supplyAsync(
                                                () -> client.fetch(code), executor))
                        .toList();
        try {
            CompletableFuture.allOf(calls.toArray(CompletableFuture[]::new))
                    .get(props.timeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            calls.forEach(c -> c.cancel(true));
            throw new Work24Exception("TIMEOUT");
        } catch (ExecutionException e) {
            calls.forEach(c -> c.cancel(true));
            if (e.getCause() instanceof Work24Exception w) {
                throw w;
            }
            throw new Work24Exception("CLIENT " + e.getCause().getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Work24Exception("INTERRUPTED");
        }
        List<Work24Posting> all = new ArrayList<>();
        calls.forEach(c -> all.addAll(c.join()));
        return all;
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    private static LocalDateTime min(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }

    /**
     * 마감 전(오늘 마감 포함) 공고 {@value #LIMIT}건. 제목에 직무 키워드가 있는 공고를 먼저, 그 안에서 마감일 빠른 순 (#396: 직종 중분류가 넓어
     * 직무와 먼 공고가 섞이므로 순서만 바꾸고 값은 고치지 않는다). 마감일을 읽을 수 없는 공고는 뺀다. 같은 공고는 한 번.
     */
    static List<JobPostingResponse> select(
            List<Work24Posting> postings, LocalDate today, List<String> titleKeywords) {
        Set<String> seen = new HashSet<>();
        return postings.stream()
                .filter(p -> p.title() != null)
                .filter(p -> seen.add(p.id() != null ? p.id() : p.title() + "|" + p.company()))
                .map(
                        p ->
                                new JobPostingResponse(
                                        p.title(),
                                        p.company(),
                                        date(p.startDate()),
                                        date(p.endDate()),
                                        safeUrl(p.url())))
                .filter(p -> p.endDate() != null && !p.endDate().isBefore(today))
                .sorted(
                        Comparator.comparing(
                                        (JobPostingResponse p) ->
                                                !matches(p.title(), titleKeywords))
                                .thenComparing(JobPostingResponse::endDate)
                                .thenComparing(JobPostingResponse::title))
                .limit(LIMIT)
                .toList();
    }

    /** 제목에 키워드가 하나라도 있는가 (대소문자 무시). */
    static boolean matches(String title, List<String> keywords) {
        String lower = title.toLowerCase(java.util.Locale.ROOT);
        return keywords.stream()
                .anyMatch(k -> lower.contains(k.toLowerCase(java.util.Locale.ROOT)));
    }

    static String safeUrl(String url) {
        if (url == null) {
            return null;
        }
        String lower = url.toLowerCase(java.util.Locale.ROOT);
        return lower.startsWith("https://") || lower.startsWith("http://") ? url : null;
    }

    private static LocalDate date(String ymd) {
        if (ymd == null) {
            return null;
        }
        try {
            return LocalDate.parse(ymd, YMD);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static java.time.OffsetDateTime offset(LocalDateTime at) {
        return at.truncatedTo(ChronoUnit.SECONDS).atZone(ClockConfig.ZONE).toOffsetDateTime();
    }
}
