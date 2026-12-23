package com.vibenote.concept.track;

/**
 * 트랙 한 행과 공개 카드 수·내가 읽은 카드 수 (UX-7 AC74). SELECT 컬럼 순서가 생성자 순서와 같아야 한다 (ConceptTrackMapper.xml).
 */
public record ConceptTrackRow(
        String trackKey, String name, String description, long cardCount, long readCount) {}
