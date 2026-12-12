package com.vibenote.analysis.search;

/** 코드 검색이 읽는 파일 한 개 (원문 포함, WP-11 AC12). */
public record SearchFile(long id, String path, boolean selected, String content) {}
