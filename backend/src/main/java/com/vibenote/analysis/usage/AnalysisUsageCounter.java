package com.vibenote.analysis.usage;

import com.vibenote.analysis.AnalysisMapper;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** 분석 하루 사용량: FAILED가 아닌 분석, soft delete 포함 (F-05a AC4와 같은 규칙). */
@Component
class AnalysisUsageCounter implements AiUsageCounter {

    private final AnalysisMapper analysisMapper;

    AnalysisUsageCounter(AnalysisMapper analysisMapper) {
        this.analysisMapper = analysisMapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.ANALYSIS;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return analysisMapper.countRequestedSince(userId, since);
    }
}
