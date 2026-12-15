package com.vibenote.quiz.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.vibenote.quiz.report.dto.QuizReportRequest;
import com.vibenote.team.TeamAnalysisAccess;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

/** UC-2 AC7 동시 요청: 같은 사람의 두 번째 요청이 유일 키에 걸려도 500이 아니라 처리 전 신고를 고친 것으로 답한다 (리뷰 권장 1). */
class QuizReportServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 19, 17, 30);

    @Test
    void UC2_AC7_동시_요청이_먼저_넣었으면_그_신고를_고치고_200으로_답한다() {
        QuizReportMapper mapper = mock(QuizReportMapper.class);
        QuizReport existing =
                new QuizReport(
                        5L, 1L, 9L, QuizReportReason.OTHER, null, QuizReportStatus.OPEN, NOW, NOW);
        QuizReport updated =
                new QuizReport(
                        5L,
                        1L,
                        9L,
                        QuizReportReason.WRONG_ANSWER,
                        "정답이 반대",
                        QuizReportStatus.OPEN,
                        NOW,
                        NOW);
        when(mapper.findQuestionAccess(9L)).thenReturn(Optional.of(new QuestionAccess(3L, 1L)));
        when(mapper.findMine(1L, 9L)).thenReturn(Optional.empty(), Optional.of(updated));
        when(mapper.insert(anyLong(), anyLong(), any(), any(), any()))
                .thenThrow(new DuplicateKeyException("uk_quiz_question_reports"));
        when(mapper.lockMine(1L, 9L)).thenReturn(Optional.of(existing));
        when(mapper.updateOpen(eq(5L), eq(QuizReportReason.WRONG_ANSWER), any(), any()))
                .thenReturn(1);
        Clock clock = Clock.fixed(Instant.parse("2026-11-19T08:30:00Z"), ZoneId.of("Asia/Seoul"));
        QuizReportService service =
                new QuizReportService(mapper, mock(TeamAnalysisAccess.class), clock);

        QuizReportService.Saved saved =
                service.report(1L, 9L, new QuizReportRequest("WRONG_ANSWER", "정답이 반대"));

        assertThat(saved.created()).isFalse();
        assertThat(saved.report().reason()).isEqualTo("WRONG_ANSWER");
    }
}
