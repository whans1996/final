package com.vibenote.interview;

import com.vibenote.reviewplan.ReviewAction;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** 면접 답 하나와 AI 피드백 (I-1b 3절). DONE이 아니면 feedback·feedbackAt이 null. */
@Schema(description = "면접 답과 AI 피드백")
public record InterviewAnswerResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "답 ID", example = "901")
                long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "질문 ID", example = "301")
                long questionId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "피드백 생성 상태",
                        example = "DONE")
                InterviewAnswerStatus status,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 답 (앞뒤 공백을 뗀 값)",
                        example = "ArticleService가 @Transactional로 글 저장과 태그 연결을 한 번에 처리합니다.")
                String answer,
        @Schema(
                        description = "실패 사유 코드. FAILED가 아니면 null",
                        example = "LLM_503",
                        nullable = true,
                        allowableValues = {"ANALYSIS_500", "LLM_502", "LLM_503"})
                String errorCode,
        @Schema(
                        description = "사용자에게 보여 줄 실패 사유. FAILED가 아니면 null",
                        example = "피드백 생성이 중단되었습니다. 다시 시도해 주세요.",
                        nullable = true)
                String errorMessage,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "답을 보낸 시각",
                        example = "2026-12-03T10:12:00+09:00")
                OffsetDateTime createdAt,
        @Schema(
                        description = "피드백이 만들어진 시각. DONE이 아니면 null",
                        example = "2026-12-03T10:12:18+09:00",
                        nullable = true)
                OffsetDateTime feedbackAt,
        @Schema(description = "AI 피드백. DONE이 아니면 null", nullable = true) Feedback feedback,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "버전: 그 질문의 내 답 중 만든 순 번호(1부터). 꼬리 답은 같은 원래 답의 꼬리 답끼리 센다",
                        example = "2")
                int version,
        @Schema(description = "꼬리 질문 답이면 원래 답 ID", example = "900", nullable = true)
                Long followUpOf,
        @Schema(description = "꼬리 질문 답이면 그 꼬리 질문 글", example = "중간에 실패하면 어떻게 되나요?", nullable = true)
                String followUpQuestion,
        @Schema(
                        description =
                                "꼬리 답이면 채점한 꼬리 질문의 핵심 포인트 (#460, coveredPoints·missedPoints가 이"
                                    + " 번호다). 비었으면 포인트 없이 등급만 매겼다. 원래 답과 #460 전에 만든 꼬리 답(원래 질문 포인트로"
                                    + " 채점)은 null",
                        example = "[\"체크 예외는 기본으로 롤백하지 않는다\"]",
                        nullable = true)
                List<String> followUpKeyPoints,
        @Schema(description = "답을 쓰는 데 걸린 초. 타이머를 끄고 보냈으면 null", example = "95", nullable = true)
                Integer elapsedSeconds,
        @Schema(
                        description =
                                "저장한 꼬리 질문(질문의 followUps)에 한 답이면 그 번호 1~3 (AU-1 AC45). 아니면 null",
                        example = "1",
                        nullable = true)
                Integer followUpNo,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "답을 쓴 방법 (FR-1e AC60). 옛 답은 TEXT",
                        example = "VOICE")
                AnswerSource source,
        @Schema(description = "음성 답의 전달력 (AC61). 글 답이면 null", nullable = true)
                AnswerDelivery delivery,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        description =
                                                "주장별 코드 대조 (AC53~AC55, 0~5개). DONE이 아니거나 대조가 실패했으면"
                                                        + " null",
                                        nullable = true))
                List<AnswerClaim> claims,
        @Schema(description = "항목 점수 (AC56). DONE이 아니거나 대조가 실패했으면 null", nullable = true)
                AnswerRubric rubric) {

    @Schema(name = "InterviewFeedback", description = "답 피드백")
    public record Feedback(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "등급: GOOD 모든 포인트·개념 오류 없음, PARTIAL 일부, WEAK 짚은 포인트 없음",
                            example = "PARTIAL")
                    FeedbackGrade grade,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "짚은 핵심 포인트 번호 (질문 keyPoints의 1부터 센 번호)"),
                            schema = @Schema(example = "1"))
                    List<Integer> coveredPoints,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "빠진 핵심 포인트 번호"),
                            schema = @Schema(example = "3"))
                    List<Integer> missedPoints,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "개념 오류 (0~3개)"))
                    List<ConceptError> conceptErrors,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "보완 방향 (600자 이내)",
                            example = "ArticleMapper.xml이 SQL을 맡는다는 점을 더하면 레이어 책임까지 설명할 수 있습니다.")
                    String advice,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "빠지거나 틀린 개념의 복습 추가 결과 (개념 id 오름차순)"))
                    List<Review> review,
            @Schema(
                            description = "힌트: 핵심 포인트를 직접 말하지 않고 생각할 방향만 (150자 이내). 없으면 null",
                            example = "글 저장과 태그 연결이 어떤 순서로 일어나는지 떠올려 보세요.",
                            nullable = true)
                    String hint,
            @Schema(
                            description = "꼬리 질문: 답에서 이어지는 질문 하나 (200자 이내). 없으면 null",
                            example = "태그 연결이 실패하면 글 저장은 어떻게 되나요?",
                            nullable = true)
                    String followUp,
            @Schema(description = "답에 들어갈 3요소가 들어갔는지 (AU-1 AC44). 옛 피드백은 null", nullable = true)
                    Elements elements,
            @Schema(
                            description =
                                    "첫 문장이 결론인지 (AU-1 AC44). false면 \"결론 먼저\" 안내. 옛 피드백은 null",
                            example = "false",
                            nullable = true)
                    Boolean conclusionFirst,
            @Schema(description = "빠진 요소마다 한 줄 보충 예시 (AU-1 AC44). 옛 피드백은 null", nullable = true)
                    ElementTips elementTips,
            @Schema(
                            description =
                                    "꼬리 질문이 내 코드에서 나왔으면 그 근거 줄 (FR-1e AC57). 누르면 지도 방 그 줄. 아니면"
                                            + " null",
                            nullable = true)
                    InterviewEvidence followUpEvidence) {}

    @Schema(name = "InterviewFeedbackElements", description = "답에 들어갈 3요소 (들어감 true)")
    public record Elements(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "근거: 내 코드에서 무엇을 왜",
                            example = "true")
                    boolean evidence,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "대안 비교",
                            example = "false")
                    boolean alternative,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "결과 또는 검증",
                            example = "true")
                    boolean result) {}

    @Schema(name = "InterviewFeedbackElementTips", description = "빠진 요소의 한 줄 보충 예시 (들어간 요소는 null)")
    public record ElementTips(
            @Schema(description = "근거 보충", nullable = true) String evidence,
            @Schema(
                            description = "대안 비교 보충",
                            example = "컨트롤러에서 매퍼를 바로 부르는 방법도 검토했다고 말해 보세요.",
                            nullable = true)
                    String alternative,
            @Schema(description = "결과·검증 보충", nullable = true) String result) {}

    @Schema(name = "InterviewConceptError", description = "답의 개념 오류")
    public record ConceptError(
            @Schema(
                            description = "내 답에서 틀린 부분 (200자 이내). 답 원문에 그대로 있을 때만, 아니면 null (#460)",
                            example = "중간에 실패하면 둘 다 되돌아갑니다",
                            nullable = true)
                    String quote,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "바로잡기 (300자 이내)",
                            example = "@Transactional은 기본으로 RuntimeException일 때만 되돌립니다.")
                    String correction,
            @Schema(description = "관련 카드. 없거나 지금 숨김이면 null", nullable = true)
                    InterviewResponse.ConceptRef concept) {}

    @Schema(name = "InterviewReviewOutcome", description = "개념 하나의 복습 추가 결과")
    public record Review(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "카드 ID",
                            example = "12")
                    long conceptId,
            @Schema(
                            description = "카드 이름. 지금 숨김이거나 지워졌으면 null",
                            example = "계층형 아키텍처",
                            nullable = true)
                    String conceptName,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description =
                                    "ADDED 복습에 새로 넣음, ALREADY_PLANNED 이미 TODO가 있음, CARD_PENDING 검수"
                                            + " 중 카드라 넣었고 공개되면 보임, NO_CARD 카드가 없거나 숨김이라 넣지 않음",
                            example = "ADDED",
                            allowableValues = {
                                "ADDED",
                                "ALREADY_PLANNED",
                                "CARD_PENDING",
                                "NO_CARD"
                            })
                    ReviewAction action,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            nullable = true,
                            description = "복습 계획 날짜 (Asia/Seoul). NO_CARD면 null",
                            example = "2026-12-04")
                    LocalDate planDate) {}
}
