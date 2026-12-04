package com.vibenote.analysis.usage;

import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.level.LevelMapper;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * 분석 하루 사용량: FAILED가 아닌 분석, soft delete 포함 (F-05a AC4와 같은 규칙) + 한도에 세는 수준 전환 작업 (WP-6 AC12, "한도는 분석
 * 1회").
 */
@Component
class AnalysisUsageCounter implements AiUsageCounter {

    private final AnalysisMapper analysisMapper;
    private final LevelMapper levelMapper;

    AnalysisUsageCounter(AnalysisMapper analysisMapper, LevelMapper levelMapper) {
        this.analysisMapper = analysisMapper;
        this.levelMapper = levelMapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.ANALYSIS;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return analysisMapper.countRequestedSince(userId, since)
                + levelMapper.countChargedSince(userId, since);
    }
}
