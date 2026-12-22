package com.vibenote.analysis.journey;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** UX-7 AC49 학습 길 4단계 진행과 다음 할 일 (보는 사람 기준, AC51). */
@Schema(description = "분석 하나의 학습 길(읽기·정리·풀기·말하기) 진행")
public record JourneyResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Read read,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Organize organize,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Solve solve,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Speak speak,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Next next) {

    @Schema(description = "읽기: 지도 투어와 읽는 순서 파일")
    public record Read(
            @Schema(description = "코드 지도 따라 읽기를 끝냈는지", example = "true") boolean tourDone,
            @Schema(description = "읽는 순서 파일 중 읽은 수", example = "2") int readFiles,
            @Schema(description = "읽는 순서 파일 수", example = "6") int totalFiles,
            @Schema(description = "이 단계를 마친 것으로 보는 읽은 파일 수 (최대 3)", example = "3") int goal,
            @Schema(description = "읽음 표시한 파일 id (읽는 순서 밖 파일 포함)", example = "[101, 105]")
                    List<Long> readFileIds,
            @Schema(description = "단계를 마쳤는지", example = "false") boolean done) {}

    @Schema(description = "정리: 이 분석의 개념 카드 읽기")
    public record Organize(
            @Schema(description = "이 분석 개념 중 내가 읽은 카드 수", example = "2") int checked,
            @Schema(description = "목표 (최대 5, 연결된 개념이 적으면 그 수)", example = "5") int goal,
            @Schema(description = "이 분석에 연결된 개념 수", example = "9") int linked,
            @Schema(description = "단계를 마쳤는지", example = "false") boolean done) {}

    @Schema(description = "풀기: 이 분석 퀴즈")
    public record Solve(
            @Schema(description = "한 번이라도 답한 문항 수", example = "3") int answered,
            @Schema(description = "숨기지 않은 문항 수 (퀴즈 없으면 0)", example = "8") int total,
            @Schema(description = "전체 문항을 제출한 적이 있는지", example = "false") boolean submitted,
            @Schema(
                            description = "이 화면에서 퀴즈를 풀 수 있는 사람인지 (분석 주인). 아니면 단계를 마친 것으로 본다",
                            example = "true")
                    boolean available,
            @Schema(
                            description =
                                    "퀴즈 생성이 실패해 문항이 없는지 (TR-1 AC5, 주인만). 참이면 풀기를 끝난 것으로 보지 않는다",
                            example = "false")
                    boolean failed,
            @Schema(description = "실패한 퀴즈를 다시 만들 수 있는 남은 횟수 (실패가 아니면 0)", example = "0")
                    int retryLeft,
            @Schema(description = "단계를 마쳤는지", example = "false") boolean done) {}

    @Schema(description = "말하기: 면접 질문 답 (분석 주인만)")
    public record Speak(
            @Schema(description = "답을 쓴 질문 수", example = "1") int answered,
            @Schema(description = "목표 (최대 3)", example = "3") int goal,
            @Schema(description = "지금 묶음의 면접 질문 수 (없으면 0)", example = "10") int questions,
            @Schema(description = "면접 질문을 쓸 수 있는 사람인지 (분석 주인)", example = "true") boolean available,
            @Schema(description = "단계를 마쳤는지", example = "false") boolean done) {}

    @Schema(description = "지금 할 일 하나")
    public record Next(
            @Schema(
                            description = "할 일 종류",
                            allowableValues = {
                                "TOUR",
                                "FILE",
                                "CONCEPT",
                                "QUIZ",
                                "QUIZ_FAILED",
                                "INTERVIEW",
                                "FLOW_UNIT",
                                "DONE"
                            },
                            example = "FILE")
                    String kind,
            @Schema(
                            nullable = true,
                            description = "대상 id (FILE은 파일 id, CONCEPT은 카드 id)",
                            example = "105")
                    Long targetId,
            @Schema(
                            nullable = true,
                            description = "대상 이름 (파일 경로·카드 이름)",
                            example = "src/api/study.js")
                    String name,
            @Schema(nullable = true, description = "FLOW_UNIT의 흐름 ID (UX-8a AC20)", example = "42")
                    Long unitId,
            @Schema(nullable = true, description = "FLOW_UNIT의 흐름 이름", example = "할 일 추가")
                    String title,
            @Schema(
                            nullable = true,
                            description = "FLOW_UNIT의 처음 안 끝난 단계",
                            allowableValues = {"READ", "CHECK", "EXPLAIN", "INTERVIEW"},
                            example = "CHECK")
                    String stage) {

        public Next(String kind, Long targetId, String name) {
            this(kind, targetId, name, null, null, null);
        }

        static Next flowUnit(long unitId, String title, String stage) {
            return new Next("FLOW_UNIT", null, null, unitId, title, stage);
        }
    }
}
