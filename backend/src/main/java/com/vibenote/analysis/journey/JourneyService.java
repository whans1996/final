package com.vibenote.analysis.journey;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.flow.unit.FlowUnitService;
import com.vibenote.analysis.journey.JourneyMapper.ConceptMark;
import com.vibenote.quiz.QuizStatus;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UX-7 AC49~AC51 학습 길: 읽기(지도 투어·읽는 순서 파일) → 정리(이 분석 개념 카드 읽기) → 풀기(퀴즈) → 말하기(면접 질문 답). 진행은 보는 회원
 * 기준이라 남의 공개·공유 분석을 봐도 원 작성자 진행과 섞이지 않는다. 볼 수 없는 분석이면 ANALYSIS_404.
 */
@Service
public class JourneyService {

    static final int READ_GOAL = 3;
    static final int ORGANIZE_GOAL = 5;
    static final int SPEAK_GOAL = 3;

    private final AnalysisService analysisService;
    private final JourneyMapper mapper;
    private final FlowUnitService flowUnitService;
    private final Clock clock;
    private final int maxQuizRegenerations;

    public JourneyService(
            AnalysisService analysisService,
            JourneyMapper mapper,
            FlowUnitService flowUnitService,
            Clock clock,
            @Value("${quiz.max-regenerations}") int maxQuizRegenerations) {
        this.analysisService = analysisService;
        this.mapper = mapper;
        this.flowUnitService = flowUnitService;
        this.clock = clock;
        this.maxQuizRegenerations = maxQuizRegenerations;
    }

    @Transactional(readOnly = true)
    public JourneyResponse get(AnalysisViewer viewer, long analysisId) {
        long userId = viewer.userId();
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        boolean owner = viewer.isOwnerOf(analysis.getUserId());

        // 읽기
        Map<Long, String> order = readingOrder(analysis.getOverview());
        // 개요는 분석 때 저장한 그대로라, 뒤에 "분석에서 빼기"로 뺀 파일은 읽을 수 없으니 목표·다음 파일에서 뺀다
        order.keySet().retainAll(new HashSet<>(mapper.findSelectedFileIds(analysisId)));
        List<Long> readIds = mapper.findReadFileIds(userId, analysisId);
        Set<Long> readSet = new HashSet<>(readIds);
        // 목표는 읽는 순서 앞 최대 3개(AC49). 뒤쪽 파일을 읽어도 앞 핵심 파일을 건너뛰지 않게 그 3개만 센다 (PR #561 Codex)
        Map<Long, String> goalFiles = new LinkedHashMap<>();
        for (Map.Entry<Long, String> e : order.entrySet()) {
            if (goalFiles.size() >= READ_GOAL) break;
            goalFiles.put(e.getKey(), e.getValue());
        }
        int readInGoal = (int) goalFiles.keySet().stream().filter(readSet::contains).count();
        boolean tourDone = mapper.findTourDoneAt(userId, analysisId) != null;
        int readGoal = goalFiles.size();
        boolean readDone = tourDone && readInGoal >= readGoal;
        JourneyResponse.Read read =
                new JourneyResponse.Read(
                        tourDone, readInGoal, order.size(), readGoal, readIds, readDone);

        // 정리
        List<ConceptMark> concepts = mapper.findConcepts(userId, analysisId);
        int checked = (int) concepts.stream().filter(ConceptMark::read).count();
        int organizeGoal = Math.min(ORGANIZE_GOAL, concepts.size());
        boolean organizeDone = checked >= organizeGoal;
        JourneyResponse.Organize organize =
                new JourneyResponse.Organize(checked, organizeGoal, concepts.size(), organizeDone);

        // 풀기 (분석 결과 화면의 퀴즈 탭은 주인만 연다. 공개 분석 방문자에게 풀 수 없는 퀴즈를 다음 할 일로 두지 않는다)
        int total = owner ? mapper.countQuizQuestions(analysisId) : 0;
        boolean submitted = total > 0 && mapper.hasFullAttempt(userId, analysisId);
        // TR-1 AC5 (#559): 생성이 실패해 문항이 0개면 끝난 것으로 보지 않는다. 다시 만들 횟수가 남았으면 다음 할 일로 둔다
        boolean quizFailed = owner && total == 0 && analysis.getQuizStatus() == QuizStatus.FAILED;
        int retryLeft =
                quizFailed
                        ? Math.max(0, maxQuizRegenerations - analysis.getQuizRegenerationsUsed())
                        : 0;
        JourneyResponse.Solve solve =
                new JourneyResponse.Solve(
                        total == 0 ? 0 : mapper.countAnsweredQuestions(userId, analysisId),
                        total,
                        submitted,
                        owner,
                        quizFailed,
                        retryLeft,
                        !owner || submitted || (total == 0 && !quizFailed));

        // 말하기 (면접 질문은 분석 주인만 쓴다)
        int questions = owner ? mapper.countInterviewQuestions(analysisId) : 0;
        int spoken = owner && questions > 0 ? mapper.countAnsweredInterview(userId, analysisId) : 0;
        int speakGoal = owner ? SPEAK_GOAL : 0;
        boolean speakDone = !owner || (questions > 0 && spoken >= Math.min(SPEAK_GOAL, questions));
        JourneyResponse.Speak speak =
                new JourneyResponse.Speak(spoken, speakGoal, questions, owner, speakDone);

        // UX-8a AC20: 흐름 화면(ui=FLOW_UNITS)이고 주인이면 첫 미완료 흐름을 다음 할 일로 둔다. 흐름이 없거나 다 끝났으면 지금 그대로
        JourneyResponse.Next next =
                flowUnitService
                        .firstOpenUnit(viewer, analysis)
                        .map(u -> JourneyResponse.Next.flowUnit(u.id(), u.title(), u.nextStage()))
                        .orElseGet(
                                () ->
                                        next(
                                                read, goalFiles, readSet, organize, concepts, solve,
                                                speak));
        return new JourneyResponse(read, organize, solve, speak, next);
    }

