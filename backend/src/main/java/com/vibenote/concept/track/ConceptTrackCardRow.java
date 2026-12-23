package com.vibenote.concept.track;

/**
 * 트랙 안 공개 카드 한 장 (UX-7 AC74). summaryBeginner는 입문 요약이 없으면 기본 요약이다. SELECT 컬럼 순서가 생성자 순서와 같아야 한다
 * (ConceptTrackMapper.xml).
 */
public record ConceptTrackCardRow(
        long id,
        String name,
        String category,
        String difficulty,
        String summaryBeginner,
        boolean read) {}
