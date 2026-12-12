package com.vibenote.analysis.flow.web;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 웹 단계에 연결하는 시드 카드 이름 (W-1 5.2절 표). 시드 카드는 이름을 바꾸지 않으므로(backend/CLAUDE.md) 이름으로 찾는다. 표의 이름이 모두
 * {@code R__seed_concepts.sql}에 있는지는 테스트가 확인한다 (AC8).
 */
public final class WebConceptNames {

    private WebConceptNames() {}

    /** FE 호출 파일의 화면 기술. 첫 근거 파일의 확장자로 정한다 (AC7). */
    public enum Frontend {
        VUE,
        REACT,
        OTHER;

        public static Frontend of(String path) {
            String p = path == null ? "" : path.toLowerCase(Locale.ROOT);
            if (p.endsWith(".vue")) {
                return VUE;
            }
            if (p.endsWith(".jsx") || p.endsWith(".tsx")) {
                return REACT;
            }
            return OTHER;
        }
    }

    public static final String VUE_EVENT = "이벤트 처리와 수식어 (@submit.prevent)";
    public static final String REACT_EVENT = "이벤트 처리와 제어 입력";
    public static final String ASYNC = "async/await와 Promise";
    public static final String HTTP_MESSAGE = "HTTP 메시지 구조 (요청 줄·헤더·본문)";
    public static final String REST_METHODS = "REST API와 HTTP 메서드";
    public static final String FILTER_INTERCEPTOR = "필터와 인터셉터";
    public static final String SECURITY_FILTER_CHAIN = "SecurityFilterChain";
    public static final String DISPATCHER = "DispatcherServlet 요청 처리 흐름";
    public static final String REST_CONTROLLER = "@RestController와 요청 매핑";
    public static final String TRANSACTIONAL = "@Transactional 선언적 트랜잭션";
    public static final String TX_BASICS = "트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)";
    public static final String TX_ROLLBACK_RULES = "트랜잭션 전파와 롤백 규칙";
    public static final String JACKSON = "JSON 직렬화 (Jackson)";
    public static final String GLOBAL_EXCEPTION = "전역 예외 처리 (@RestControllerAdvice)";
    public static final String PROBLEM_DETAIL = "ProblemDetail 오류 응답 (RFC 9457)";
    public static final String STATUS_CODES = "HTTP 상태 코드 (2xx·4xx·5xx)";
    public static final String RESPONSE_ENTITY = "ResponseEntity와 HTTP 상태 코드";
    public static final String VUE_REACTIVITY = "반응성 (ref·reactive)";
    public static final String REACT_STATE = "useState 상태";
    public static final String BROWSER_RENDERING = "브라우저 렌더링 과정";

    /** 단계에 붙일 카드 이름 (표 순서). */
    public static List<String> of(WebStepKey key, Frontend frontend, boolean security) {
        return switch (key) {
            case BROWSER_EVENT ->
                    switch (frontend) {
                        case VUE -> List.of(VUE_EVENT);
                        case REACT -> List.of(REACT_EVENT);
                        case OTHER -> List.of();
                    };
            case FE_CALL -> List.of(ASYNC);
            case HTTP_REQUEST -> List.of(HTTP_MESSAGE, REST_METHODS);
            case FILTER ->
                    security
                            ? List.of(FILTER_INTERCEPTOR, SECURITY_FILTER_CHAIN)
                            : List.of(FILTER_INTERCEPTOR);
            case DISPATCHER -> List.of(DISPATCHER, REST_CONTROLLER);
            case TX_COMMIT -> List.of(TRANSACTIONAL, TX_BASICS);
            case TX_ROLLBACK -> List.of(TRANSACTIONAL, TX_ROLLBACK_RULES);
            case JSON_SERIALIZE -> List.of(JACKSON);
            case ERROR_HANDLER -> List.of(GLOBAL_EXCEPTION, PROBLEM_DETAIL);
            case HTTP_RESPONSE -> List.of(STATUS_CODES, RESPONSE_ENTITY);
            case SCREEN_UPDATE ->
                    switch (frontend) {
                        case VUE -> List.of(VUE_REACTIVITY);
                        case REACT -> List.of(REACT_STATE);
                        case OTHER -> List.of(BROWSER_RENDERING);
                    };
        };
    }

    /** 표의 모든 이름 (카드 id를 한 번에 찾는다). */
    public static List<String> all() {
        Set<String> names = new LinkedHashSet<>();
        for (WebStepKey key : WebStepKey.values()) {
            for (Frontend frontend : Frontend.values()) {
                names.addAll(of(key, frontend, true));
            }
        }
        return List.copyOf(names);
    }
}
