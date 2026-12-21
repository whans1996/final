package com.vibenote.team;

import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.InsightFlowExplanation;
import com.vibenote.team.domain.InsightQuestion;
import com.vibenote.team.domain.MemberAnswer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 팀 프로젝트 이해 집계 (FR-1h AC88·AC90·AC95). DB를 보지 않는 순수 계산이다.
 *
 * <p>멤버마다 자기 기준 분석 퀴즈의 가장 최근 풀이(맞힌 문항)와 자기 흐름 단원 설명의 가장 최근 판정(통과)을 모듈 × 영역 칸에 더한다. 문항의 영역은 개념 카드
 * 분류, 없으면 파일 층이고, 흐름 설명은 단계 파일의 층이다. 모듈은 분석이 정한 모듈(AX-1 {@code module_key}), 없으면 파일의 상위 폴더다. 팀 칸은
 * 공개 수준 HIDDEN을 뺀 멤버의 합이고, 합으로 SUMMARY 멤버 한 명의 값을 알아낼 수 있으면 비운다 ({@link TeamTotals}).
 *
 * <p>"설명할 수 있다"(AC95): 그 모듈을 지나는 흐름 설명을 통과했거나, 그 모듈 문항을 하나 이상 맞히고 절반 이상 맞혔다.
 */
final class TeamInsightCalculator {

    /** 계산에 필요한 멤버 정보. */
    record Member(long userId, ShareLevel shareLevel) {}

    /** 맞힌 수·전체 수. */
    static final class Tally {
        int understood;
        int total;

        void add(boolean ok) {
            total++;
            if (ok) understood++;
        }

        void add(Tally other) {
            understood += other.understood;
            total += other.total;
        }

        Integer percent() {
            return total == 0 ? null : (int) Math.round(understood * 100.0 / total);
        }
    }

    /** 칸 열쇠. */
    record Cell(String module, TeamArea area) {}

    /** 멤버 한 명의 모듈 이해. */
    static final class ModuleState {
        final Tally quiz = new Tally();
        boolean flowPassed;

        boolean canExplain() {
            return flowPassed || (quiz.understood >= 1 && quiz.understood * 2 >= quiz.total);
        }
    }

    /** 멤버 한 명의 집계. */
    static final class MemberState {
        final Map<Cell, Tally> cells = new HashMap<>();
        final Map<String, ModuleState> modules = new HashMap<>();

        boolean isEmpty() {
            return cells.isEmpty() && modules.isEmpty();
        }

        Map<TeamArea, Tally> byArea() {
            Map<TeamArea, Tally> map = new EnumMap<>(TeamArea.class);
            cells.forEach((cell, t) -> map.computeIfAbsent(cell.area(), k -> new Tally()).add(t));
            return map;
        }
    }

    /**
     * @param teamCells 팀 칸 (모듈 이름순 → 영역 순서). hidden이면 비어 있다
     * @param explainers 모듈마다 설명할 수 있는 멤버 (HIDDEN 제외). hidden이면 비어 있다
     * @param byUser 멤버마다 집계 (본인 레이더용, HIDDEN 포함)
     */
    record Result(
            Map<Cell, Tally> teamCells,
            int contributorCount,
            boolean hidden,
            Map<String, Set<Long>> explainers,
            Map<Long, MemberState> byUser) {}

    private static final Comparator<Cell> CELL_ORDER =
            Comparator.comparing(Cell::module).thenComparing(Cell::area);

    private TeamInsightCalculator() {}

