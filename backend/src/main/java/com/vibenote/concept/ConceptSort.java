package com.vibenote.concept;

/** 카드 목록 정렬 (F-09). SQL은 ConceptMapper.xml의 {@code <choose>}가 고정 문자열로 고른다. */
public enum ConceptSort {
    /** wish_count DESC, avg_rating DESC, id ASC. */
    POPULAR,
    /** created_at DESC, id DESC. */
    LATEST,
    /**
     * 내 수준 난이도 카드 먼저, 그 안은 POPULAR 순 (K-2a AC8). 로그인 회원의 기본값이고, 수준을 모르면(비로그인) POPULAR로 바뀐다 ({@code
     * ConceptSearchRequest.sortFor}).
     */
    LEVEL_FIRST,
}
