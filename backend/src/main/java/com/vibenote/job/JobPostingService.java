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
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 직무별 공채 (WP-8 H5 AC17~AC19, DS-11). 고용24 공채속보를 직무의 직종코드마다 불러 마감 전 공고를 마감일 순으로 최대 {@value #LIMIT}건
 * 준다. DB에 저장하지 않고 직무별로 메모리에만 캐시한다(성공 1시간·실패 5분). 키가 없거나 실패하면 available=false로 검색 링크만 준다.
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
        JobPostingsResponse response;
        LocalDateTime expiresAt;
        try {
            response =
                    new JobPostingsResponse(
                            true,
                            JobPostingsResponse.SOURCE,
                            offset(now),
                            jobRoles.searchUrl(def),
                            select(fetchAll(def), now.toLocalDate()));
            expiresAt = now.plus(props.successTtl());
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
            expiresAt = now.plus(props.failureTtl());
        }
        cache.put(role, new Cached(response, expiresAt));
        return response;
    }

    private List<Work24Posting> fetchAll(JobDefinition def) {
        List<Work24Posting> all = new ArrayList<>();
        for (String jobsCd : def.work24JobsCd()) {
            all.addAll(client.fetch(jobsCd));
        }
        return all;
    }

    /** 마감 전(오늘 마감 포함) 공고를 마감일 빠른 순으로 {@value #LIMIT}건. 마감일을 읽을 수 없는 공고는 뺀다. 같은 공고는 한 번. */
    static List<JobPostingResponse> select(List<Work24Posting> postings, LocalDate today) {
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
                        Comparator.comparing(JobPostingResponse::endDate)
                                .thenComparing(JobPostingResponse::title))
                .limit(LIMIT)
                .toList();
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
