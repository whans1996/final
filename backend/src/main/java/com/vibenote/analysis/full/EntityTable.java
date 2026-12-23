package com.vibenote.analysis.full;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * JPA 엔티티 단계의 테이블 (AS-1 AC4).
 *
 * @param name {@code @Table(name = "…")}에 적힌 이름. 적혀 있지 않거나 문자열이 아니면 null이고 화면은 "코드에서 확인하지 못함"으로 보인다
 */
@Schema(description = "JPA 엔티티 단계의 테이블")
public record EntityTable(
        @Schema(
                        nullable = true,
                        description = "@Table에 적힌 이름. 코드에서 확인하지 못하면 null",
                        example = "posts")
                String name) {}
