package com.vibenote.analysis.flow;

import com.vibenote.analysis.structure.StructureEdge;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 구조 간선으로 이어진 파일 쌍 (방향 무관, WP-5 AC2). */
public final class FileLinks {

    private final Set<String> pairs;

    private FileLinks(Set<String> pairs) {
        this.pairs = Set.copyOf(pairs);
    }

    public static FileLinks of(List<StructureEdge> edges) {
        Set<String> pairs = new HashSet<>();
        for (StructureEdge edge : edges) {
            pairs.add(key(edge.from(), edge.to()));
        }
        return new FileLinks(pairs);
    }

    /** 같은 파일이거나 어느 방향이든 간선이 있으면 true. */
    public boolean connected(long a, long b) {
        return a == b || pairs.contains(key(a, b));
    }

    private static String key(long a, long b) {
        return Math.min(a, b) + ":" + Math.max(a, b);
    }
}
