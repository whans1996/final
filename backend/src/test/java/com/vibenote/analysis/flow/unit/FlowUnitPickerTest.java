package com.vibenote.analysis.flow.unit;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.full.RouteStep;
import com.vibenote.analysis.full.StaticRoute;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FlowUnitPickerTest {

    private static RouteStep step(int order, String layer, String path, boolean grounded) {
        return new RouteStep(order, layer, order, path, "m" + order, 1, 5, "문장", grounded);
    }

    /** layers 순서대로 단계를 만든다 (모두 grounded). */
    private static StaticRoute route(String method, String path, String... layers) {
        List<RouteStep> steps = new ArrayList<>();
        for (int i = 0; i < layers.length; i++) {
            steps.add(step(i + 1, layers[i], "src/" + layers[i] + i, true));
        }
        return new StaticRoute(method, path, steps);
    }

    private static List<String> keys(List<StaticRoute> picked) {
        return picked.stream().map(r -> r.method() + " " + r.path()).toList();
    }

    @Test
    void AC1_AC2_고정_경로_10개에서_5개를_점수와_인증_우선_순서로_고른다() {
        List<StaticRoute> routes =
                List.of(
                        // 4단계×2 + FE 3 + 매퍼 2 + 쓰기 1 = 14
                        route("POST", "/api/todos", "vue", "controller", "service", "mapper"),
                        // 8+3+2 = 13
                        route("GET", "/api/todos", "vue", "controller", "service", "mapper"),
                        // 4+1 = 5, 같은 자원 todos 세 번째 → 빠진다 (2개까지)
                        route("PUT", "/api/todos/{id}", "controller", "service"),
                        // 인증: 6+0+2+4+1 = 13
                        route("POST", "/api/auth/login", "controller", "service", "mapper"),
                        // 인증: 4+0+0+4+1 = 9
                        route("POST", "/api/auth/signup", "controller", "service"),
                        // 6+3+0+0+1 = 10
                        route("POST", "/api/posts", "js", "controller", "service"),
                        // 6+0+2+0+0 = 8
                        route("GET", "/api/users/{id}", "controller", "service", "mapper"),
                        // 4 = 2×2
                        route("GET", "/api/health", "controller", "service"),
                        // 컨트롤러 단계 없음 → 후보 아님
                        route("GET", "/api/tags", "vue", "js"),
                        // 단계 1개 → 후보 아님
                        route("DELETE", "/api/comments/{id}", "controller"));

        List<StaticRoute> picked = FlowUnitPicker.pick(routes, 5);

        assertThat(keys(picked))
                .containsExactly(
                        "POST /api/auth/login",
                        "POST /api/auth/signup",
                        "POST /api/todos",
                        "GET /api/todos",
                        "POST /api/posts");
    }

    @Test
    void AC1_근거_있는_단계가_2개_미만이면_후보가_아니다() {
        StaticRoute weak =
                new StaticRoute(
                        "POST",
                        "/api/a",
                        List.of(
                                step(1, "controller", "A.java", true),
                                step(2, "service", "B.java", false),
                                step(3, "mapper", "C.xml", false)));
        StaticRoute ok = route("GET", "/api/b", "controller", "service");

        assertThat(keys(FlowUnitPicker.pick(List.of(weak, ok), 5))).containsExactly("GET /api/b");
    }

    @Test
    void AC2_점수가_같으면_경로_메서드_사전순이다() {
        List<StaticRoute> routes =
                List.of(
                        route("GET", "/api/b", "controller", "service"),
                        route("GET", "/api/a", "controller", "service"),
                        route("DELETE", "/api/c", "controller", "service"),
                        route("PATCH", "/api/c/x", "controller", "service"));

        // DELETE·PATCH는 쓰기 +1로 5점, GET은 4점. 같은 자원 c는 2개까지 그대로
        assertThat(keys(FlowUnitPicker.pick(routes, 5)))
                .containsExactly("DELETE /api/c", "PATCH /api/c/x", "GET /api/a", "GET /api/b");
    }

    @Test
    void AC2_리포지토리_파일도_데이터_접근_단계로_센다() {
        StaticRoute repo =
                new StaticRoute(
                        "GET",
                        "/api/x",
                        List.of(
                                step(1, "controller", "XController.java", true),
                                step(2, "service", "XService.java", true),
                                step(3, "domain", "src/XRepository.java", true)));
        StaticRoute plain = route("GET", "/api/y", "controller", "service", "service");

        assertThat(FlowUnitPicker.score(repo)).isEqualTo(FlowUnitPicker.score(plain) + 2);
    }

    @Test
    void AC3_후보가_2개면_2개만_고른다() {
        List<StaticRoute> routes =
                List.of(
                        route("GET", "/api/a", "controller", "service"),
                        route("GET", "/api/b", "controller", "service"),
                        route("GET", "/api/c", "vue"));

        assertThat(FlowUnitPicker.pick(routes, 5)).hasSize(2);
    }

    @Test
    void AC3_후보가_없으면_빈_목록이다() {
        assertThat(FlowUnitPicker.pick(List.of(route("GET", "/api/a", "vue", "js")), 5)).isEmpty();
        assertThat(FlowUnitPicker.pick(List.of(), 5)).isEmpty();
    }
}
