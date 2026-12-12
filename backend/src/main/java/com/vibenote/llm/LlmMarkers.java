package com.vibenote.llm;

/**
 * 프롬프트 안의 고정 지시 줄. 단계 코드(예: {@code analysis.flow.FlowGenerator})가 프롬프트에 넣고 {@link MockLlmClient}가 이
 * 줄로 fixture를 고른다. {@code llm} 패키지가 분석 패키지에 기대지 않게 여기에 둔다 (WP-5 PR③ 리뷰).
 */
public final class LlmMarkers {

    /** 실패 경로 흐름 (WP-5 AC23). 코드에 그런 경로가 없으면 단계 0개를 받는다. */
    public static final String FLOW_FAILURE =
            "- **이번 흐름은 실패 경로다.** 검증 실패나 예외가 나는 경로를 따라간다 (예: 입력 검사 실패, 없는 데이터, 권한 없음 → 예외 처리 →"
                    + " 오류 응답). 코드에 그런 경로가 없으면 steps를 비우고(`[]`) summary에 그렇게 적는다.";

    private LlmMarkers() {}
}
