package com.vibenote.analysis.full;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Set;

/**
 * 요청 경로 단계 하나 (AX-1 AC22·AC23). 파일·메서드·줄 범위는 코드가 정하고, 문장은 LLM이 쓴다 ({@code analysis_routes.steps}
 * JSON).
 *
 * @param symbol 단계 메서드 이름. FE 호출 위치를 감싸는 함수를 찾지 못했으면 null
 * @param startLine 메서드 줄 범위 시작 (1부터). 컨트롤러 메서드를 찾지 못했으면 null
 * @param sentence 단계 설명 문장. 단계가 1개뿐인 경로나 아직 못 쓴 경로는 null
 * @param grounded 문장 속 이름을 코드에서 모두 찾았는가 (AC23). 문장이 없으면 true
 */
@Schema(description = "요청 경로 단계")
public record RouteStep(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "순서 (1부터)",
                        example = "1")
                int order,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "파일 layer (vue·js·controller·service·mapper, 엔티티는 domain). 서버에서 도는"
                                        + " JS·TS 함수는 server",
                        example = "controller")
                String layer,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 ID", example = "101")
                long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일 경로",
                        example = "backend/src/main/java/com/example/todo/web/TodoController.java")
                String path,
        @Schema(nullable = true, description = "단계 메서드·함수 이름", example = "create") String symbol,
        @Schema(nullable = true, description = "근거 줄 시작 (1부터)", example = "30") Integer startLine,
        @Schema(nullable = true, description = "근거 줄 끝", example = "38") Integer endLine,
        @Schema(
                        nullable = true,
                        description = "AI가 쓴 단계 문장. 단계가 하나뿐이거나 아직 없으면 null",
                        example = "`TodoController.create()`가 본문을 검증하고 서비스로 넘깁니다.")
                String sentence,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "문장 속 이름을 코드에서 모두 찾았는가. false면 \"추정\"",
                        example = "true")
                boolean grounded,
        @Schema(nullable = true, description = "JPA 엔티티 단계면 그 테이블 (AS-1 AC4). 다른 단계는 null")
                EntityTable table) {

    /** 서버에서 도는 JS·TS 함수 단계의 layer (AS-1 AC6). 파일 layer는 js지만 화면 코드가 아니다. */
    public static final String SERVER = "server";

    public RouteStep(
            int order,
            String layer,
            long fileId,
            String path,
            String symbol,
            Integer startLine,
            Integer endLine,
            String sentence,
            boolean grounded) {
        this(order, layer, fileId, path, symbol, startLine, endLine, sentence, grounded, null);
    }

    RouteStep withOrder(int value) {
        return new RouteStep(
                value, layer, fileId, path, symbol, startLine, endLine, sentence, grounded, table);
    }

    RouteStep withSentence(String text, boolean ok) {
        return new RouteStep(
                order, layer, fileId, path, symbol, startLine, endLine, text, ok, table);
    }

    /**
     * 비주인에게 줄 단계: 끝에 이어 붙인 엔티티·서버 함수(AS-1 AC4·AC6)가 선별 밖이면 그것만 뺀다. 확장 단계 때문에 전에 보이던 경로까지 숨지 않게 한다.
     * 나머지 단계가 선별 파일인지는 부르는 쪽이 본다.
     */
    public static List<RouteStep> withoutHiddenTail(List<RouteStep> steps, Set<Long> selected) {
        int end = steps.size();
        while (end > 0 && steps.get(end - 1).hiddenTail(selected)) {
            end--;
        }
        return steps.subList(0, end);
    }

    private boolean hiddenTail(Set<Long> selected) {
        return (table != null || SERVER.equals(layer)) && !selected.contains(fileId);
    }
}
