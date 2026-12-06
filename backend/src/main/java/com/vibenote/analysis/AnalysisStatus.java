package com.vibenote.analysis;

/** 분석 진행 상태 (analyses.status). 단계 순서와 진행률은 AnalysisPipeline이 정한다 (F-05a 5.1절). */
public enum AnalysisStatus {
    /** 접수했고 분석 실행기(2스레드)를 기다리는 중 (WP-4 AC6). 실행기가 시작하면 FETCHING. */
    QUEUED,
    FETCHING,
    FILTERING,
    SELECTING,
    EXPLAINING,
    EXTRACTING,
    QUIZ,
    DONE,
    FAILED
}
