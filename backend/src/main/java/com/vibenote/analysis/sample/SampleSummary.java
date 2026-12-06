package com.vibenote.analysis.sample;

import com.vibenote.common.Level;

/** 샘플 목록 한 행 (DB). */
public record SampleSummary(
        long analysisId,
        String title,
        String projectName,
        Level level,
        int fileCount,
        int conceptCount,
        int quizQuestionCount) {}
