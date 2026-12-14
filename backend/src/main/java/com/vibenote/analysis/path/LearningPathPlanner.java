package com.vibenote.analysis.path;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * 학습 경로 순서 (UC-8 L2). DB·LLM 없이 노드와 선수 간선만으로 위상 정렬한다. 동시에 놓을 수 있는 카드는 난이도 → 선수 개념 먼저 → 이름 → id 순이고,
 * 단계는 대상 안 선수 단계의 최댓값 + 1이다. 순환이 남으면 고리 안의 카드 하나(같은 순서로 첫 카드)를 놓아 끊는다. 고리에 막혀 있을 뿐인 카드는 고리가 풀린 뒤에
 * 놓인다.
 */
final class LearningPathPlanner {

    private LearningPathPlanner() {}

    /**
     * @param id 카드 id
     * @param difficulty 난이도 순번 (입문 0 · 주니어 1 · 숙련 2)
     * @param prereq 선수 개념으로 들어온 카드인지 (내 코드 개념이면 false)
     */
    record Node(long id, int difficulty, boolean prereq, String name) {}

    /** 놓인 순서·단계·대상 안 선수 id. */
    record Placed(Node node, int order, int stage, List<Long> prerequisiteIds) {}

    private static final Comparator<Node> TIE =
            Comparator.comparingInt(Node::difficulty)
                    .thenComparing(n -> n.prereq() ? 0 : 1)
                    .thenComparing(Node::name, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparingLong(Node::id);

    /**
     * @param nodes 대상 카드 (중복 id 없음)
     * @param prereqs 카드 id → 선수 카드 id (대상 밖 id는 무시)
     */
    static List<Placed> plan(List<Node> nodes, Map<Long, ? extends Iterable<Long>> prereqs) {
        Map<Long, Node> byId = new LinkedHashMap<>();
        nodes.forEach(n -> byId.putIfAbsent(n.id(), n));
        Map<Long, Set<Long>> before = new HashMap<>();
        Map<Long, List<Long>> after = new HashMap<>();
        for (Node n : byId.values()) {
            Set<Long> in = new LinkedHashSet<>();
            Iterable<Long> ps = prereqs.get(n.id());
            if (ps != null) {
                for (Long p : ps) {
                    if (p != null && p != n.id() && byId.containsKey(p)) {
                        in.add(p);
                    }
                }
            }
            before.put(n.id(), in);
            in.forEach(p -> after.computeIfAbsent(p, k -> new ArrayList<>()).add(n.id()));
        }

        Map<Long, Integer> remaining = new HashMap<>();
        PriorityQueue<Node> ready = new PriorityQueue<>(TIE);
        for (Node n : byId.values()) {
            remaining.put(n.id(), before.get(n.id()).size());
            if (before.get(n.id()).isEmpty()) {
                ready.add(n);
            }
        }
        Map<Long, Integer> stage = new HashMap<>();
        List<Placed> result = new ArrayList<>();
        while (result.size() < byId.size()) {
            if (ready.isEmpty()) {
                // 순환: 고리 안의 안 놓인 카드 중 같은 순서로 첫 카드를 놓아 끊는다 (없으면 안 놓인 카드 중 첫 카드)
                List<Node> unplaced =
                        byId.values().stream().filter(n -> !stage.containsKey(n.id())).toList();
                unplaced.stream()
                        .filter(n -> onCycle(n.id(), before, stage))
                        .min(TIE)
                        .or(() -> unplaced.stream().min(TIE))
                        .ifPresent(ready::add);
            }
            Node n = ready.poll();
            if (stage.containsKey(n.id())) {
                continue;
            }
            int s =
                    1
                            + before.get(n.id()).stream()
                                    .filter(stage::containsKey)
                                    .mapToInt(stage::get)
                                    .max()
                                    .orElse(0);
            stage.put(n.id(), s);
            result.add(new Placed(n, result.size() + 1, s, List.copyOf(before.get(n.id()))));
            for (Long next : after.getOrDefault(n.id(), List.of())) {
                int left = remaining.merge(next, -1, Integer::sum);
                if (left == 0 && !stage.containsKey(next)) {
                    ready.add(byId.get(next));
                }
            }
        }
        return result;
    }

    /** 안 놓인 선수를 거슬러 올라가 start로 돌아오면 고리 안의 카드다. */
    private static boolean onCycle(
            long start, Map<Long, Set<Long>> before, Map<Long, Integer> stage) {
        Deque<Long> stack = new ArrayDeque<>(before.get(start));
        Set<Long> seen = new HashSet<>();
        while (!stack.isEmpty()) {
            long id = stack.pop();
            if (stage.containsKey(id)) {
                continue;
            }
            if (id == start) {
                return true;
            }
            if (seen.add(id)) {
                stack.addAll(before.get(id));
            }
        }
        return false;
    }
}
