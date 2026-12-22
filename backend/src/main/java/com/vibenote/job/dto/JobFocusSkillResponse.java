package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * 목표 공고가 원하는 스킬 하나를 이 분석의 내 코드·내 이해도와 대조한 것 (FR-1f AC70). 스킬은 공고 본문에서 카드 이름·별칭 사전으로 뽑은 키워드다(UX-7
 * AC83, AI 없음).
 */
@Schema(description = "공고 요구 스킬 하나의 코드 근거·이해도·빈칸 추천")
public record JobFocusSkillResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "공고에서 찾은 말",
                        example = "Spring Boot")
                String keyword,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "대표 카드 ID",
                        example = "35")
                long conceptId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "대표 카드 이름",
                        example = "스프링 부트 자동 구성")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 분석 코드에서 그 개념이 쓰인 자리 (없으면 빈 배열)")
                List<Evidence> evidence,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이해했는지 = explained 또는 learned",
                        example = "false")
                boolean understood,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "근거 파일을 지나는 흐름 단원을 내 말로 설명해 통과했는지",
                        example = "false")
                boolean explained,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그 카드가 학습함(퀴즈 정답·복습 완료)인지",
                        example = "false")
                boolean learned,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "빈칸인지 = 코드 근거가 없거나 아직 이해하지 못함",
                        example = "true")
                boolean gap,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "빈칸이면 볼 개념 카드 (빈칸이 아니면 빈 배열)")
                List<Card> cards,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "빈칸이면 배울 흐름 단원: 근거 파일을 지나고 아직 설명 통과하지 않은 단원, 번호순 최대 3개 (없으면 빈"
                                        + " 배열)")
                List<FlowUnit> flowUnits) {

    @Schema(description = "코드 근거 자리")
    public record Evidence(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "파일 ID",
                            example = "41")
                    long fileId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "파일 경로",
                            example = "src/main/java/com/example/TodoService.java")
                    String path,
            @Schema(description = "첫 줄. 줄 범위가 파일 안일 때만", example = "12", nullable = true)
                    Integer startLine,
            @Schema(description = "끝 줄. startLine이 null이면 null", example = "30", nullable = true)
                    Integer endLine) {}

    @Schema(description = "추천 개념 카드")
    public record Card(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "카드 ID",
                            example = "35")
                    long id,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "카드 이름",
                            example = "스프링 부트 자동 구성")
                    String name) {}

    @Schema(description = "추천 흐름 단원")
    public record FlowUnit(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "흐름 단원 ID",
                            example = "41")
                    long id,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "흐름 이름",
                            example = "로그인")
                    String title) {}
}
