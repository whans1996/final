package com.vibenote.learning;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.learning.domain.LearningCounts;
import com.vibenote.learning.dto.ContinueQuizResponse;
import com.vibenote.learning.dto.LearningSummaryResponse;
import com.vibenote.learning.dto.NcsProgressResponse;
import com.vibenote.learning.dto.OnboardingResponse;
import com.vibenote.quiz.WrongNoteService;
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

    private final LearningMapper mapper;
    private final WrongNoteService wrongNoteService;

    public LearningSummaryService(LearningMapper mapper, WrongNoteService wrongNoteService) {
        this.mapper = mapper;
        this.wrongNoteService = wrongNoteService;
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
                        mapper.hasReviewPlan(userId)));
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
