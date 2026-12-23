package com.vibenote.analysis.full;

import java.util.Locale;

/** 지도의 층 묶음 (AX-1 3절 {@code /map}). 파일 layer 값을 코드로 묶는다. doc·deploy는 지도에 없다 (null). */
public enum LayerGroup {
    SCREEN("화면"),
    API("API 입구"),
    SERVICE("서비스"),
    DATA("데이터"),
    CONFIG("설정"),
    TEST("테스트"),
    OTHER("기타");

    private final String label;

    LayerGroup(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** 화면에 보이는 순서는 enum 순서다. doc·deploy·null이면 null(지도에서 뺀다). */
    public static LayerGroup of(String layer) {
        if (layer == null) {
            return null;
        }
        return switch (layer.toLowerCase(Locale.ROOT)) {
            case "vue", "js" -> SCREEN;
            case "controller" -> API;
            case "service" -> SERVICE;
            case "mapper", "domain", "migration" -> DATA;
            case "config" -> CONFIG;
            case "test" -> TEST;
            case "doc", "deploy" -> null;
            default -> OTHER;
        };
    }
}
