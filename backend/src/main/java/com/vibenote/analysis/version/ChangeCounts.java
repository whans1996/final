package com.vibenote.analysis.version;

/** 이번 분석 파일의 변화·설명 개수 (P-1b AC8). 파일 수는 인덱스 전체, 설명 수는 선별 파일 기준이다. */
public record ChangeCounts(
        int added, int modified, int unchanged, int reusedExplanations, int newExplanations) {}
