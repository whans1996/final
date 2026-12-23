package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.full.EntityTable;
import com.vibenote.analysis.full.RouteStep;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 흐름 단원 단계 하나 ({@code analysis_flow_units.steps} JSON, UX-8a AC4·AC11). 파일·메서드·줄·문장은 ROUTE 결과를 복사한
 * 것이고 {@code why}만 {@code flow_unit}이 쓴다. JSON에 담으므로 null일 수 있는 값은 래퍼 타입이다.
 */
@Schema(description = "흐름 단원 단계")
public record FlowUnitStep(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "순서 (1부터)",
                        example = "2")
                Integer order,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "파일 layer (vue·js·controller·service·mapper, 엔티티는 domain). 서버에서 도는"
                                        + " JS·TS 함수는 server",
                        example = "controller")
                String layer,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 ID", example = "101")
                Long fileId,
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
                        description = "요청 경로 단계 문장 (AX-1 ROUTE)",
                        example = "`TodoController.create()`가 본문을 @Valid로 검사하고 서비스로 넘겨요.")
                String sentence,
        @Schema(
                        nullable = true,
                        description = "왜 이 단계가 필요한가 (80자 이내). 생성 실패면 null",
                        example = "잘못된 입력을 업무 로직 전에 막아요.")
                String why,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "문장 속 이름을 코드에서 모두 찾았는가. false면 \"추정\"",
                        example = "true")
                Boolean grounded,
        @Schema(nullable = true, description = "JPA 엔티티 단계면 그 테이블 (AS-1 AC4). 다른 단계는 null")
                EntityTable table) {

    static FlowUnitStep of(RouteStep s, String why) {
        return new FlowUnitStep(
                s.order(),
                s.layer(),
                s.fileId(),
                s.path(),
                s.symbol(),
                s.startLine(),
                s.endLine(),
                s.sentence(),
                why,
                s.grounded(),
                s.table());
    }

    RouteStep asRouteStep() {
        return new RouteStep(
                order,
                layer,
                fileId == null ? 0 : fileId,
                path,
                symbol,
                startLine,
                endLine,
                sentence,
                grounded == null || grounded,
                table);
    }
}
