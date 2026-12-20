package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.full.RouteStep;
import com.vibenote.interview.FlowInterviewQuestion;
import com.vibenote.interview.InterviewEvidence;
import com.vibenote.interview.InterviewService;
import com.vibenote.quiz.QuizSaveService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 생성한 흐름 단원을 한 트랜잭션으로 저장한다 (UX-8a AC4~AC8·AC17): 이전 흐름을 지우고(문항·질문·읽음은 FK로 함께) 흐름 행 → 확인 문항(지금 퀴즈에
 * 덧붙임) → 면접 질문. 전체 실행의 결과 저장 트랜잭션 안에서 부른다 (실행이 아직 RUNNING일 때만).
 */
@Service
public class FlowUnitSaver {

    /** 흐름당 면접 질문 수 (AC4). */
    static final int INTERVIEW_PER_FLOW = 2;

    private final FlowUnitMapper mapper;
    private final QuizSaveService quizSaveService;
    private final InterviewService interviewService;
    private final Clock clock;

    FlowUnitSaver(
            FlowUnitMapper mapper,
            QuizSaveService quizSaveService,
            InterviewService interviewService,
            Clock clock) {
        this.mapper = mapper;
        this.quizSaveService = quizSaveService;
        this.interviewService = interviewService;
        this.clock = clock;
    }

    /** 저장한 흐름 수. */
    @Transactional
    public int save(long analysisId, FlowUnitGenerator.Result result, Map<Long, String> contents) {
        mapper.deleteUnits(analysisId);
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        List<FlowCheckBuilder.Unit> saved = new ArrayList<>();
        List<FlowInterviewQuestion> interview = new ArrayList<>();
        int no = 1;
        for (FlowUnitGenerator.Generated g : result.flows()) {
            FlowUnitDraft d = g.draft();
            List<FlowUnitStep> steps =
                    g.route().steps().stream()
                            .map(s -> FlowUnitStep.of(s, d == null ? null : d.why().get(s.order())))
                            .toList();
            NewFlowUnit unit =
                    new NewFlowUnit(
                            analysisId,
                            no++,
                            g.route().method(),
                            g.route().path(),
                            title(g),
                            d == null ? null : d.oneLine(),
                            FlowUnitJson.write(steps),
                            g.grounded(),
                            FlowUnitGenerator.PROMPT_VERSION,
                            result.model(),
                            now);
            mapper.insertUnit(unit);
            saved.add(new FlowCheckBuilder.Unit(unit.getId(), g.route().steps(), d));
            if (d != null) {
                d.interview().stream()
                        .limit(INTERVIEW_PER_FLOW)
                        .forEach(
                                q ->
                                        interview.add(
                                                question(unit.getId(), d, q, g.route().steps())));
            }
        }
        quizSaveService.appendFlow(analysisId, FlowCheckBuilder.build(saved, contents));
        interviewService.attachFlowQuestions(analysisId, interview);
        return saved.size();
    }

    /** 초안 이름, 없으면 {@code METHOD path} (AC5). */
    static String title(FlowUnitGenerator.Generated g) {
        if (g.draft() != null) {
            return g.draft().title();
        }
        return FlowUnitGenerator.clip(g.route().method() + " " + g.route().path(), 60);
    }

    /** 근거는 질문이 다루는 단계 중 줄 범위가 있는 것 1~3개, 없으면 줄 범위가 있는 첫 단계 (AC17). */
    static FlowInterviewQuestion question(
            long unitId, FlowUnitDraft d, FlowUnitDraft.Interview q, List<RouteStep> steps) {
        List<InterviewEvidence> evidence = new ArrayList<>();
        for (Integer order : q.stepOrders()) {
            steps.stream()
                    .filter(s -> s.order() == order && s.startLine() != null && s.endLine() != null)
                    .findFirst()
                    .ifPresent(s -> evidence.add(evidence(s)));
        }
        if (evidence.isEmpty()) {
            steps.stream()
                    .filter(s -> s.startLine() != null && s.endLine() != null)
                    .findFirst()
                    .or(() -> steps.stream().findFirst())
                    .ifPresent(s -> evidence.add(evidence(s)));
        }
        List<String> keyPoints =
                q.keyPoints().isEmpty()
                        ? List.of(d.oneLine() == null ? d.title() : d.oneLine())
                        : q.keyPoints();
        return new FlowInterviewQuestion(
                0,
                unitId,
                q.question(),
                keyPoints,
                evidence.stream().limit(3).toList(),
                q.stepOrders());
    }

    private static InterviewEvidence evidence(RouteStep s) {
        int start = s.startLine() == null ? 1 : s.startLine();
        int end = s.endLine() == null ? start : s.endLine();
        return new InterviewEvidence(s.fileId(), s.path(), start, end);
    }
}