    static Result calculate(
            List<Member> members,
            Map<Long, BaseAnalysis> baseByUser,
            List<InsightQuestion> questions,
            List<MemberAnswer> answers,
            List<InsightFlowExplanation> flowExplanations,
            Long viewerId) {
        Map<Long, List<InsightQuestion>> questionsByQuiz = firstFilePerQuestion(questions);
        Map<Long, Map<Long, Boolean>> correctByUser = new HashMap<>();
        for (MemberAnswer a : answers) {
            if (a.questionId() == null) continue;
            correctByUser
                    .computeIfAbsent(a.userId(), k -> new HashMap<>())
                    .put(a.questionId(), Boolean.TRUE.equals(a.correct()));
        }
        Map<Long, List<InsightFlowExplanation>> flowByUser = new HashMap<>();
        for (InsightFlowExplanation e : flowExplanations) {
            flowByUser.computeIfAbsent(e.getUserId(), k -> new ArrayList<>()).add(e);
        }

        Map<Long, MemberState> byUser = new HashMap<>();
        for (Member member : members) {
            MemberState state = new MemberState();
            BaseAnalysis base = baseByUser.get(member.userId());
            Map<Long, Boolean> correct = correctByUser.get(member.userId());
            if (base != null && base.getQuizId() != null && correct != null) {
                for (InsightQuestion q :
                        questionsByQuiz.getOrDefault(base.getQuizId(), List.of())) {
                    Boolean ok = correct.get(q.getQuestionId());
                    String module = moduleOf(q.getModuleKey(), q.getPath());
                    if (ok == null || module == null) continue;
                    state.modules.computeIfAbsent(module, k -> new ModuleState()).quiz.add(ok);
                    TeamArea area = TeamArea.fromCategory(q.getCategory());
                    if (area == null) area = TeamArea.fromLayer(q.getLayer());
                    if (area != null) {
                        state.cells
                                .computeIfAbsent(new Cell(module, area), k -> new Tally())
                                .add(ok);
                    }
                }
            }
            if (base != null) {
                addFlow(state, flowByUser.getOrDefault(member.userId(), List.of()));
            }
            byUser.put(member.userId(), state);
        }

        List<Member> contributors =
                members.stream()
                        .filter(m -> m.shareLevel().countsInTeam())
                        .filter(m -> !byUser.get(m.userId()).isEmpty())
                        .toList();
        boolean hidden =
                TeamTotals.reversible(contributors, viewerId, Member::userId, Member::shareLevel);
        Map<Cell, Tally> teamCells = new TreeMap<>(CELL_ORDER);
        Map<String, Set<Long>> explainers = new TreeMap<>();
        if (!hidden) {
            for (Member m : contributors) {
                MemberState state = byUser.get(m.userId());
                state.cells.forEach(
                        (cell, t) -> teamCells.computeIfAbsent(cell, k -> new Tally()).add(t));
                state.modules.forEach(
                        (module, ms) -> {
                            Set<Long> set =
                                    explainers.computeIfAbsent(module, k -> new HashSet<>());
                            if (ms.canExplain()) set.add(m.userId());
                        });
            }
        }
        return new Result(teamCells, contributors.size(), hidden, explainers, byUser);
    }

    /** 흐름 단원 하나의 설명 판정을 그 단계들이 지나는 (모듈, 영역) 칸마다 한 번씩 더한다. */
    private static void addFlow(MemberState state, List<InsightFlowExplanation> rows) {
        Map<Long, List<InsightFlowExplanation>> byUnit = new LinkedHashMap<>();
        for (InsightFlowExplanation e : rows) {
            byUnit.computeIfAbsent(e.getFlowUnitId(), k -> new ArrayList<>()).add(e);
        }
        for (List<InsightFlowExplanation> steps : byUnit.values()) {
            boolean ok = Boolean.TRUE.equals(steps.get(0).getPassed());
            Set<Cell> cells = new HashSet<>();
            Set<String> modules = new HashSet<>();
            for (InsightFlowExplanation s : steps) {
                String module = moduleOf(s.getModuleKey(), s.getPath());
                if (module == null) continue;
                modules.add(module);
                TeamArea area = TeamArea.fromLayer(s.getLayer());
                if (area != null) cells.add(new Cell(module, area));
            }
            for (Cell cell : cells) {
                state.cells.computeIfAbsent(cell, k -> new Tally()).add(ok);
            }
            for (String module : modules) {
                ModuleState ms = state.modules.computeIfAbsent(module, k -> new ModuleState());
                if (ok) ms.flowPassed = true;
            }
        }
    }

    /** 문항마다 첫 파일 행만 남긴다 (개념이 파일 여럿에 연결되면 행이 여럿이다). */
    private static Map<Long, List<InsightQuestion>> firstFilePerQuestion(
            List<InsightQuestion> questions) {
        Map<Long, List<InsightQuestion>> byQuiz = new HashMap<>();
        Set<Long> seen = new HashSet<>();
        for (InsightQuestion q : questions) {
            if (!seen.add(q.getQuestionId())) continue;
            byQuiz.computeIfAbsent(q.getQuizId(), k -> new ArrayList<>()).add(q);
        }
        return byQuiz;
    }

    /** 분석이 정한 모듈, 없으면 파일의 상위 폴더 (루트 파일은 "/"). 경로가 없으면 null. */
    static String moduleOf(String moduleKey, String path) {
        if (moduleKey != null && !moduleKey.isBlank()) return moduleKey;
        if (path == null || path.isBlank()) return null;
        int slash = path.lastIndexOf('/');
        return slash <= 0 ? "/" : path.substring(0, slash);
    }
}