    /** 다음 할 일: 앞 단계부터 마치지 않은 첫 단계의 첫 대상 */
    private static JourneyResponse.Next next(
            JourneyResponse.Read read,
            Map<Long, String> order,
            Set<Long> readSet,
            JourneyResponse.Organize organize,
            List<ConceptMark> concepts,
            JourneyResponse.Solve solve,
            JourneyResponse.Speak speak) {
        if (!read.tourDone()) return new JourneyResponse.Next("TOUR", null, null);
        if (!read.done()) {
            for (Map.Entry<Long, String> e : order.entrySet()) {
                if (!readSet.contains(e.getKey())) {
                    return new JourneyResponse.Next("FILE", e.getKey(), e.getValue());
                }
            }
        }
        if (!organize.done()) {
            for (ConceptMark c : concepts) {
                if (!c.read()) return new JourneyResponse.Next("CONCEPT", c.conceptId(), c.name());
            }
        }
        // 실패한 퀴즈는 다시 만들 수 있을 때만 다음 할 일로 두고, 횟수를 다 썼으면 여정을 막지 않고 넘긴다 (TR-1 AC5)
        if (!solve.done() && !solve.failed()) return new JourneyResponse.Next("QUIZ", null, null);
        if (solve.failed() && solve.retryLeft() > 0) {
            return new JourneyResponse.Next("QUIZ_FAILED", null, null);
        }
        if (!speak.done()) return new JourneyResponse.Next("INTERVIEW", null, null);
        return new JourneyResponse.Next("DONE", null, null);
    }

    private static Map<Long, String> readingOrder(AnalysisOverview overview) {
        Map<Long, String> order = new LinkedHashMap<>();
        if (overview == null || overview.readingOrder() == null) return order;
        for (AnalysisOverview.ReadingStep step : overview.readingOrder()) {
            if (step != null && step.fileId() != null)
                order.putIfAbsent(step.fileId(), step.path());
        }
        return order;
    }

    /** AC50 투어 완료 (멱등). 볼 수 없는 분석이면 ANALYSIS_404 */
    @Transactional
    public JourneyResponse markTour(AnalysisViewer viewer, long analysisId) {
        analysisService.checkViewable(viewer, analysisId);
        mapper.markTour(viewer.userId(), analysisId, LocalDateTime.now(clock));
        return get(viewer, analysisId);
    }

    /** AC50 파일 읽음·취소 (멱등). 볼 수 없는 파일이면 ANALYSIS_404·ANALYSIS_001 */
    @Transactional
    public JourneyResponse markFile(
            AnalysisViewer viewer, long analysisId, long fileId, boolean read) {
        analysisService.findViewableFile(viewer, analysisId, fileId);
        long userId = viewer.userId();
        if (read) mapper.markFileRead(userId, analysisId, fileId, LocalDateTime.now(clock));
        else mapper.unmarkFileRead(userId, fileId);
        return get(viewer, analysisId);
    }
}
