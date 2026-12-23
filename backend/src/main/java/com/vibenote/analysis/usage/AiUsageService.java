package com.vibenote.analysis.usage;

import com.vibenote.analysis.AnalysisProperties;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmBudget;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private final Set<Long> exemptUserIds;
    private final LlmBudget llmBudget;
    private final Clock clock;

    public AiUsageService(
            List<AiUsageCounter> counters,
            AiLimitProperties limits,
            AnalysisProperties analysisProperties,
            UserService userService,
            LlmBudget llmBudget,
            Clock clock) {
        this.counters = new EnumMap<>(AiLimitKind.class);
        counters.forEach(c -> this.counters.put(c.kind(), c));
        this.limits = limits;
        this.analysisProperties = analysisProperties;
        this.userService = userService;
        this.exemptUserIds = Set.copyOf(limits.exemptUserIds());
        this.llmBudget = llmBudget;
        this.clock = clock;
    }

    /** 그 회원의 하루 한도. 시연 계정(설정 회원 ID, WP-2 AC16)은 종류와 관계없이 {@code exempt-limit}. */
    public int limitFor(User user, AiLimitKind kind) {
        if (user.getId() != null && exemptUserIds.contains(user.getId())) {
            return limits.exemptLimit();
        }
        return switch (kind) {
            case ANALYSIS -> analysisProperties.dailyLimit();
            case INTERVIEW_FEEDBACK -> limits.interviewFeedback();
            case FILE_EXPLANATION -> limits.fileExplanation();
            case RECOMMENDATION -> limits.recommendation();
            case COVER_LETTER -> limits.coverLetter();
            case SELF_EXPLANATION -> limits.selfExplanation();
            case QA -> limits.qa();
            case FLOW -> limits.flow();
            case SPEECH -> limits.speech();
        };
    }

    /**
     * 오늘 그 종류를 한도만큼 썼으면 종류별 429를 던진다 (분석 {@code ANALYSIS_429}, 면접 피드백 {@code INTERVIEW_002}, 파일 설명
     * {@code ANALYSIS_011}). 메시지의 횟수는 그 회원의 한도다. 호출자가 회원 행을 잠근 뒤 부른다.
     *
     * <p>그보다 먼저 비상 스위치·서비스 전체 하루 상한이면 503 {@code LLM_001}로 거절해 행을 만들지 않는다 (WP-2 AC21).
     */
    public void checkAvailable(User user, AiLimitKind kind) {
        checkAvailable(user, kind, 1);
    }

    /** 한 요청이 {@code needed}회를 한꺼번에 쓸 때 (#458 흐름 여러 개). 남은 횟수가 모자라면 요청 전체를 거절한다. */
    public void checkAvailable(User user, AiLimitKind kind, int needed) {
        if (!llmBudget.available()) {
            throw new BusinessException(ErrorCode.LLM_001);
        }
        int limit = limitFor(user, kind);
        if (counter(kind).countSince(user.getId(), startOfToday()) + needed > limit) {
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
                llmBudget.available(),
                items,
                user.getId() != null && exemptUserIds.contains(user.getId()));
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
            case RECOMMENDATION ->
                    throw new IllegalStateException("추천은 한도를 넘어도 거절하지 않는다 (WP-4 AC3)");
            case COVER_LETTER -> ErrorCode.COVER_LETTER_429;
            case SELF_EXPLANATION -> ErrorCode.CONCEPT_004;
            case QA -> ErrorCode.QA_429;
            case FLOW -> ErrorCode.ANALYSIS_032;
            case SPEECH -> ErrorCode.SPEECH_429;
        };
    }

    private LocalDateTime startOfToday() {
        return LocalDate.now(clock).atStartOfDay();
    }
}
