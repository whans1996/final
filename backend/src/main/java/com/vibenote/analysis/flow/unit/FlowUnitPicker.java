package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.full.RouteStep;
import com.vibenote.analysis.full.StaticRoute;
import com.vibenote.analysis.pipeline.Layer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 요청 경로 중 흐름 단원으로 쓸 것을 코드로(LLM 없이) 고른다 (UX-8a AC1~AC3).
 *
 * <p>후보: 근거가 있는(grounded) 단계가 2개 이상이고 컨트롤러 단계가 있는 경로. 점수 = 단계 수(최대 5)×2 + FE 호출 단계 3 + 데이터 접근 단계 2
 * + 인증 경로 4 + 쓰기 메서드 1. 점수 높은 순(같으면 경로·메서드 사전순)으로 같은 자원은 2개까지 {@code max}개를 고르고, 인증 경로를 앞에 둔다.
 */
public final class FlowUnitPicker {

    static final int PER_RESOURCE = 2;

    private static final Pattern AUTH =
            Pattern.compile("login|signin|signup|auth|token|session", Pattern.CASE_INSENSITIVE);
    private static final Set<String> WRITE = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final Set<String> FE = Set.of(Layer.VUE.value(), Layer.JS.value());

    private FlowUnitPicker() {}

    /** 고른 경로 (0~max개). 순서가 흐름 번호(no) 순서다. */
    public static List<StaticRoute> pick(List<StaticRoute> routes, int max) {
        List<StaticRoute> candidates =
                new ArrayList<>(routes.stream().filter(FlowUnitPicker::candidate).toList());
        candidates.sort(
                Comparator.comparingInt(FlowUnitPicker::score)
                        .reversed()
                        .thenComparing(StaticRoute::path)
                        .thenComparing(StaticRoute::method));
        Map<String, Integer> perResource = new HashMap<>();
        List<StaticRoute> picked = new ArrayList<>();
        for (StaticRoute r : candidates) {
            if (picked.size() >= max) {
                break;
            }
            if (perResource.merge(resource(r.path()), 1, Integer::sum) > PER_RESOURCE) {
                continue;
            }
            picked.add(r);
        }
        List<StaticRoute> ordered = new ArrayList<>(picked.stream().filter(r -> auth(r)).toList());
        picked.stream().filter(r -> !auth(r)).forEach(ordered::add);
        return ordered;
    }

    static boolean candidate(StaticRoute r) {
        long grounded = r.steps().stream().filter(RouteStep::grounded).count();
        boolean controller =
                r.steps().stream().anyMatch(s -> Layer.CONTROLLER.value().equals(s.layer()));
        return grounded >= 2 && controller;
    }

    static int score(StaticRoute r) {
        int score = Math.min(5, r.steps().size()) * 2;
        if (r.steps().stream().anyMatch(s -> FE.contains(s.layer()))) {
            score += 3;
        }
        if (r.steps().stream().anyMatch(FlowUnitPicker::dataAccess)) {
            score += 2;
        }
        if (auth(r)) {
            score += 4;
        }
        if (r.method() != null && WRITE.contains(r.method().toUpperCase(Locale.ROOT))) {
            score += 1;
        }
        return score;
    }

    private static boolean dataAccess(RouteStep s) {
        if (Layer.MAPPER.value().equals(s.layer())) {
            return true;
        }
        String name = s.path() == null ? "" : s.path().substring(s.path().lastIndexOf('/') + 1);
        return name.contains("Repository") || name.contains("Mapper");
    }

    private static boolean auth(StaticRoute r) {
        return r.path() != null && AUTH.matcher(r.path()).find();
    }

    /** {@code /api/} 다음 첫 조각 (없으면 첫 조각). */
    static String resource(String path) {
        if (path == null) {
            return "";
        }
        String p = path.startsWith("/api/") ? path.substring(5) : path.replaceFirst("^/+", "");
        int slash = p.indexOf('/');
        return slash < 0 ? p : p.substring(0, slash);
    }
}
