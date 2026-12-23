package com.vibenote.analysis.version;

/** 기준 분석과 비교한 파일 하나의 변화 (P-1b AC2). 기준 분석이 없으면 값이 없다(NULL). */
public enum ChangeType {
    /** 기준 분석에 같은 경로가 없다. */
    ADDED,
    /** 같은 경로가 있지만 원문 해시가 다르다. */
    MODIFIED,
    /** 같은 경로·같은 원문 해시. */
    UNCHANGED
}
