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
 * + 인증 경로 4(로그인·가입이면 4 더) + 쓰기 메서드 1 + 중심 자원의 만들기·읽기(API가 3개 이상이면서 가장 많은 자원 4, 그다음 둘 2) − 관리자 경로 8
 * − 로그아웃·토큰 다시 받기·비밀번호 바꾸기 4 (UX-17: 우리 저장소에서 "가입 초대"·"로그아웃"이, 낱말이 아니라 글자로 볼 때는 {@code authors} 주소가
 * 인증 흐름으로 뽑혔다). 점수 높은 순(같으면 경로·메서드 사전순)으로 같은 자원은 2개까지 {@code max}개를 고르고, 인증 경로를 앞에 둔다.
 */
public final class FlowUnitPicker {

    static final int PER_RESOURCE = 2;

    /** 경로 조각이 이 낱말일 때만 인증이다 ({@code /authors}·{@code /interview-sessions}는 아니다). */
    private static final Pattern AUTH =
            Pattern.compile(
                    "/(?:login|sign-?in|sign-?up|register|o?auth2?|tokens?|sessions?)(?=/|$)",
                    Pattern.CASE_INSENSITIVE);

    /** 누구나 아는 첫 흐름. 단계가 짧아도 대표로 고른다. */
    private static final Pattern ENTRY =
            Pattern.compile("/(?:login|sign-?in|sign-?up|register)/?$", Pattern.CASE_INSENSITIVE);

    /** 인증 경로라도 프로젝트를 설명하는 흐름이 아닌 것 (로그아웃·토큰 다시 받기·비밀번호 바꾸기). */
    private static final Pattern AUTH_SIDE =
            Pattern.compile("logout|signout|refresh|password", Pattern.CASE_INSENSITIVE);

    private static final Pattern ADMIN =
            Pattern.compile("^/(?:api/)?admin(?:/|$)", Pattern.CASE_INSENSITIVE);
    private static final Set<String> WRITE = Set.of("POST", "PUT", "PATCH", "DELETE");

    /** 중심 자원 점수를 받는 메서드. 고치기·지우기보다 만들기·읽기가 처음 읽기 좋은 흐름이다. */
    private static final Set<String> CORE = Set.of("POST", "GET");

    /** {@code /analyses/{id}/cancel}처럼 하나를 골라 하는 하위 동작. */
    private static final Pattern SUB_ACTION = Pattern.compile("\\}/[^{]");

    private static final Set<String> FE = Set.of(Layer.VUE.value(), Layer.JS.value());

    private FlowUnitPicker() {}

    /** 고른 경로 (0~max개). 순서가 흐름 번호(no) 순서다. */
    public static List<StaticRoute> pick(List<StaticRoute> routes, int max) {
        List<StaticRoute> candidates =
                new ArrayList<>(routes.stream().filter(FlowUnitPicker::candidate).toList());
        Map<String, Integer> core = coreBonus(routes);
        candidates.sort(
                Comparator.comparingInt((StaticRoute r) -> score(r) + coreOf(r, core))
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

    private static int coreOf(StaticRoute r, Map<String, Integer> core) {
        return r.method() != null
                        && CORE.contains(r.method().toUpperCase(Locale.ROOT))
                        && !SUB_ACTION.matcher(r.path()).find()
                ? core.getOrDefault(resource(r.path()), 0)
                : 0;
    }

    /** 중심 자원 점수: API가 가장 많은 자원 4, 그다음 둘 2 (3개 이상일 때만, 같으면 이름순). 관리자 경로는 세지 않는다. */
    static Map<String, Integer> coreBonus(List<StaticRoute> routes) {
        Map<String, Integer> counts = new HashMap<>();
        for (StaticRoute r : routes) {
            if (!admin(r)) {
                counts.merge(resource(r.path()), 1, Integer::sum);
            }
        }
        List<String> top =
                counts.entrySet().stream()
                        .filter(e -> e.getValue() >= 3)
                        .sorted(
                                Map.Entry.<String, Integer>comparingByValue()
                                        .reversed()
                                        .thenComparing(Map.Entry.comparingByKey()))
                        .limit(3)
                        .map(Map.Entry::getKey)
                        .toList();
        Map<String, Integer> bonus = new HashMap<>();
        for (int i = 0; i < top.size(); i++) {
            bonus.put(top.get(i), i == 0 ? 4 : 2);
        }
        return bonus;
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
            score += ENTRY.matcher(r.path()).find() ? 8 : 4;
        }
        if (r.method() != null && WRITE.contains(r.method().toUpperCase(Locale.ROOT))) {
            score += 1;
        }
        if (admin(r)) {
            score -= 8;
        }
        if (r.path() != null && AUTH_SIDE.matcher(r.path()).find()) {
            score -= 4;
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
        return r.path() != null
                && !admin(r)
                && AUTH.matcher(r.path()).find()
                && !AUTH_SIDE.matcher(r.path()).find();
    }

    private static boolean admin(StaticRoute r) {
        return r.path() != null && ADMIN.matcher(r.path()).find();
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
