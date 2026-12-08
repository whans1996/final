package com.vibenote.analysis.flow;

/** 실행 흐름 시나리오 (analysis_flows.scenario, WP-5 AC23). 같은 API의 정상·실패 경로는 따로 있을 수 있다. */
public enum FlowScenario {
    /** 정상 경로 (F-07부터 지금까지와 같다) */
    NORMAL,
    /** 검증 실패나 예외가 나는 경로. 코드에 없으면 단계 없이 DONE */
    FAILURE
}
