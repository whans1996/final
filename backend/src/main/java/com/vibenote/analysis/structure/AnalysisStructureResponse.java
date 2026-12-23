package com.vibenote.analysis.structure;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 분석 구조 그래프 응답 (F-21a 3절). 요청 때 계산하고 저장하지 않는다. */
@Schema(description = "파일 의존 그래프")
public record AnalysisStructureResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "모든 선별 파일, scope=all이면 인덱스 파일 전체(상한까지) (fileId 오름차순)")
                List<StructureNode> nodes,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "코드에서 확정한 연결 (from → to → type 순, 상한까지)")
                List<StructureEdge> edges,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "확인하지 못한 연결 (fileId → line 순, 상한까지)")
                List<UnresolvedLink> unresolved,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "연결이 상한을 넘어 잘렸는가",
                        example = "false")
                boolean edgesTruncated,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "확인하지 못한 연결이 상한을 넘어 잘렸는가",
                        example = "false")
                boolean unresolvedTruncated,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "scope=all 노드가 상한을 넘어 잘렸는가 (WP-5 AC15). 선별 파일과 그와 이어진 파일을 먼저 남긴다",
                        example = "false")
                boolean nodesTruncated,
        @JsonIgnore @Schema(hidden = true) List<HttpCallSite> httpCalls,
        @JsonIgnore @Schema(hidden = true) boolean budgetExhausted) {

    /**
     * 구조 응답 JSON(F-21a 3절)은 그대로 두고, 받는 API가 하나로 정해진 FE 호출과 작업 예산을 다 썼는지(그러면 httpCalls도 덜 찾았을 수 있다)를
     * 실행 흐름 웹 바깥 층에 넘긴다 (W-1 5.1·5.3절). 간선 상한을 넘은 잘림({@code edgesTruncated})은 화면 표시용이라 httpCalls와
     * 상관없다.
     */
    public AnalysisStructureResponse {
        httpCalls = httpCalls == null ? List.of() : List.copyOf(httpCalls);
    }

    /** 노드를 자르지 않은 응답 (선별 파일 구조). */
    public AnalysisStructureResponse(
            List<StructureNode> nodes,
            List<StructureEdge> edges,
            List<UnresolvedLink> unresolved,
            boolean edgesTruncated,
            boolean unresolvedTruncated,
            List<HttpCallSite> httpCalls,
            boolean budgetExhausted) {
        this(
                nodes,
                edges,
                unresolved,
                edgesTruncated,
                unresolvedTruncated,
                false,
                httpCalls,
                budgetExhausted);
    }
}
