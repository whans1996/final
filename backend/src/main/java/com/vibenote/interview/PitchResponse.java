package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 분석 하나의 소개 자료 (I-2 3절). DONE이 아니면 content·generatedAt이 null. */
@Schema(description = "프로젝트 소개 자료 (30초·2분 소개, 기술 선택 이유)")
public record PitchResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "41")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "생성 상태. NONE은 요청한 적 없음",
                        example = "DONE")
                InterviewStatus status,
        @Schema(
                        description = "실패 사유 코드. FAILED가 아니면 null",
                        example = "LLM_503",
                        nullable = true,
                        allowableValues = {"ANALYSIS_500", "LLM_502", "LLM_503"})
                String errorCode,
        @Schema(
                        description = "사용자에게 보여 줄 실패 사유. FAILED가 아니면 null",
                        example = "AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.",
                        nullable = true)
                String errorMessage,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "남은 다시 만들기 횟수 (DONE 기준, 최소 0)",
                        example = "1")
                int regenerationsLeft,
        @Schema(
                        description = "마지막으로 DONE이 된 시각. DONE이 아니면 null",
                        example = "2026-12-04T15:20:00+09:00",
                        nullable = true)
                OffsetDateTime generatedAt,
        @Schema(description = "소개 자료. DONE이 아니면 null", nullable = true) Content content,
        @Schema(description = "내가 고친 30초·2분 소개 (I7). 고친 적이 없거나 되돌렸으면 null", nullable = true)
                EditedScript editedScript,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "고친 뒤에 AI 원본을 다시 만들었는지 (DONE이고 generatedAt > editedAt)",
                        example = "false")
                boolean editedBeforeRegeneration) {

    @Schema(name = "PitchEditedScript", description = "내가 고친 소개 스크립트. AI 원본(content)과 따로 둔다")
    public record EditedScript(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "고친 30초 소개")
                    String shortScript,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "고친 2분 소개")
                    String longScript,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "고친 시각",
                            example = "2026-12-08T11:02:00+09:00")
                    OffsetDateTime editedAt) {}

    @Schema(name = "PitchContent", description = "소개 스크립트와 기술 선택 이유")
    public record Content(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "30초 소개 (400자 이하)",
                            example = "글을 쓰고 팔로우한 사람의 글을 모아 보는 블로그 서비스의 백엔드를 만들었습니다.")
                    String shortScript,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "2분 소개 (1,500자 이하)",
                            example = "RealWorld는 Medium 같은 블로그 서비스의 백엔드입니다. …")
                    String longScript,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "기술 선택 이유 (저장 순서, 2~6개)")
                    List<Choice> techChoices) {}

    @Schema(name = "PitchTechChoice", description = "기술 선택 이유 한 항목")
    public record Choice(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "기술·방식 이름",
                            example = "MyBatis")
                    String name,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "이 코드에서의 역할",
                            example = "ArticleReadService가 목록 조회 SQL을 XML로 직접 씁니다.")
                    String role,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "대안 (0~3개)",
                            example = "[\"JPA(Hibernate)\"]")
                    List<String> alternatives,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "포기한 것",
                            example = "SQL을 직접 관리해야 합니다.")
                    String tradeoff,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "근거 코드 (1~3곳)")
                    List<InterviewEvidence> evidence,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "관련 카드 (지금 숨김이 아닌 카드만, 0~2개)")
                    List<InterviewResponse.ConceptRef> concepts) {}
}
