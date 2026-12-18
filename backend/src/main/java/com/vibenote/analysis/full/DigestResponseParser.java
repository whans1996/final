package com.vibenote.analysis.full;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/** DIGEST 응답 → 파일 번호별 초안 (AX-1 AC8). 깨진 JSON이면 빈 맵이다 (묶음 실패로 센다). */
final class DigestResponseParser {

    /** 파일 하나의 LLM 초안. 실존 검사 전이다. */
    record Draft(
            String role,
            String summary,
            List<String> tags,
            List<String> symbols,
            List<Evidence> evidence,
            String layerGuess,
            String verifies,
            List<String> targets,
            List<String> schemaChange) {}

    private DigestResponseParser() {}

    static Map<Integer, Draft> parse(String content) {
        Map<Integer, Draft> out = new HashMap<>();
        JsonNode root;
        try {
            root = FullRunJson.JSON.readTree(content);
        } catch (RuntimeException e) {
            return out;
        }
        for (JsonNode f : root.path("files")) {
            if (!f.path("no").isNumber()) {
                continue;
            }
            String summary = text(f, "summary");
            if (summary == null) {
                continue;
            }
            out.put(
                    f.path("no").asInt(),
                    new Draft(
                            clip(text(f, "role"), 200),
                            summary,
                            strings(f.path("tags")),
                            strings(f.path("symbols")),
                            evidence(f.path("evidence")),
                            text(f, "layerGuess"),
                            text(f, "verifies"),
                            strings(f.path("targets")),
                            f.path("schemaChange").isArray()
                                    ? strings(f.path("schemaChange"))
                                    : null));
        }
        return out;
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.path(field);
        if (!v.isString()) {
            return null;
        }
        String s = v.asString().strip();
        return s.isEmpty() ? null : s;
    }

    private static String clip(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }

    private static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        for (JsonNode v : array) {
            if (v.isString() && !v.asString().isBlank()) {
                out.add(v.asString().strip());
            }
        }
        return out;
    }

    private static List<Evidence> evidence(JsonNode array) {
        List<Evidence> out = new ArrayList<>();
        for (JsonNode e : array) {
            if (e.path("startLine").isNumber() && e.path("endLine").isNumber()) {
                String symbol = e.path("symbol").isString() ? e.path("symbol").asString() : null;
                out.add(
                        new Evidence(
                                e.path("startLine").asInt(), e.path("endLine").asInt(), symbol));
            }
        }
        return out;
    }
}
