package com.vibenote.analysis.full;

import java.util.List;

/** 코드로 만든 요청 경로 하나 (AX-1 AC22). 단계 문장은 {@link RouteNarrator}가 채운다. */
public record StaticRoute(String method, String path, List<RouteStep> steps) {

    /** 모든 단계 문장이 코드에서 확인됐는가. */
    public boolean grounded() {
        return steps.stream().allMatch(RouteStep::grounded);
    }

    StaticRoute withSteps(List<RouteStep> value) {
        return new StaticRoute(method, path, value);
    }
}
