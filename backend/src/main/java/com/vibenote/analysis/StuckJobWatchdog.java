package com.vibenote.analysis;

import com.vibenote.analysis.concept.ConceptRerunService;
import com.vibenote.analysis.explain.FileExplainRequestService;
import com.vibenote.analysis.flow.FlowService;
import com.vibenote.analysis.full.FullRunService;
import com.vibenote.analysis.level.LevelRunService;
import com.vibenote.analysis.qa.CodeQuestionSaveService;
import com.vibenote.concept.selfexplain.SelfExplanationSaveService;
import com.vibenote.coverletter.CoverLetterSaveService;
import com.vibenote.interview.InterviewFeedbackSaveService;
import com.vibenote.interview.InterviewSaveService;
import com.vibenote.interview.PitchSaveService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.function.IntSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 멈춘 작업 감시 (WP-2 AC25, N3). 서버가 살아 있는데 작업 스레드가 LLM·저장소 응답을 기다리다 멈추면 기동 때 복구({@link
 * AnalysisRecovery})로는 풀리지 않으므로, 일정 시간보다 오래 진행 중인 작업을 주기적으로 FAILED·ANALYSIS_500으로 바꾼다.
 *
 * <p>재시작 복구와 같은 SQL에 "이 시각보다 오래된 것만" 조건을 더해 쓴다. 늦게 끝난 작업 스레드의 결과 저장은 진행 중일 때만 쓰는 조건부 갱신이라 0행이 되고
 * FAILED가 남는다 (AC26). 대기열을 거치는 작업은 실행기에서 시작한 시각부터 재고 대기 중인 것은 건드리지 않는다 (UC-1 S1·S2·S5, 대기열의 QUEUED
 * 분석·시작 전 작업은 재시작 복구만 실패시킨다).
 *
 * <p>항목마다 따로 실행해 하나가 실패해도 나머지는 정리한다.
 */
@Component
public class StuckJobWatchdog {

    static final String STUCK_MESSAGE = "작업이 너무 오래 걸려 중단했습니다. 다시 요청해 주세요.";

    private static final Logger log = LoggerFactory.getLogger(StuckJobWatchdog.class);

    private final StuckJobProperties properties;
    private final AnalysisService analysisService;
    private final FlowService flowService;
    private final InterviewSaveService interviewSaveService;
    private final InterviewFeedbackSaveService feedbackSaveService;
    private final PitchSaveService pitchSaveService;
    private final FileExplainRequestService fileExplainRequestService;
    private final LevelRunService levelRunService;
    private final CoverLetterSaveService coverLetterSaveService;
    private final SelfExplanationSaveService selfExplanationSaveService;
    private final CodeQuestionSaveService codeQuestionSaveService;
    private final ConceptRerunService conceptRerunService;
    private final FullRunService fullRunService;
    private final Clock clock;

    StuckJobWatchdog(
            StuckJobProperties properties,
            AnalysisService analysisService,
            FlowService flowService,
            InterviewSaveService interviewSaveService,
            InterviewFeedbackSaveService feedbackSaveService,
            PitchSaveService pitchSaveService,
            FileExplainRequestService fileExplainRequestService,
            LevelRunService levelRunService,
            CoverLetterSaveService coverLetterSaveService,
            SelfExplanationSaveService selfExplanationSaveService,
            CodeQuestionSaveService codeQuestionSaveService,
            ConceptRerunService conceptRerunService,
            FullRunService fullRunService,
            Clock clock) {
        this.properties = properties;
        this.analysisService = analysisService;
        this.flowService = flowService;
        this.interviewSaveService = interviewSaveService;
        this.feedbackSaveService = feedbackSaveService;
        this.pitchSaveService = pitchSaveService;
        this.fileExplainRequestService = fileExplainRequestService;
        this.levelRunService = levelRunService;
        this.coverLetterSaveService = coverLetterSaveService;
        this.selfExplanationSaveService = selfExplanationSaveService;
        this.codeQuestionSaveService = codeQuestionSaveService;
        this.conceptRerunService = conceptRerunService;
        this.fullRunService = fullRunService;
        this.clock = clock;
    }

    @Scheduled(cron = "${jobs.stuck.cron:0 */5 * * * *}", zone = "Asia/Seoul")
    public void sweep() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime longBefore = now.minus(properties.analysis());
        LocalDateTime taskBefore = now.minus(properties.task());
        LocalDateTime questionBefore = now.minus(properties.question());
        fail("분석", () -> analysisService.failInterrupted(STUCK_MESSAGE, longBefore));
        fail("수준 전환", () -> levelRunService.failInterrupted(longBefore));
        fail("실행 흐름", () -> flowService.failInterrupted(taskBefore));
        fail("면접 질문", () -> interviewSaveService.failInterrupted(taskBefore));
        fail("면접 답 피드백", () -> feedbackSaveService.failInterrupted(taskBefore));
        fail("소개 자료", () -> pitchSaveService.failInterrupted(taskBefore));
        fail("파일 설명", () -> fileExplainRequestService.failInterrupted(taskBefore));
        fail("자소서 검증", () -> coverLetterSaveService.failInterrupted(taskBefore));
        fail("설명 피드백", () -> selfExplanationSaveService.failInterrupted(taskBefore));
        // O-1a AC7 (#446): 코드 질문은 FAILED로 바꾸고 사용 기록을 지워 하루 횟수를 돌려준다
        // UC-1 S5: 개념 다시 뽑기·퀴즈 재생성도 시작한 뒤 오래 멈춘 것만
        fail("개념 다시 뽑기", () -> conceptRerunService.failInterrupted(taskBefore));
        fail("퀴즈 재생성", () -> analysisService.failInterruptedQuizRegenerations(taskBefore));
        fail("코드 질문", () -> codeQuestionSaveService.failInterrupted(questionBefore));
        // AX-1 AC6: 전체 파일 해설은 마지막 진행 뒤 오래 멈춘 것만 (이미 만든 요약은 남긴다)
        LocalDateTime fullRunBefore = now.minus(properties.fullRun());
        fail("모든 파일 해설", () -> fullRunService.failInterrupted(fullRunBefore));
    }

    private void fail(String name, IntSupplier action) {
        try {
            int count = action.getAsInt();
            if (count > 0) {
                log.warn("너무 오래 멈춘 {} {}개를 FAILED로 표시함", name, count);
            }
        } catch (RuntimeException e) {
            log.error("멈춘 {} 정리 실패", name, e);
        }
    }
}
