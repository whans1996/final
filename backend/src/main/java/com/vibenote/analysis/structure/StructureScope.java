package com.vibenote.analysis.structure;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * 구조 응답 범위 (WP-5 AC15). {@code SELECTED}는 선별 파일만(지금 응답 그대로), {@code ALL}은 인덱스 파일 전체다. 남의 분석은 {@code
 * ALL}이어도 선별 파일만 준다 (WP-1 공개 범위).
 */
public enum StructureScope {
    SELECTED,
    ALL;

    /** 쿼리 값 {@code selected}·{@code all}(대소문자 무시). 없으면 SELECTED, 그 밖이면 null. */
    public static StructureScope parse(String value) {
        if (value == null || value.isBlank()) {
            return SELECTED;
        }
        return switch (value.strip().toLowerCase(Locale.ROOT)) {
            case "selected" -> SELECTED;
            case "all" -> ALL;
            default -> null;
        };
    }

    /**
     * 전체 파일 구조를 상한까지 자른다. 노드가 maxNodes를 넘으면 선별 파일 → 선별 파일과 간선으로 이어진 파일 → 나머지 순, 같은 순위는 경로순으로
     * 남긴다(응답은 fileId 순 그대로). 간선·확인하지 못한 연결은 남긴 노드 사이 것만 두고 간선은 선별 파일 쪽부터 maxEdges까지 남긴다.
     */
    static AnalysisStructureResponse limit(
            AnalysisStructureResponse full, int maxNodes, int maxEdges) {
        List<StructureNode> nodes = full.nodes();
        boolean nodesTruncated = nodes.size() > maxNodes;
        if (nodesTruncated) {
            Set<Long> selected = new HashSet<>();
            nodes.stream().filter(StructureNode::selected).forEach(n -> selected.add(n.fileId()));
            Set<Long> connected = new HashSet<>();
            for (StructureEdge e : full.edges()) {
                if (selected.contains(e.from())) {
                    connected.add(e.to());
                }
                if (selected.contains(e.to())) {
                    connected.add(e.from());
                }
            }
            Set<Long> kept = new HashSet<>();
            nodes.stream()
                    .sorted(
                            Comparator.comparingInt(
                                            (StructureNode n) ->
                                                    selected.contains(n.fileId())
                                                            ? 0
                                                            : connected.contains(n.fileId())
                                                                    ? 1
                                                                    : 2)
                                    .thenComparing(StructureNode::path)
                                    .thenComparingLong(StructureNode::fileId))
                    .limit(Math.max(0, maxNodes))
                    .forEach(n -> kept.add(n.fileId()));
            nodes = nodes.stream().filter(n -> kept.contains(n.fileId())).toList();
        }
        Set<Long> ids = new HashSet<>();
        nodes.forEach(n -> ids.add(n.fileId()));
        List<StructureEdge> edges =
                full.edges().stream()
                        .filter(e -> ids.contains(e.from()) && ids.contains(e.to()))
                        .toList();
        return new AnalysisStructureResponse(
                nodes,
                keepEdges(edges, nodes, Math.max(0, maxEdges)),
                full.unresolved().stream().filter(u -> ids.contains(u.fileId())).toList(),
                full.edgesTruncated() || edges.size() > maxEdges,
                full.unresolvedTruncated(),
                nodesTruncated,
                full.httpCalls(),
                full.budgetExhausted());
    }

    /**
     * 간선이 상한을 넘으면 양 끝이 선별 파일 → 한쪽만 선별 → 나머지 순(같으면 분석기 순서)으로 maxEdges개를 남기고, 응답은 분석기 순서 그대로 둔다.
     * 테스트·문서 파일 사이 간선 때문에 설명한 파일 사이 간선이 잘리지 않게 한다.
     */
    private static List<StructureEdge> keepEdges(
            List<StructureEdge> edges, List<StructureNode> nodes, int maxEdges) {
        if (edges.size() <= maxEdges) {
            return edges;
        }
        Set<Long> selected = new HashSet<>();
        nodes.stream().filter(StructureNode::selected).forEach(n -> selected.add(n.fileId()));
        boolean[] keep = new boolean[edges.size()];
        IntStream.range(0, edges.size())
                .boxed()
                .sorted(
                        Comparator.comparingInt(
                                (Integer k) -> {
                                    StructureEdge e = edges.get(k);
                                    return (selected.contains(e.from()) ? 0 : 1)
                                            + (selected.contains(e.to()) ? 0 : 1);
                                }))
                .limit(maxEdges)
                .forEach(k -> keep[k] = true);
        return IntStream.range(0, edges.size()).filter(k -> keep[k]).mapToObj(edges::get).toList();
    }
}
