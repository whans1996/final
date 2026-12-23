package com.vibenote.concept.dto;

import com.vibenote.common.Level;
import com.vibenote.concept.LearningStatus;
import com.vibenote.concept.domain.Concept;
import com.vibenote.concept.domain.ConceptListRow;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 카드 요약. 카드 목록(F-09), 분석의 개념(F-08), 찜 목록(F-12), 복습(F-15), 추천(F-16)이 같은 모양을 쓴다 (F-00b AC4).
 * 본문·예제·상태는 넣지 않는다. learningStatus·wished·hasNote는 카드 목록(F-09)에서 로그인했을 때만 채우고 다른 API는 null이다
 * (WP-13a).
 */
@Schema(description = "개념 카드 요약")
public record ConceptSummaryResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 ID", example = "12")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "개념 이름",
                        example = "JWT 인증")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "카테고리 (java, spring, web, security, mybatis, vue, database,"
                                        + " javascript, tooling, typescript, react, cs)",
                        example = "security")
                String category,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "난이도",
                        example = "JUNIOR")
                Level difficulty,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "한 줄 요약",
                        example = "서버가 서명한 토큰으로 요청한 사람을 확인하는 방식이다.")
                String summary,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "평균 별점 (0.0~5.0, 소수 1자리. 리뷰가 없으면 0.0)",
                        example = "4.5")
                double avgRating,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "찜 수", example = "12")
                int wishCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description =
                                "내 학습 상태 (WP-13a G4. WRONG 오답 있음 → PLANNED 복습 예정 → LEARNED 학습함 →"
                                    + " READ 읽음 순으로 먼저 맞는 것). 처음이거나 비회원이면 null. 카드 목록 밖 API는 null",
                        allowableValues = {"WRONG", "PLANNED", "LEARNED", "READ"},
                        example = "PLANNED")
                LearningStatus learningStatus,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "내가 찜했는지 (WP-13a I8). 비회원이거나 카드 목록 밖 API면 null",
                        example = "true")
                Boolean wished,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "내 메모가 있는지 (WP-13a I8). 비회원이거나 카드 목록 밖 API면 null",
                        example = "false")
                Boolean hasNote,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description =
                                "입문 수준 한 줄 요약 (UX-7 AC16, 입문 회원 화면이 summary 대신 보인다). 없으면 null",
                        example = "로그인한 사람에게 서버가 도장 찍어 준 출입증이에요.")
                String summaryBeginner) {

    /** 회원 기준 필드(learningStatus·wished·hasNote)를 null로 둔 요약. 카드 목록 밖 API가 쓴다. */
    public ConceptSummaryResponse(
            long id,
            String name,
            String category,
            Level difficulty,
            String summary,
            double avgRating,
            int wishCount) {
        this(id, name, category, difficulty, summary, avgRating, wishCount, null, null, null, null);
    }

    public static ConceptSummaryResponse from(Concept concept) {
        if (concept instanceof ConceptListRow row) {
            return new ConceptSummaryResponse(
                    row.getId(),
                    row.getName(),
                    row.getCategory(),
                    row.getDifficulty(),
                    row.getSummary(),
                    row.getAvgRating().doubleValue(),
                    row.getWishCount(),
                    row.getLearningStatus(),
                    row.getWished(),
                    row.getHasNote(),
                    row.getSummaryBeginner());
        }
        return new ConceptSummaryResponse(
                concept.getId(),
                concept.getName(),
                concept.getCategory(),
                concept.getDifficulty(),
                concept.getSummary(),
                concept.getAvgRating().doubleValue(),
                concept.getWishCount(),
                null,
                null,
                null,
                concept.getSummaryBeginner());
    }
}
