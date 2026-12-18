package com.vibenote.analysis.structure;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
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
            Comparator<StructureNode> byPath =
                    Comparator.comparing(StructureNode::path)
                            .thenComparingLong(StructureNode::fileId);
            List<StructureNode> ordered = new ArrayList<>();
            List<StructureNode> rest = new ArrayList<>();
            nodes.stream()
                    .filter(n -> selected.contains(n.fileId()))
                    .sorted(byPath)
                    .forEach(ordered::add);
            nodes.stream()
                    .filter(n -> !selected.contains(n.fileId()) && connected.contains(n.fileId()))
                    .sorted(byPath)
                    .forEach(ordered::add);
            nodes.stream()
                    .filter(n -> !selected.contains(n.fileId()) && !connected.contains(n.fileId()))
                    .sorted(byPath)
                    .forEach(rest::add);
            ordered.addAll(byLayer(rest));
            Set<Long> kept = new HashSet<>();
            ordered.stream().limit(Math.max(0, maxNodes)).forEach(n -> kept.add(n.fileId()));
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

    /** 층(layer)별로 나눠 각 층을 폴더별로 고르게 편 뒤 층을 번갈아 잇는다 (AU-1 AC8). 입력은 경로순이다. */
    private static List<StructureNode> byLayer(List<StructureNode> nodes) {
        Map<String, List<StructureNode>> layers = new TreeMap<>();
        nodes.forEach(
                n ->
                        layers.computeIfAbsent(String.valueOf(n.layer()), k -> new ArrayList<>())
                                .add(n));
        List<List<StructureNode>> spread = new ArrayList<>();
        layers.values().forEach(group -> spread.add(byFolder(group)));
        return roundRobin(spread);
    }

    /**
     * 공통 폴더 다음 폴더별로 나눠 각 묶음을 다시 고르게 편 뒤 번갈아 잇는다. 공통 폴더 바로 안의 파일은 한 묶음이다. 입력은 경로순이고 묶음도 경로순으로 돈다.
     */
    private static List<StructureNode> byFolder(List<StructureNode> nodes) {
        if (nodes.size() <= 1) {
            return nodes;
        }
        int common = commonDirLength(nodes);
        Map<String, List<StructureNode>> folders = new TreeMap<>();
        for (StructureNode n : nodes) {
            String rest = n.path().substring(common);
            int slash = rest.indexOf('/');
            folders.computeIfAbsent(
                            slash < 0 ? "" : rest.substring(0, slash), k -> new ArrayList<>())
                    .add(n);
        }
        if (folders.size() == 1) {
            return nodes;
        }
        List<List<StructureNode>> spread = new ArrayList<>();
        folders.forEach((folder, group) -> spread.add(folder.isEmpty() ? group : byFolder(group)));
        return roundRobin(spread);
    }

    /** 모든 경로가 함께 쓰는 폴더 접두사의 길이(끝 {@code /} 포함). */
    private static int commonDirLength(List<StructureNode> nodes) {
        String first = nodes.get(0).path();
        int end = first.lastIndexOf('/') + 1;
        for (StructureNode n : nodes) {
            String path = n.path();
            int k = 0;
            int max = Math.min(end, path.length());
            while (k < max && path.charAt(k) == first.charAt(k)) {
                k++;
            }
            end = first.lastIndexOf('/', k - 1) + 1;
        }
        return end;
    }

    private static List<StructureNode> roundRobin(List<List<StructureNode>> groups) {
        List<StructureNode> out = new ArrayList<>();
        for (int i = 0; out.size() < groups.stream().mapToInt(List::size).sum(); i++) {
            for (List<StructureNode> group : groups) {
                if (i < group.size()) {
                    out.add(group.get(i));
                }
            }
        }
        return out;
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
