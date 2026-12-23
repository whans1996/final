package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 흐름 단원 목록 (UX-8a 3.1절). */
@Schema(description = "흐름 단원 목록")
public record FlowUnitListResponse(
        @Schema(
                        description = "화면 스위치: FLOW_UNITS 흐름 화면, CLASSIC 지금(UX-7) 화면",
                        allowableValues = {"FLOW_UNITS", "CLASSIC"})
                String ui,
        @Schema(
                        description =
                                "OFF 전체 실행 꺼짐, PENDING·RUNNING 만드는 중, DONE, PARTIAL 일부 실패, NONE 고를"
                                        + " 흐름 없음",
                        allowableValues = {"OFF", "PENDING", "RUNNING", "DONE", "PARTIAL", "NONE"})
                String status,
        @Schema(description = "흐름 수와 설명할 수 있는 흐름 수") Summary summary,
        @Schema(description = "흐름 목록 (번호순)") List<Unit> units) {

    @Schema(name = "FlowUnitSummary", description = "흐름 요약")
    public record Summary(
            @Schema(description = "흐름 수 (다 만든 것만, 선택 단원 포함)", example = "5") int total,
            @Schema(description = "통과한 내 말로 설명이 있는 흐름 수", example = "2") int explained) {}

    @Schema(name = "FlowUnitItem", description = "흐름 목록 행")
    public record Unit(
            @Schema(description = "흐름 ID", example = "41") long id,
            @Schema(description = "번호 (1부터)", example = "1") int no,
            @Schema(description = "흐름 이름 (실패하면 METHOD 경로)", example = "로그인") String title,
            @Schema(nullable = true, description = "한 줄 설명 (실패하면 null)") String oneLine,
            @Schema(description = "HTTP 메서드", example = "POST") String method,
            @Schema(description = "요청 경로", example = "/api/auth/login") String path,
            @Schema(description = "단계 수", example = "5") int stepCount,
            @Schema(description = "false면 이름 일부를 코드에서 찾지 못한 \"추정\"") boolean grounded,
            @Schema(description = "내 진행") FlowUnitProgress progress,
            @Schema(
                            description = "처음 안 끝난 단계",
                            allowableValues = {"READ", "CHECK", "EXPLAIN", "INTERVIEW", "DONE"})
                    String nextStage,
            @Schema(
                            description =
                                    "출처: ROUTE 코드가 고른 요청 경로 흐름, CUSTOM 내가 고른 코드로 만든 선택 단원 (FR-1d"
                                        + " AC48). CUSTOM은 method가 CUSTOM이고 path가 고른 모듈 경로나 첫 파일"
                                        + " 경로다",
                            allowableValues = {"ROUTE", "CUSTOM"})
                    String source,
            @Schema(
                            description =
                                    "생성 상태 (FR-1d AC46). 선택 단원만 PENDING(만드는 중)일 수 있고 목록은 FAILED를 빼고"
                                            + " 준다",
                            allowableValues = {"PENDING", "DONE"})
                    String status) {}
}
