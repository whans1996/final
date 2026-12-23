package com.vibenote.common.mybatis;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * LIKE 검색어 이스케이프 (F-09 AC3·F-16 keyword·WP-13a AC17이 함께 쓴다). ConceptServiceTest·PostServiceTest에서
 * 옮김.
 */
class LikeEscapeTest {

    @Test
    void 느낌표_퍼센트_밑줄을_느낌표로_감싸고_나머지는_그대로다() {
        assertThat(LikeEscape.escape("jwt")).isEqualTo("jwt");
        assertThat(LikeEscape.escape("트랜잭션")).isEqualTo("트랜잭션");
        assertThat(LikeEscape.escape("100%")).isEqualTo("100!%");
        assertThat(LikeEscape.escape("snake_case")).isEqualTo("snake!_case");
        assertThat(LikeEscape.escape("c!d")).isEqualTo("c!!d");
        assertThat(LikeEscape.escape("!%_")).isEqualTo("!!!%!_");
    }

    @Test
    void null이면_null이다() {
        assertThat(LikeEscape.escape(null)).isNull();
    }
}
