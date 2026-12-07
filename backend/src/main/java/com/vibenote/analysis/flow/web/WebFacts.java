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
     * @param controllerLine {@code @RestController}·{@code @Controller} 첫 줄
     * @param jsonLine {@code @RestController} 첫 줄, 없으면 {@code @ResponseBody} 첫 줄
     */
    public record FileFacts(
            long fileId,
            String path,
            boolean selected,
            Integer transactionalLine,
            Integer controllerLine,
            Integer jsonLine) {}

    public enum FilterKind {
        FILTER,
        INTERCEPTOR,
        SECURITY
    }

    public record FilterFact(
            long fileId, String path, boolean selected, int line, FilterKind kind) {}
}
