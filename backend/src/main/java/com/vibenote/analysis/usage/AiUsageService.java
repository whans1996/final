package com.vibenote.analysis.usage;

import com.vibenote.analysis.AnalysisProperties;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * AI 기능별 하루(Asia/Seoul) 한도 (F-28a). 세는 일은 종류마다 {@link AiUsageCounter}가 하고, 이 서비스는 그 회원의 한도(시연 계정
 * 예외)와 소진 판정·사용량 응답을 맡는다. {@link #checkAvailable}은 호출자가 회원 행을 잠근 뒤 불러야 같은 회원의 동시 요청이 함께 통과하지 못한다.
 */
@Service
public class AiUsageService {

    private final Map<AiLimitKind, AiUsageCounter> counters;
    private final AiLimitProperties limits;
    private final AnalysisProperties analysisProperties;
    private final UserService userService;
    private final Set<String> exemptEmails;
    private final Clock clock;

    public AiUsageService(
            List<AiUsageCounter> counters,
            AiLimitProperties limits,
            AnalysisProperties analysisProperties,
            UserService userService,
            Clock clock) {
        this.counters = new EnumMap<>(AiLimitKind.class);
        counters.forEach(c -> this.counters.put(c.kind(), c));
        this.limits = limits;
        this.analysisProperties = analysisProperties;
        this.userService = userService;
        this.exemptEmails =
                limits.exemptEmails().stream()
                        .map(AiUsageService::normalize)
                        .filter(e -> !e.isEmpty())
                        .collect(Collectors.toUnmodifiableSet());
        this.clock = clock;
    }

    /** 그 회원의 하루 한도. 시연 계정(설정 이메일)은 종류와 관계없이 {@code exempt-limit}. */
    public int limitFor(User user, AiLimitKind kind) {
        if (user.getEmail() != null && exemptEmails.contains(normalize(user.getEmail()))) {
            return limits.exemptLimit();
        }
        return switch (kind) {
            case ANALYSIS -> analysisProperties.dailyLimit();
            case INTERVIEW_FEEDBACK -> limits.interviewFeedback();
            case FILE_EXPLANATION -> limits.fileExplanation();
            case WRONG_EXPLANATION -> limits.wrongExplanation();
        };
    }

    /**
     * 오늘 그 종류를 한도만큼 썼으면 종류별 429를 던진다 (분석 {@code ANALYSIS_429}, 면접 피드백 {@code INTERVIEW_002}, 파일 설명
     * {@code ANALYSIS_011}). 메시지의 횟수는 그 회원의 한도다. 호출자가 회원 행을 잠근 뒤 부른다.
     */
    public void checkAvailable(User user, AiLimitKind kind) {
        int limit = limitFor(user, kind);
        if (counter(kind).countSince(user.getId(), startOfToday()) >= limit) {
            ErrorCode code = errorCode(kind);
            throw new BusinessException(
                    code, code.message().replace("{limit}", String.valueOf(limit)), null);
        }
    }

    /** 오늘 그 종류를 더 쓸 수 있는지 (WP-6 AC5 {@code canRequest}). 잠그지 않으므로 표시용이다. */
    @Transactional(readOnly = true)
    public boolean hasRemaining(long userId, AiLimitKind kind) {
        User user = userService.getActiveMember(userId);
        return counter(kind).countSince(userId, startOfToday()) < limitFor(user, kind);
    }

    /** 오늘 사용량 (AC1). 세는 쪽이 있는 종류만 {@link AiLimitKind} 순서로 준다. */
    @Transactional(readOnly = true)
    public AiUsageResponse todayUsage(long userId) {
        User user = userService.getActiveMember(userId);
        LocalDate today = LocalDate.now(clock);
        List<AiUsageResponse.Item> items =
                counters.values().stream()
                        .map(
                                c -> {
                                    int limit = limitFor(user, c.kind());
                                    long used = c.countSince(userId, today.atStartOfDay());
                                    return new AiUsageResponse.Item(
                                            c.kind(), limit, used, Math.max(0, limit - used));
                                })
                        .toList();
        return new AiUsageResponse(
                today,
                today.plusDays(1).atStartOfDay().atZone(ClockConfig.ZONE).toOffsetDateTime(),
                items);
    }

    private AiUsageCounter counter(AiLimitKind kind) {
        AiUsageCounter counter = counters.get(kind);
        if (counter == null) {
            throw new IllegalStateException("사용량을 세는 빈이 없는 종류: " + kind);
        }
        return counter;
    }

    private static ErrorCode errorCode(AiLimitKind kind) {
        return switch (kind) {
            case ANALYSIS -> ErrorCode.ANALYSIS_429;
            case INTERVIEW_FEEDBACK -> ErrorCode.INTERVIEW_002;
            case FILE_EXPLANATION -> ErrorCode.ANALYSIS_011;
            case WRONG_EXPLANATION -> throw new IllegalStateException("F-31이 에러 코드를 정한다");
        };
    }

    private LocalDateTime startOfToday() {
        return LocalDate.now(clock).atStartOfDay();
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
