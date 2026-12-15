package com.vibenote.analysis.path;

import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.concept.AnalysisConceptItem;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.common.Level;
import com.vibenote.concept.ConceptPrerequisiteService;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import com.vibenote.concept.dto.PrerequisiteItem;
import com.vibenote.learning.LearningQueryService;
import com.vibenote.learning.domain.ConceptLearningState;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석별 학습 경로 (UC-8 L2). 개념 탭에 보이는 공개 카드(내 코드 개념)와 그 공개 선수 개념(깊이 {@value #MAX_DEPTH}, 가까운 것부터 {@value
 * #MAX_PREREQS}장, 보는 회원이 학습함인 선수는 뺌)을 선수 관계로 위상 정렬한다. LLM을 부르지 않는다.
 */
@Service
public class LearningPathService {

    static final int MAX_DEPTH = 3;
    static final int MAX_PREREQS = 10;

    /** 대시보드 다음 개념을 찾을 최근 완료 분석 수 (UC-8 L3). */
    static final int RECENT_ANALYSES = 5;

    private final AnalysisConceptService analysisConceptService;
    private final ConceptPrerequisiteService prerequisiteService;
    private final ConceptQueryService conceptQueryService;
    private final LearningQueryService learningQueryService;
    private final AnalysisMapper analysisMapper;

    public LearningPathService(
            AnalysisConceptService analysisConceptService,
            ConceptPrerequisiteService prerequisiteService,
            ConceptQueryService conceptQueryService,
            LearningQueryService learningQueryService,
            AnalysisMapper analysisMapper) {
        this.analysisConceptService = analysisConceptService;
        this.prerequisiteService = prerequisiteService;
        this.conceptQueryService = conceptQueryService;
        this.learningQueryService = learningQueryService;
        this.analysisMapper = analysisMapper;
    }

    /**
     * 내 최근 완료 분석 {@value #RECENT_ANALYSES}개를 최근 순으로 보며 학습 경로에 다음 개념이 있는 첫 분석의 그 단계 (UC-8 L3). 없으면
     * null.
     */
    @Transactional(readOnly = true)
    public NextConceptResponse nextFor(long userId) {
        AnalysisViewer viewer = AnalysisViewer.member(userId);
        for (Analysis analysis : analysisMapper.findRecentDone(userId, RECENT_ANALYSES)) {
            LearningPathResponse path =
                    plan(
                            userId,
                            analysisConceptService.getConcepts(viewer, analysis.getId()).items());
            if (path.nextConceptId() == null) {
                continue;
            }
            LearningPathStep step =
                    path.steps().stream()
                            .filter(s -> s.concept().id() == path.nextConceptId())
                            .findFirst()
                            .orElseThrow();
            return new NextConceptResponse(
                    analysis.getId(),
                    analysis.getTitle() != null ? analysis.getTitle() : analysis.getProjectName(),
                    step.stage(),
                    step.concept(),
                    step.origin(),
                    step.filePath(),
                    step.lineHint());
        }
        return null;
    }

    /** 볼 수 있는 분석(개념 탭과 같은 규칙)이 아니면 ANALYSIS_404. */
    @Transactional(readOnly = true)
    public LearningPathResponse get(AnalysisViewer viewer, long analysisId) {
        return plan(
                viewer.userId(), analysisConceptService.getConcepts(viewer, analysisId).items());
    }

    /** 개념 탭 항목으로 경로를 만든다 (UC-8 L3 대시보드도 쓴다). */
    @Transactional(readOnly = true)
    public LearningPathResponse plan(Long userId, List<AnalysisConceptItem> items) {
        Map<Long, AnalysisConceptItem> code = new LinkedHashMap<>();
        items.forEach(i -> code.putIfAbsent(i.concept().id(), i));
        if (code.isEmpty()) {
            return new LearningPathResponse(List.of(), null, 0, 0);
        }

        // 선수 개념 넓히기: 가까운 것부터, 학습함인 선수는 넣지 않는다
        Set<Long> added = new LinkedHashSet<>();
        List<Long> frontier = new ArrayList<>(code.keySet());
        for (int depth = 0;
                depth < MAX_DEPTH && !frontier.isEmpty() && added.size() < MAX_PREREQS;
                depth++) {
            List<Long> next = new ArrayList<>();
            Map<Long, List<PrerequisiteItem>> found = prerequisiteService.find(userId, frontier);
            for (Long from : frontier) {
                for (PrerequisiteItem p : found.getOrDefault(from, List.of())) {
                    if (added.size() < MAX_PREREQS
                            && !p.learned()
                            && !code.containsKey(p.id())
                            && added.add(p.id())) {
                        next.add(p.id());
                    }
                }
            }
            frontier = next;
        }

        Map<Long, ConceptSummaryResponse> prereqSummaries =
                conceptQueryService.findPublishedSummaries(List.copyOf(added)).stream()
                        .collect(Collectors.toMap(ConceptSummaryResponse::id, s -> s));
        added.retainAll(prereqSummaries.keySet());

        List<Long> all = new ArrayList<>(code.keySet());
        all.addAll(added);
        // 간선만 쓰므로 학습 상태는 읽지 않는다 (상태는 아래 states 한 번)
        Map<Long, List<Long>> edges =
                prerequisiteService.find(null, all).entrySet().stream()
                        .collect(
                                Collectors.toMap(
                                        Map.Entry::getKey,
                                        e ->
                                                e.getValue().stream()
                                                        .map(PrerequisiteItem::id)
                                                        .toList()));
        Map<Long, ConceptLearningState> states =
                userId == null ? Map.of() : learningQueryService.states(userId, all);

        List<LearningPathPlanner.Node> nodes = new ArrayList<>();
        code.values()
                .forEach(
                        i ->
                                nodes.add(
                                        new LearningPathPlanner.Node(
                                                i.concept().id(),
                                                difficulty(i.concept().difficulty()),
                                                false,
                                                i.concept().name())));
        added.forEach(
                id -> {
                    ConceptSummaryResponse s = prereqSummaries.get(id);
                    nodes.add(
                            new LearningPathPlanner.Node(
                                    id, difficulty(s.difficulty()), true, s.name()));
                });

        List<LearningPathStep> steps = new ArrayList<>();
        for (LearningPathPlanner.Placed p : LearningPathPlanner.plan(nodes, edges)) {
            long id = p.node().id();
            AnalysisConceptItem at = code.get(id);
            steps.add(
                    new LearningPathStep(
                            p.order(),
                            p.stage(),
                            at != null ? "CODE" : "PREREQ",
                            at != null ? at.concept() : prereqSummaries.get(id),
                            at != null ? at.fileId() : null,
                            at != null ? at.filePath() : null,
                            at != null ? at.lineHint() : null,
                            at != null ? at.startLine() : null,
                            at != null ? at.endLine() : null,
                            p.prerequisiteIds(),
                            status(states.get(id))));
        }
        Long next =
                steps.stream()
                        .filter(s -> !"LEARNED".equals(s.status()))
                        .map(s -> s.concept().id())
                        .findFirst()
                        .orElse(null);
        int learned = (int) steps.stream().filter(s -> "LEARNED".equals(s.status())).count();
        return new LearningPathResponse(steps, next, steps.size(), learned);
    }

    private static int difficulty(Level level) {
        return level == null ? Level.JUNIOR.ordinal() : level.ordinal();
    }

    private static String status(ConceptLearningState state) {
        if (state == null) {
            return "TODO";
        }
        if (state.learned()) {
            return "LEARNED";
        }
        return state.read() ? "READ" : "TODO";
    }
}
