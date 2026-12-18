package com.vibenote.analysis.full;

/** 변경 지도의 비교 기준 분석 (AX-1 AC32). 버전 정보가 없는 분석이면 versionNumber는 null. */
public record MapBase(long analysisId, Integer versionNumber) {}
