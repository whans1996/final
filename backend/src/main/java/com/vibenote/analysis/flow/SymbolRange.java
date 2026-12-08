package com.vibenote.analysis.flow;

/** 파일 안 선언 블록의 줄 범위 (1부터, 양 끝 포함, WP-5 AC1). */
public record SymbolRange(int start, int end) {}
