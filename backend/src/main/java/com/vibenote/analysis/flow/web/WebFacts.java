package com.vibenote.analysis.flow.web;

import com.vibenote.analysis.structure.HttpCallSite;
import java.util.List;
import java.util.Map;

/**
 * 분석 하나의 웹 근거 (W-1 5.3절). DONE 분석의 파일은 바뀌지 않으므로 분석 id별로 캐시한다.
 *
 * @param files fileId → 파일 근거 (선별 파일 + controller 파일)
 * @param filters 필터·인터셉터·보안 설정 근거 (선별 파일만, fileId 오름차순)
 * @param httpCalls 받는 API가 하나로 정해진 FE 호출 (구조 계산 결과)
 */
public record WebFacts(
        Map<Long, FileFacts> files, List<FilterFact> filters, List<HttpCallSite> httpCalls) {

    public WebFacts {
        files = Map.copyOf(files);
        filters = List.copyOf(filters);
        httpCalls = List.copyOf(httpCalls);
    }

    /**
     * 파일 하나의 근거. 줄 번호는 1부터, 없으면 null (Java 파일이 아니면 모두 null).
     *
     * @param transactionalLine 클래스에 붙은 {@code @Transactional} 줄 (#462: 메서드에만 붙은 것은 넣지 않는다)
     * @param controllerLine {@code @RestController}·{@code @Controller} 첫 줄
     * @param jsonLine {@code @RestController} 첫 줄, 없으면 {@code @ResponseBody} 첫 줄
     * @param methodTransactionalLines 메서드 이름 → 그 메서드에 붙은 {@code @Transactional} 줄 (#462, 같은 이름은 첫
     *     것)
     * @param adviceLine {@code @RestControllerAdvice}·{@code @ControllerAdvice} 첫 줄 (#462)
     */
    public record FileFacts(
            long fileId,
            String path,
            boolean selected,
            Integer transactionalLine,
            Integer controllerLine,
            Integer jsonLine,
            Map<String, Integer> methodTransactionalLines,
            Integer adviceLine) {

        public FileFacts {
            methodTransactionalLines =
                    methodTransactionalLines == null
                            ? Map.of()
                            : Map.copyOf(methodTransactionalLines);
        }

        /** 메서드별 트랜잭션·예외 처리기 근거가 없는 파일. */
        public FileFacts(
                long fileId,
                String path,
                boolean selected,
                Integer transactionalLine,
                Integer controllerLine,
                Integer jsonLine) {
            this(
                    fileId,
                    path,
                    selected,
                    transactionalLine,
                    controllerLine,
                    jsonLine,
                    Map.of(),
                    null);
        }
    }

    public enum FilterKind {
        FILTER,
        INTERCEPTOR,
        SECURITY
    }

    public record FilterFact(
            long fileId, String path, boolean selected, int line, FilterKind kind) {}
}
