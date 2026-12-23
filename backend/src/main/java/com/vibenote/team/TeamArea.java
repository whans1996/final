package com.vibenote.team;

import java.util.Map;
import java.util.Set;

/**
 * 팀 히트맵·개인 레이더의 영역 (FR-1h AC88·AC90, 기획서 7.12 결정 16: FE/BE/통신·네트워크/CS/DB). 문항은 개념 카드 분류로, 흐름 단계와 개념
 * 없는 문항은 파일 층으로 나눈다.
 */
public enum TeamArea {
    FE("프론트엔드"),
    BE("백엔드"),
    NETWORK("통신·네트워크"),
    CS("CS"),
    DB("데이터베이스");

    private static final Map<String, TeamArea> BY_CATEGORY =
            Map.ofEntries(
                    Map.entry("css", FE),
                    Map.entry("html", FE),
                    Map.entry("javascript", FE),
                    Map.entry("typescript", FE),
                    Map.entry("react", FE),
                    Map.entry("vue", FE),
                    Map.entry("java", BE),
                    Map.entry("spring", BE),
                    Map.entry("security", BE),
                    Map.entry("web", NETWORK),
                    Map.entry("cs", CS),
                    Map.entry("tooling", CS),
                    Map.entry("database", DB),
                    Map.entry("mybatis", DB),
                    Map.entry("jpa", DB));

    private static final Set<String> FE_LAYERS = Set.of("vue", "js");
    private static final Set<String> BE_LAYERS =
            Set.of("controller", "service", "domain", "config", "server");

    private final String label;

    TeamArea(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** 개념 카드 분류(`data/seed/concepts/<category>`). 모르는 분류·null이면 null. */
    static TeamArea fromCategory(String category) {
        return category == null ? null : BY_CATEGORY.get(category);
    }

    /** 파일 층(F-20b 레이어). {@code mapper}는 DB, 나머지·모르는 층은 null. */
    static TeamArea fromLayer(String layer) {
        if (layer == null) return null;
        if (FE_LAYERS.contains(layer)) return FE;
        if (BE_LAYERS.contains(layer)) return BE;
        if ("mapper".equals(layer)) return DB;
        return null;
    }
}
