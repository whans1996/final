package com.vibenote.concept.dto;

import com.vibenote.common.Level;
import com.vibenote.concept.ConceptSort;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 카드 목록 검색 조건 {@code ?keyword=&category=&difficulty=&sort=&ncsUnit=&status=&scope=} (F-09, K-2a,
 * WP-13a). 페이지는 {@code PageQuery}로 따로 받는다.
 *
 * <p>difficulty·sort·status·scope는 허용되지 않은 값도 {@code details}에 필드별로 알려 주려고 문자열로 받는다 (enum이면 변환 실패가
 * 필드 없이 400이 된다). keyword는 검증 전에 trim하고, 비면 조건 없음(null)으로 둔다.
 */
@Schema(description = "개념 카드 검색 조건")
public record ConceptSearchRequest(
        @Schema(description = "이름·요약 부분 일치 검색어 (trim 후 50자 이하, 대소문자 무시)", example = "jwt")
                @Size(max = 50, message = "검색어는 50자 이하로 입력하세요.")
                String keyword,
        @Schema(
                        description =
                                "카테고리 (java, spring, web, security, mybatis, vue, database,"
                                    + " javascript, tooling, typescript, react, cs). 없는 값이면 빈 목록",
                        example = "security")
                @Size(max = 50, message = "카테고리는 50자 이하여야 합니다.")
                String category,
        @Schema(
                        description = "난이도",
                        allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"},
                        example = "JUNIOR")
                @Pattern(
                        regexp = "BEGINNER|JUNIOR|SENIOR",
                        message = "난이도는 BEGINNER, JUNIOR, SENIOR 중 하나여야 합니다.")
                String difficulty,
        @Schema(
                        description =
                                "정렬 (POPULAR: 찜 수→평점, LATEST: 최신 등록, LEVEL_FIRST: 내 수준 난이도 카드 먼저 그"
                                    + " 안은 인기순). 생략하면 로그인 회원은 LEVEL_FIRST, 비로그인은 POPULAR. 수준을 모르면"
                                    + " LEVEL_FIRST도 POPULAR로 정렬한다",
                        allowableValues = {"POPULAR", "LATEST", "LEVEL_FIRST"},
                        example = "LEVEL_FIRST")
                @Pattern(
                        regexp = "POPULAR|LATEST|LEVEL_FIRST",
                        message = "정렬은 POPULAR, LATEST, LEVEL_FIRST 중 하나여야 합니다.")
                String sort,
        @Schema(description = "NCS 능력단위 코드로 거르기 (K-2a). 없는 코드면 빈 목록", example = "2001020211_23v6")
                @Size(max = 20, message = "능력단위 코드는 20자 이하여야 합니다.")
                String ncsUnit,
        @Schema(
                        description = "내 학습 상태로 거르기 (WP-13a G4). NONE은 상태가 없는(처음) 카드. 비로그인이면 무시한다",
                        allowableValues = {"WRONG", "PLANNED", "LEARNED", "READ", "NONE"},
                        example = "WRONG")
                @Pattern(
                        regexp = "WRONG|PLANNED|LEARNED|READ|NONE",
                        message = "학습 상태는 WRONG, PLANNED, LEARNED, READ, NONE 중 하나여야 합니다.")
                String status,
        @Schema(
                        description =
                                "범위 (WP-13a I8). MINE은 찜했거나 메모가 있거나 학습 상태가 있는 내 카드만. 기본 ALL, 비로그인이면"
                                        + " 무시한다",
                        allowableValues = {"ALL", "MINE"},
                        example = "MINE")
                @Pattern(regexp = "ALL|MINE", message = "범위는 ALL, MINE 중 하나여야 합니다.")
                String scope) {

    public ConceptSearchRequest {
        keyword = blankToNull(keyword);
        category = blankToNull(category);
        difficulty = blankToNull(difficulty);
        sort = blankToNull(sort);
        ncsUnit = blankToNull(ncsUnit);
        status = blankToNull(status);
        scope = blankToNull(scope);
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** 내 카드만 볼지 (WP-13a AC8). 비로그인은 호출자가 무시한다. */
    public boolean mine() {
        return "MINE".equals(scope);
    }

    public Level difficultyValue() {
        return difficulty == null ? null : Level.valueOf(difficulty);
    }

    /**
     * 실제로 쓸 정렬 (K-2a AC8). 생략하면 수준을 아는 회원은 LEVEL_FIRST, 아니면 POPULAR. 수준을 모르면 LEVEL_FIRST도 POPULAR로
     * 바꾼다 (비교할 수준이 없다).
     *
     * @param viewerLevel 로그인 회원의 수준. 비로그인·탈퇴·없는 회원이면 null
     */
    public ConceptSort sortFor(Level viewerLevel) {
        ConceptSort requested =
                sort == null
                        ? (viewerLevel == null ? ConceptSort.POPULAR : ConceptSort.LEVEL_FIRST)
                        : ConceptSort.valueOf(sort);
        return requested == ConceptSort.LEVEL_FIRST && viewerLevel == null
                ? ConceptSort.POPULAR
                : requested;
    }
}
