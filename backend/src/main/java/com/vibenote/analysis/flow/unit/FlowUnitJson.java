package com.vibenote.analysis.flow.unit;

import java.util.List;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** 흐름 단원 JSON 열 읽고 쓰기. 열이 비었거나 깨졌으면 빈 목록으로 본다 (화면이 깨지지 않게). */
final class FlowUnitJson {

    static final JsonMapper JSON = JsonMapper.builder().build();

    private FlowUnitJson() {}

    static String write(Object value) {
        return value == null ? null : JSON.writeValueAsString(value);
    }

    static List<FlowUnitStep> steps(String json) {
        return read(json, new TypeReference<List<FlowUnitStep>>() {});
    }

    static List<Integer> ints(String json) {
        return read(json, new TypeReference<List<Integer>>() {});
    }

    static List<String> strings(String json) {
        return read(json, new TypeReference<List<String>>() {});
    }

    private static <T> List<T> read(String json, TypeReference<List<T>> type) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            List<T> value = JSON.readValue(json, type);
            return value == null ? List.of() : value;
        } catch (RuntimeException e) {
            return List.of();
        }
    }
}
