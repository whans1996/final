package com.vibenote.analysis.full;

import java.util.List;

/**
 * 파일 요약의 덧붙임 (file_digests.extra JSON). JSON 열에 담으므로 null이 올 수 있는 값은 래퍼·참조 타입이다.
 *
 * @param verifies 테스트가 검증하는 것 (AC26)
 * @param targets 테스트 대상 경로 (인덱스에 실존하는 것만, AC26)
 * @param schemaChange 마이그레이션이 만들거나 바꾼 테이블·열 (SQL에 실존하는 이름만, AC27)
 * @param layerGuess 요약이 고른 층 (평가 러너의 층 분류 일치율, AC45)
 */
public record DigestExtra(
        String verifies, List<String> targets, List<String> schemaChange, String layerGuess) {

    public static final DigestExtra EMPTY = new DigestExtra(null, List.of(), null, null);
}
