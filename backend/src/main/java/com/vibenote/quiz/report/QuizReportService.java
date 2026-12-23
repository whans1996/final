package com.vibenote.quiz.report;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.quiz.report.dto.AdminQuizReportResponse;
import com.vibenote.quiz.report.dto.QuizReportRequest;
import com.vibenote.quiz.report.dto.QuizReportResponse;
import com.vibenote.team.TeamAnalysisAccess;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 퀴즈 문항 신고와 관리자 처리 (UC-2 R1·R2). 인정하면 문항이 무효·숨김이 되어 모든 사람의 퀴즈·오답 노트·학습함·정답률·오답 복습 판정에서 빠진다 (숨김 문항
 * 규칙, WP-7 AC19).
 */
@Service
public class QuizReportService {

    /** 관리자 목록에 보이는 최근 설명 수. */
    static final int COMMENTS = 3;

    private final QuizReportMapper mapper;
    private final TeamAnalysisAccess teamAnalysisAccess;
    private final Clock clock;

    public QuizReportService(
            QuizReportMapper mapper, TeamAnalysisAccess teamAnalysisAccess, Clock clock) {
        this.mapper = mapper;
        this.teamAnalysisAccess = teamAnalysisAccess;
        this.clock = clock;
    }

    /**
     * @param report 저장한 신고
     * @param created 새로 만든 신고면 true, 처리 전 신고를 고쳤으면 false
     */
    public record Saved(QuizReportResponse report, boolean created) {}

    /**
     * 볼 수 있는 문항(내 분석, 나에게 공유된 팀 분석)을 신고한다. 한 사람이 한 문항에 하나이고, 처리 전이면 사유·설명을 바꾼다.
     *
     * @throws BusinessException QUIZ_404 없거나 볼 수 없는 문항, QUIZ_003 이미 처리된 신고
     */
    @Transactional
    public Saved report(long userId, long questionId, QuizReportRequest request) {
        mapper.findQuestionAccess(questionId)
                .filter(
                        a ->
                                a.ownerId() == userId
                                        || teamAnalysisAccess.isSharedWith(userId, a.analysisId()))
                .orElseThrow(() -> new BusinessException(ErrorCode.QUIZ_404));
        QuizReportReason reason = QuizReportReason.valueOf(request.reason());
        String comment = comment(request.comment());
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        var mine = mapper.findMine(userId, questionId);
        boolean created = mine.isEmpty();
        if (created) {
            try {
                mapper.insert(userId, questionId, reason, comment, now);
            } catch (DuplicateKeyException e) {
                // 같은 사람의 동시 요청(탭 두 개·재시도)이 먼저 넣었다: 그 신고를 고치는 것으로 본다 (UC-2 리뷰)
                created = false;
                mine = mapper.lockMine(userId, questionId);
            }
        }
        if (!created
                && (mine.isEmpty()
                        || mine.get().status() != QuizReportStatus.OPEN
                        || mapper.updateOpen(mine.get().id(), reason, comment, now) == 0)) {
            throw new BusinessException(ErrorCode.QUIZ_003);
        }
        QuizReport saved =
                mapper.findMine(userId, questionId)
                        .orElseThrow(() -> new IllegalStateException("저장한 신고 없음: " + questionId));
        return new Saved(QuizReportResponse.from(saved), created);
    }

    /** 그 상태의 신고가 있는 문항 (최근 신고 순, UC-2 AC9). */
    @Transactional(readOnly = true)
    public PageResponse<AdminQuizReportResponse> list(QuizReportStatus status, PageQuery page) {
        List<ReportedQuestion> questions =
                mapper.findReportedQuestions(status, page.size(), page.offset());
        long total = mapper.countReportedQuestions(status);
        if (questions.isEmpty()) {
            return PageResponse.of(List.of(), page, total);
        }
        Map<Long, List<QuizReport>> reports = new LinkedHashMap<>();
        for (QuizReport r :
                mapper.findReports(
                        status, questions.stream().map(ReportedQuestion::questionId).toList())) {
            reports.computeIfAbsent(r.questionId(), k -> new ArrayList<>()).add(r);
        }
        List<AdminQuizReportResponse> items =
                questions.stream()
                        .map(q -> item(q, reports.getOrDefault(q.questionId(), List.of()), status))
                        .toList();
        return PageResponse.of(items, page, total);
    }

    /**
     * 열린 신고를 모두 인정하고 문항을 무효·숨김으로 한다 (UC-2 AC10).
     *
     * @throws BusinessException QUIZ_002 열린 신고 없음
     */
    @Transactional
    public void accept(long questionId) {
        LocalDateTime now = resolve(questionId, QuizReportStatus.ACCEPTED);
        mapper.invalidateQuestion(questionId, now);
    }

    /**
     * 열린 신고를 모두 기각한다 (UC-2 AC11). 문항은 그대로다.
     *
     * @throws BusinessException QUIZ_002 열린 신고 없음
     */
    @Transactional
    public void reject(long questionId) {
        resolve(questionId, QuizReportStatus.REJECTED);
    }

    private LocalDateTime resolve(long questionId, QuizReportStatus status) {
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        if (mapper.resolveOpen(questionId, status, now) == 0) {
            throw new BusinessException(ErrorCode.QUIZ_002);
        }
        return now;
    }

    private static AdminQuizReportResponse item(
            ReportedQuestion q, List<QuizReport> reports, QuizReportStatus status) {
        Map<String, Integer> reasons = new LinkedHashMap<>();
        for (QuizReportReason r : QuizReportReason.values()) {
            int count = (int) reports.stream().filter(x -> x.reason() == r).count();
            if (count > 0) {
                reasons.put(r.name(), count);
            }
        }
        List<String> comments =
                reports.stream()
                        .map(QuizReport::comment)
                        .filter(c -> c != null && !c.isBlank())
                        .limit(COMMENTS)
                        .toList();
        return new AdminQuizReportResponse(
                q.questionId(),
                q.analysisId(),
                q.type() == null ? "MCQ" : q.type().name(),
                q.question(),
                List.of(q.choices()),
                q.answerIndex(),
                q.code(),
                q.explanation(),
                q.evidence() == null
                        ? null
                        : new AdminQuizReportResponse.EvidenceResponse(
                                q.evidence().path(), q.evidence().quote()),
                q.reportCount(),
                reasons,
                comments,
                q.lastReportedAt(),
                status.name());
    }

    /** 앞뒤 공백을 떼고, 비면 null. */
    private static String comment(String value) {
        if (value == null) {
            return null;
        }
        String text = value.strip();
        return text.isEmpty() ? null : text;
    }
}
