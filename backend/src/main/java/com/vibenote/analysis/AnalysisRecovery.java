package com.vibenote.analysis;

import com.vibenote.analysis.concept.ConceptRerunService;
import com.vibenote.analysis.explain.FileExplainRequestService;
import com.vibenote.analysis.flow.FlowService;
import com.vibenote.analysis.flow.unit.FlowUnitCustomSaver;
import com.vibenote.analysis.full.FullRunService;
import com.vibenote.analysis.level.LevelRunService;
import com.vibenote.analysis.qa.CodeQuestionSaveService;
import com.vibenote.concept.selfexplain.SelfExplanationSaveService;
import com.vibenote.coverletter.CoverLetterQuestionService;
import com.vibenote.coverletter.CoverLetterSaveService;
import com.vibenote.interview.InterviewFeedbackSaveService;
import com.vibenote.interview.InterviewSaveService;
import com.vibenote.interview.PitchSaveService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

/**
 * 서버가 꺼질 때 진행 중이던 분석은 이어서 실행할 스레드가 없으므로 시작할 때 FAILED로 정리하고 남은 임시 ZIP을 지운다 (F-05a AC11). 생성 중이던 실행
 * 흐름도 FAILED로 정리한다 (F-07 AC11). 재생성 중이던 퀴즈도 FAILED로 정리한다 (L-1a AC8). 생성 중이던 면접 질문도 FAILED로 정리한다
 * (I-1a AC10). 만들던 면접 답 피드백도 FAILED로 정리한다 (I-1b AC11). 수준 전환 작업도 FAILED로 정리해 한도에서 뺀다 (WP-6 AC11).
 * 처리 중이던 자소서 검증도 FAILED로 정리하고 저장하지 않을 원문을 지운다 (WP-9 AC5). 답 생성 중이던 코드 질문도 FAILED로 정리하고 사용 기록을 지운다
 * (O-1a AC7). 서버는 한 대라고 가정한다.
 *
 * <p>ApplicationReadyEvent는 웹 서버가 요청을 받기 시작한 뒤라 그 사이에 들어온 새 분석까지 정리할 수 있다. 그래서 모든 싱글톤을 만든 직후, 웹 서버가
 * 시작되기 전에 실행한다.
 */
@Component
public class AnalysisRecovery implements SmartInitializingSingleton {

    static final String RESTART_MESSAGE = "서버가 다시 시작되어 분석이 중단되었습니다. 다시 요청해 주세요.";

    private static final Logger log = LoggerFactory.getLogger(AnalysisRecovery.class);

    private final AnalysisService analysisService;
    private final AnalysisTempFiles tempFiles;
    private final FlowService flowService;
    private final InterviewSaveService interviewSaveService;
    private final InterviewFeedbackSaveService feedbackSaveService;
    private final PitchSaveService pitchSaveService;
    private final FileExplainRequestService fileExplainRequestService;
    private final LevelRunService levelRunService;
    private final CoverLetterSaveService coverLetterSaveService;
    private final SelfExplanationSaveService selfExplanationSaveService;
    private final ConceptRerunService conceptRerunService;
    private final CodeQuestionSaveService codeQuestionSaveService;
    private final FullRunService fullRunService;
    private final CoverLetterQuestionService coverLetterQuestionService;
    private final FlowUnitCustomSaver flowUnitCustomSaver;

    public AnalysisRecovery(
            AnalysisService analysisService,
            AnalysisTempFiles tempFiles,
            FlowService flowService,
            InterviewSaveService interviewSaveService,
            InterviewFeedbackSaveService feedbackSaveService,
            PitchSaveService pitchSaveService,
            FileExplainRequestService fileExplainRequestService,
            LevelRunService levelRunService,
            CoverLetterSaveService coverLetterSaveService,
            SelfExplanationSaveService selfExplanationSaveService,
            ConceptRerunService conceptRerunService,
            CodeQuestionSaveService codeQuestionSaveService,
            FullRunService fullRunService,
            CoverLetterQuestionService coverLetterQuestionService,
            FlowUnitCustomSaver flowUnitCustomSaver) {
        this.analysisService = analysisService;
        this.tempFiles = tempFiles;
        this.flowService = flowService;
        this.interviewSaveService = interviewSaveService;
        this.feedbackSaveService = feedbackSaveService;
        this.pitchSaveService = pitchSaveService;
        this.fileExplainRequestService = fileExplainRequestService;
        this.levelRunService = levelRunService;
        this.coverLetterSaveService = coverLetterSaveService;
        this.selfExplanationSaveService = selfExplanationSaveService;
        this.conceptRerunService = conceptRerunService;
        this.codeQuestionSaveService = codeQuestionSaveService;
        this.fullRunService = fullRunService;
        this.coverLetterQuestionService = coverLetterQuestionService;
        this.flowUnitCustomSaver = flowUnitCustomSaver;
    }

