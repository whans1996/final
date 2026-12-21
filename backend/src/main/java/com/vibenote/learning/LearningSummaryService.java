package com.vibenote.learning;

import com.vibenote.analysis.path.LearningPathService;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.learning.calendar.LearningCalendar;
import com.vibenote.learning.domain.LearningCounts;
import com.vibenote.learning.dto.ContinueQuizResponse;
import com.vibenote.learning.dto.LearningSummaryResponse;
import com.vibenote.learning.dto.NcsProgressResponse;
import com.vibenote.learning.dto.OnboardingResponse;
import com.vibenote.quiz.WrongNoteService;
import com.vibenote.reviewplan.ReviewPlanService;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 대시보드 학습 현황·이어서 학습 (L-1c AC11). */
@Service
public class LearningSummaryService {

    /** 이어서 학습에 보여 줄 퀴즈 수 (AC11). */
    static final int CONTINUE_LIMIT = 3;

    static final String UNTITLED = "제목 없는 분석";

    /** 보조 지표 기간 (FR-1g AC80). */
    static final int RECENT_DAYS = 14;

    private final LearningMapper mapper;
    private final WrongNoteService wrongNoteService;
    private final ReviewPlanService reviewPlanService;
    private final LearningCalendarService learningCalendarService;
    private final UserService userService;
    private final Clock clock;
    private final LearningPathService learningPathService;

    public LearningSummaryService(
            LearningMapper mapper,
            WrongNoteService wrongNoteService,
            ReviewPlanService reviewPlanService,
            LearningCalendarService learningCalendarService,
            UserService userService,
            Clock clock,
            LearningPathService learningPathService) {
        this.mapper = mapper;
        this.wrongNoteService = wrongNoteService;
        this.reviewPlanService = reviewPlanService;
        this.learningCalendarService = learningCalendarService;
        this.userService = userService;
        this.clock = clock;
        this.learningPathService = learningPathService;
    }

    @Transactional(readOnly = true)
    public LearningSummaryResponse getSummary(long userId) {
        LearningCounts counts = mapper.countPublished(userId);
        List<ContinueQuizResponse> continueQuizzes =
                mapper.findUnsolvedQuizzes(userId, CONTINUE_LIMIT).stream()
                        .map(
                                row ->
                                        new ContinueQuizResponse(
                                                row.analysisId(),
                                                row.analysisTitle() == null
                                                        ? UNTITLED
                                                        : row.analysisTitle(),
                                                row.quizId(),
                                                row.questionCount(),
                                                row.analysisCreatedAt()
                                                        .atZone(ClockConfig.ZONE)
                                                        .toOffsetDateTime()))
                        .toList();
        User user = userService.getActiveMember(userId);
        LearningCalendar.Result calendar = learningCalendarService.compute(userId);
        int explained = mapper.countExplainedFlowUnits(userId);
        // 최근 14일 = 오늘을 넣어 14일 (FR-1g AC80)
        LocalDateTime since = LocalDate.now(clock).minusDays(RECENT_DAYS - 1).atStartOfDay();
        // 면접일이 지나면 숨긴다 (WP-7 AC25). 오늘이면 D-day로 보인다
        LocalDate target = user.getTargetDate();
        if (target != null && target.isBefore(LocalDate.now(clock))) {
            target = null;
        }
        return new LearningSummaryResponse(
                counts.learned(),
                counts.read(),
                wrongNoteService.countWrongNotes(userId),
                mapper.findQuizAccuracy(userId),
                continueQuizzes,
                mapper.countUnsolvedQuizzes(userId),
                new OnboardingResponse(
                        mapper.hasAnalysis(userId),
                        mapper.hasQuizAttempt(userId),
                        mapper.hasReviewPlan(userId),
                        mapper.hasFlowRead(userId),
                        mapper.hasFlowExplained(userId),
                        mapper.hasReviewDone(userId)),
                reviewPlanService.countDue(userId),
                user.getDailyGoal(),
                calendar.todayCount(),
                calendar.streak(),
                calendar.milestone(),
                target,
                target == null ? null : reviewPlanService.countTodoBefore(userId, target),
                learningPathService.nextFor(userId),
                nextReview(userId),
                LearningSummaryResponse.ExplainableFlowsResponse.of(explained),
                mapper.findQuizAccuracySince(userId, since),
                mapper.findReviewRetentionSince(userId, since),
                calendar.freezesLeft());
    }

    private LearningSummaryResponse.NextReviewResponse nextReview(long userId) {
        var next = reviewPlanService.findNextReview(userId);
        return next == null
                ? null
                : new LearningSummaryResponse.NextReviewResponse(next.date(), next.count());
    }

    /** 내가 만난 능력단위마다 학습 진척 (K-2b AC1·AC2). 진척 낮은 순, 같으면 오답 노트 문항 많은 순, 같으면 코드 순이다. */
    @Transactional(readOnly = true)
    public List<NcsProgressResponse> getNcsProgress(long userId) {
        return mapper.findNcsProgress(userId).stream()
                .map(NcsProgressResponse::from)
                .sorted(
                        Comparator.comparingInt(NcsProgressResponse::progress)
                                .thenComparing(
                                        Comparator.comparingLong(
                                                        NcsProgressResponse::wrongNoteCount)
                                                .reversed())
                                .thenComparing(NcsProgressResponse::code))
                .toList();
    }
}
