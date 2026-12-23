package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 분석 하나의 면접 예상 질문 (I-1a 3절). DONE이 아니면 generatedAt이 null, questions는 이전 묶음이 남아 있을 때만 있다 (#460). */
@Schema(description = "면접 예상 질문")
public record InterviewResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "41")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "생성 상태. NONE은 요청한 적 없음",
                        example = "DONE")
                InterviewStatus status,
        @Schema(
                        description =
                                "실패 사유 코드. FAILED이거나, 다시 만들기가 실패해 이전 묶음으로 DONE에 돌아왔을 때(#473) 있다. 그"
                                        + " 밖에는 null",
                        example = "LLM_503",
                        nullable = true,
                        allowableValues = {"ANALYSIS_500", "LLM_502", "LLM_503"})
                String errorCode,
        @Schema(
                        description = "사용자에게 보여 줄 실패 사유. errorCode가 없으면 null",
                        example = "AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.",
                        nullable = true)
                String errorMessage,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "남은 다시 만들기 횟수 (DONE 기준, 최소 0). 다시 만들기가 인프라"
                                        + " 실패(LLM_503·ANALYSIS_500)로 끝나면 쓴 횟수를 돌려준다 (#473)",
                        example = "1")
                int regenerationsLeft,
        @Schema(
                        description = "마지막으로 DONE이 된 시각. DONE이 아니면 null",
                        example = "2026-11-30T14:05:00+09:00",
                        nullable = true)
                OffsetDateTime generatedAt,
        @Schema(
                        description =
                                "이 질문을 만들 때 쓴 담당 폴더 (T-1b, 팀 프로젝트에서 고른 내 담당). 담당 없이 만들었거나 DONE이 아니면"
                                        + " null",
                        example = "[\"frontend/src/views\"]",
                        nullable = true)
                List<String> ownedPaths,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "팀 프로젝트 분석인지 (WP-9 T4: 내가 멤버인 팀이 같은 저장소 주소를 팀 프로젝트로 등록함). false면"
                                        + " 화면이 담당 폴더 안내를 보이지 않는다",
                        example = "true")
                boolean teamProject,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "답이 1개 이상인 질문 수 (I-1b). questions가 null이면 0",
                        example = "2")
                int answeredQuestionCount,
        @Schema(
                        description =
                                "지금 묶음 질문 (no 오름차순, 5~12개). DONE이면 지금 묶음이고, PENDING(다시 만드는"
                                    + " 중)·FAILED(다시 만들기 실패)여도 이전 묶음이 남아 있으면 그 질문·답을 준다 (#460). 묶음이"
                                    + " 없으면 null. 답은 PENDING(다시 만드는 중)이 아니면 보낼 수 있다 (#473)",
                        nullable = true)
                List<Question> questions,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "보관한 지난 묶음 수 (#460). 다시 만들기가 성공하면 이전 묶음을 지우지 않고 보관한다."
                                        + " GET .../interview/archives로 본다",
                        example = "1")
                int archivedSetCount) {

    @Schema(name = "InterviewArchivedSet", description = "보관한 지난 질문 묶음 (#460)")
    public record ArchivedSet(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "묶음 번호 (면접마다 1부터, 클수록 최근)",
                            example = "1")
                    int generation,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "보관한 시각 (다음 묶음이 만들어진 때)",
                            example = "2026-12-11T15:20:00+09:00")
                    OffsetDateTime archivedAt,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "그 묶음의 질문과 내 답 (no 오름차순, 읽기 전용)"))
                    List<Question> questions) {}

    @Schema(name = "InterviewQuestion", description = "면접 질문 하나")
    public record Question(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "질문 ID",
                            example = "301")
                    long id,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "번호 (1부터)",
                            example = "1")
                    int no,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "범주: 구조·기술 선택 이유·핵심 흐름·한계와 개선·내가 안 만든 부분(NOT_MINE, T-1b)",
                            example = "STRUCTURE")
                    InterviewCategory category,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "질문 (300자 이내)",
                            example = "글 작성 기능을 controller·service·mapper로 나눈 이유는 무엇인가요?")
                    String question,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "답의 핵심 포인트 (1~5개, 항목 200자 이내)"),
                            schema = @Schema(example = "ArticleController는 요청 검증과 응답 변환만 한다"))
                    List<String> keyPoints,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "근거 코드 (1~3개)"))
                    List<InterviewEvidence> evidence,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "관련 개념 카드 (0~3개, 지금 숨김이 아닌 카드만)"))
                    List<ConceptRef> concepts,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "이 질문에 쓴 내 답과 AI 피드백 (최신순, I-1b)"))
                    List<InterviewAnswerResponse> answers,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "유형 (AU-1 AC42): 설계 이유·문제 해결·기초 개념·개선. 옛 질문은 범주로 매핑한 값",
                            example = "DESIGN")
                    InterviewQuestionType type,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description =
                                                    "꼬리 질문 (AU-1 AC41, 0개 또는 2~3개, 왜 → 대안 → 검증 →"
                                                            + " 한계·원리 순)"))
                    List<InterviewFollowUp> followUps,
            @Schema(
                            nullable = true,
                            description = "흐름 면접 질문이면 그 흐름 단원 ID (UX-8a AC18). 아니면 null",
                            example = "42")
                    Long flowUnitId,
            @Schema(
                            nullable = true,
                            description = "자소서에서 만든 질문이면 그 자소서 검증 ID (FR-1f AC67). 아니면 null",
                            example = "31")
                    Long coverLetterId,
            @Schema(
                            nullable = true,
                            description = "자소서 질문이 나온 문장 번호 (1부터, FR-1f AC69). 아니면 null",
                            example = "2")
                    Integer coverLetterSentenceNo) {}

    @Schema(name = "InterviewConceptRef", description = "관련 개념 카드")
    public record ConceptRef(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "카드 ID",
                            example = "12")
                    long id,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "카드 이름",
                            example = "계층형 아키텍처")
                    String name) {}
}