    @Override
    public void afterSingletonsInstantiated() {
        recover();
    }

    public void recover() {
        int failed = analysisService.failInterrupted(RESTART_MESSAGE);
        if (failed > 0) {
            log.warn("재시작으로 중단된 분석 {}개를 FAILED로 표시함", failed);
        }
        tempFiles.deleteAll();
        int reruns = conceptRerunService.failInterrupted();
        if (reruns > 0) {
            log.warn("재시작으로 중단된 개념 다시 뽑기 {}개를 FAILED로 표시함", reruns);
        }
        int flows = flowService.failInterrupted();
        if (flows > 0) {
            log.warn("재시작으로 중단된 실행 흐름 {}개를 FAILED로 표시함", flows);
        }
        int quizzes = analysisService.failInterruptedQuizRegenerations();
        if (quizzes > 0) {
            log.warn("재시작으로 중단된 퀴즈 재생성 {}개를 FAILED로 표시함", quizzes);
        }
        int interviews = interviewSaveService.failInterrupted();
        if (interviews > 0) {
            log.warn("재시작으로 중단된 면접 질문 {}개를 FAILED로 표시함", interviews);
        }
        int answers = feedbackSaveService.failInterrupted();
        if (answers > 0) {
            log.warn("재시작으로 중단된 면접 답 피드백 {}개를 FAILED로 표시함", answers);
        }
        int pitches = pitchSaveService.failInterrupted();
        if (pitches > 0) {
            log.warn("재시작으로 중단된 소개 자료 {}개를 FAILED로 표시함", pitches);
        }
        int coverLetterQuestions = coverLetterQuestionService.failInterrupted();
        if (coverLetterQuestions > 0) {
            log.warn("재시작으로 중단된 자소서 면접 질문 {}개를 FAILED로 표시함", coverLetterQuestions);
        }
        int customUnits = flowUnitCustomSaver.failInterrupted();
        if (customUnits > 0) {
            log.warn("재시작으로 중단된 선택 단원 {}개를 FAILED로 표시함", customUnits);
        }
        int fileExplains = fileExplainRequestService.failInterrupted();
        if (fileExplains > 0) {
            log.warn("재시작으로 중단된 파일 설명 {}개를 FAILED로 표시함", fileExplains);
        }
        int levelRuns = levelRunService.failInterrupted();
        if (levelRuns > 0) {
            log.warn("재시작으로 중단된 수준 전환 {}개를 FAILED로 표시함", levelRuns);
        }
        // WP-9 AC5: 처리 중이던 자소서 검증은 FAILED로 바꾸고, 원문 저장을 끈 것은 원문을 지운다
        int coverLetters = coverLetterSaveService.failInterrupted();
        if (coverLetters > 0) {
            log.warn("재시작으로 중단된 자소서 검증 {}개를 FAILED로 표시함", coverLetters);
        }
        // WP-7 AC33: 처리 중이던 설명 피드백은 FAILED로 (하루 한도에 세지 않는다)
        int selfExplanations = selfExplanationSaveService.failInterrupted();
        if (selfExplanations > 0) {
            log.warn("재시작으로 중단된 설명 피드백 {}개를 FAILED로 표시함", selfExplanations);
        }
        // O-1a AC7 (#446): 답 생성 중이던 코드 질문은 FAILED로, 사용 기록을 지워 하루 횟수를 돌려준다
        int questions = codeQuestionSaveService.failInterrupted();
        if (questions > 0) {
            log.warn("재시작으로 중단된 코드 질문 {}개를 FAILED로 표시함", questions);
        }
        // AX-1: 진행 중이던 모든 파일 해설은 FAILED·INTERRUPTED (이미 만든 요약은 남고, 주인이 POST /full-run으로 빠진 것만 채운다)
        int fullRuns = fullRunService.failInterrupted();
        if (fullRuns > 0) {
            log.warn("재시작으로 중단된 모든 파일 해설 {}개를 FAILED로 표시함", fullRuns);
        }
    }
}
