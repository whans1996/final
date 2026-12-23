package com.vibenote.common.mybatis;

/**
 * LIKE 패턴의 와일드카드를 글자 그대로 찾도록 {@code !}로 이스케이프한다 (SQL은 {@code ESCAPE '!'}). MySQL 기본 모드에서 백슬래시가 문자열
 * 이스케이프라 쓰지 않는다. 카드·게시글·공개 분석 검색이 함께 쓴다 (WP-13a PR 리뷰로 각 Service의 복사본을 모음).
 */
public final class LikeEscape {

    private LikeEscape() {}

    /** {@code null}이면 {@code null}(검색어 없음)을 그대로 돌려준다. */
    public static String escape(String keyword) {
        if (keyword == null) {
            return null;
        }
        return keyword.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
