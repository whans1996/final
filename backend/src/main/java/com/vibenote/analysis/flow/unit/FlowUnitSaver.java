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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 생성한 흐름 단원을 한 트랜잭션으로 저장한다 (UX-8a AC4~AC8·AC17): 아직 다 만들지 못한 이전 흐름만 지우고(문항·질문·읽음은 FK로 함께, 다 만든 흐름은
 * 풀이·면접 답이 사라지지 않게 남긴다) 흐름 행 → 확인 문항(지금 퀴즈에 덧붙임) → 면접 질문. 전체 실행의 결과 저장 트랜잭션 안에서 부른다 (실행이 아직
 * RUNNING일 때만).
 *
 * <p>흐름 내 말로 설명은 FK가 SET NULL이라 행은 남지만 단원과 끊긴다. 같은 method·path로 다시 생긴 단원에 다시 이어, 통과한 설명이 대시보드 주
 * 지표(FR-1g AC78)와 단원 진행에서 빠지지 않게 한다 (이슈 581). 사라진 경로의 설명은 끊긴 채로 둔다.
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

    /** 남긴 흐름과 새로 저장한 흐름을 더한 수. */
    @Transactional
    public int save(long analysisId, FlowUnitGenerator.Result result, Map<Long, String> contents) {
        Map<String, List<Long>> explanations =
                mapper.findRouteExplanationLinks(analysisId).stream()
                        .collect(
                                Collectors.groupingBy(
                                        l -> routeKey(l.method(), l.path()),
                                        Collectors.mapping(
                                                FlowUnitMapper.ExplanationLink::id,
                                                Collectors.toList())));
        Set<String> picked =
                result.flows().stream()
                        .map(g -> routeKey(g.route().method(), g.route().path()))
                        .collect(Collectors.toSet());
        Map<String, FlowUnitMapper.CompletedUnit> kept = new HashMap<>();
        Set<Long> keepIds = new HashSet<>();
        Set<Integer> usedNos = new HashSet<>();
        for (FlowUnitMapper.CompletedUnit u : mapper.findCompletedRouteUnits(analysisId)) {
            String key = routeKey(u.method(), u.path());
            boolean first = picked.contains(key) && kept.putIfAbsent(key, u) == null;
            // 이번에 고르지 않은 흐름이라도 회원이 푼 답이 있으면 지우지 않는다
            if (first || u.used()) {
                keepIds.add(u.id());
                usedNos.add(u.no());
            }
        }
        mapper.deleteUnits(analysisId, keepIds);
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        List<FlowCheckBuilder.Unit> saved = new ArrayList<>();
        List<FlowInterviewQuestion> interview = new ArrayList<>();
        int no = 1;
        for (FlowUnitGenerator.Generated g : result.flows()) {
            if (kept.remove(routeKey(g.route().method(), g.route().path())) != null) {
                continue; // 이미 다 만든 단원은 그대로 둔다
            }
            while (!usedNos.add(no)) {
                no++; // uk_analysis_flow_units_no: 남긴 단원의 번호를 피한다
            }
            FlowUnitDraft d = g.draft();
            List<FlowUnitStep> steps =
                    g.route().steps().stream()
                            .map(s -> FlowUnitStep.of(s, d == null ? null : d.why().get(s.order())))
                            .toList();
            NewFlowUnit unit =
                    new NewFlowUnit(
                            analysisId,
                            no,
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
            // 같은 method·path가 둘이면 앞 번호 단원에만 잇는다
            List<Long> linked = explanations.remove(routeKey(g.route().method(), g.route().path()));
            if (linked != null) {
                mapper.relinkExplanations(unit.getId(), linked);
            }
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
        return keepIds.size() + saved.size();
    }

    /** 다시 만들기 앞뒤로 같은 흐름인지 가리는 키. method에는 공백이 없다. */
    private static String routeKey(String method, String path) {
        return method + " " + path;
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
