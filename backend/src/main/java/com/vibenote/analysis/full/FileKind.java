package com.vibenote.analysis.full;

import java.util.Locale;

/** 파일 요약 종류 (AX-1 AC26·AC27). 테스트는 검증 대상, 마이그레이션은 스키마 변경을 더 채운다. */
public enum FileKind {
    CODE,
    TEST,
    MIGRATION,
    CONFIG;

    public static FileKind of(String layer) {
        return switch (layer == null ? "" : layer.toLowerCase(Locale.ROOT)) {
            case "test" -> TEST;
            case "migration" -> MIGRATION;
            case "config", "deploy" -> CONFIG;
            default -> CODE;
        };
    }
}
