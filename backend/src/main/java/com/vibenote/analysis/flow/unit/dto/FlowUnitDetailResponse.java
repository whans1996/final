package com.vibenote.analysis.flow.unit.dto;

import com.vibenote.analysis.flow.unit.FlowUnitStep;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 흐름 단원 하나 (UX-8a 3.3절). 정답·해설은 담지 않는다 (제출 응답에서만, F-14). */
@Schema(description = "흐름 단원 상세")
public record FlowUnitDetailResponse(
        @Schema(description = "흐름 ID", example = "42") long id,
        @Schema(description = "번호", example = "2") int no,
        @Schema(description = "흐름 이름", example = "할 일 추가") String title,
        @Schema(nullable = true, description = "한 줄 설명") String oneLine,
        @Schema(description = "HTTP 메서드", example = "POST") String method,
        @Schema(description = "요청 경로", example = "/api/todos") String path,
        @Schema(description = "false면 \"추정\"") boolean grounded,
        @Schema(description = "단계 (순서대로)") List<FlowUnitStep> steps,
        @Schema(description = "확인 문항") Checks checks,
        @Schema(description = "면접 질문") Interview interview,
        @Schema(description = "내 말로 설명") SelfExplanation selfExplanation,
        @Schema(description = "내 진행") FlowUnitProgress progress,
        @Schema(
                        description = "처음 안 끝난 단계",
                        allowableValues = {"READ", "CHECK", "EXPLAIN", "INTERVIEW", "DONE"})
                String nextStage,
        @Schema(
                        description = "출처: ROUTE 코드가 고른 요청 경로 흐름, CUSTOM 내가 고른 코드 (FR-1d AC48)",
                        allowableValues = {"ROUTE", "CUSTOM"})
                String source,
        @Schema(
                        description =
                                "생성 상태 (FR-1d AC46). 선택 단원은 PENDING이면 2초마다 다시 부르고, FAILED면 단계·문항 없이"
                                        + " 끝난 것이다",
                        allowableValues = {"PENDING", "DONE", "FAILED"})
                String status) {

    @Schema(name = "FlowUnitChecks", description = "확인 문항 (주인만)")
    public record Checks(
            @Schema(description = "false면 주인이 아니라 볼 수 없음") boolean available,
            @Schema(
                            nullable = true,
                            description = "문항이 든 퀴즈 ID (제출은 POST /api/quizzes/{quizId}/attempts)",
                            example = "77")
                    Long quizId,
            @Schema(description = "문항 (퀴즈가 없거나 비주인이면 빈 배열)") List<Question> questions) {}

    @Schema(name = "FlowUnitCheckQuestion", description = "확인 문항 (정답 없이)")
    public record Question(
            @Schema(description = "문항 ID", example = "901") long id,
            @Schema(
                            description = "유형",
                            allowableValues = {"MCQ", "PREDICT_NEXT"})
                    String type,
            @Schema(description = "문항") String question,
            @Schema(nullable = true, description = "PREDICT_NEXT의 코드 (최대 15줄)") String code,
            @Schema(description = "보기 4개") List<String> choices,
            @Schema(nullable = true, description = "틀리면 돌아갈 단계 순서", example = "2")
                    Integer stepOrder,
            @Schema(
                            nullable = true,
                            description = "내 마지막 결과 (안 풀었으면 null)",
                            allowableValues = {"CORRECT", "WRONG"})
                    String lastResult) {}

    @Schema(name = "FlowUnitInterview", description = "흐름 면접 질문 (주인만)")
    public record Interview(
            @Schema(description = "false면 주인이 아니라 볼 수 없음") boolean available,
            @Schema(description = "질문 (비주인이면 빈 배열)") List<InterviewQuestion> questions) {}

    @Schema(name = "FlowUnitInterviewQuestion", description = "흐름 면접 질문")
    public record InterviewQuestion(
            @Schema(
                            description =
                                    "면접 질문 ID (답은 POST /api/interview-questions/{qid}/answers)",
                            example = "5120")
                    long id,
            @Schema(description = "질문") String question,
            @Schema(description = "다루는 단계 순서") List<Integer> stepOrders,
            @Schema(
                            nullable = true,
                            description = "내 마지막 원래 답 등급 (없으면 null)",
                            allowableValues = {"GOOD", "PARTIAL", "WEAK"})
                    String lastGrade) {}

    @Schema(name = "FlowUnitSelfExplanation", description = "내 말로 설명 요약 (주인만)")
    public record SelfExplanation(
            @Schema(description = "false면 주인이 아니라 쓸 수 없음") boolean available,
            @Schema(nullable = true, description = "내 마지막 설명 (없으면 null)") Last last) {}

    @Schema(name = "FlowUnitSelfExplanationLast", description = "내 마지막 흐름 설명")
    public record Last(
            @Schema(description = "설명 ID", example = "930") long id,
            @Schema(
                            description = "처리 상태",
                            allowableValues = {"PENDING", "DONE", "FAILED"})
                    String status,
            @Schema(nullable = true, description = "통과 여부 (DONE일 때만)") Boolean passed) {}
}
