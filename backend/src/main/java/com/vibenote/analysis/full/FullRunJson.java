package com.vibenote.analysis.full;

import java.util.List;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** 전체 실행 JSON 열 읽고 쓰기. 열이 비었거나 깨졌으면 빈 값으로 본다 (화면이 깨지지 않게). */
final class FullRunJson {

    static final JsonMapper JSON = JsonMapper.builder().build();

    private FullRunJson() {}

    static String write(Object value) {
        return value == null ? null : JSON.writeValueAsString(value);
    }

    static List<String> strings(String json) {
        return read(json, new TypeReference<List<String>>() {}, List.of());
    }

    static List<Evidence> evidence(String json) {
        return read(json, new TypeReference<List<Evidence>>() {}, List.of());
    }

    static List<PhaseProgress> phases(String json) {
        return read(json, new TypeReference<List<PhaseProgress>>() {}, List.of());
    }

    static List<RouteStep> routeSteps(String json) {
        return read(json, new TypeReference<List<RouteStep>>() {}, List.of());
    }

    static DigestExtra extra(String json) {
        return read(json, new TypeReference<DigestExtra>() {}, DigestExtra.EMPTY);
    }

    private static <T> T read(String json, TypeReference<T> type, T empty) {
        if (json == null || json.isBlank()) {
            return empty;
        }
        try {
            T value = JSON.readValue(json, type);
            return value == null ? empty : value;
        } catch (RuntimeException e) {
            return empty;
        }
    }
}
