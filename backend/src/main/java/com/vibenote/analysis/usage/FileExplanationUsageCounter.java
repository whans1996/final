package com.vibenote.analysis.usage;

import com.vibenote.analysis.AnalysisMapper;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** 요청 시 파일 설명 하루 사용량: 내 분석(soft delete 포함) 파일 중 요청 시각이 since 이후이고 PENDING·DONE인 것 (F-28b AC7). */
@Component
class FileExplanationUsageCounter implements AiUsageCounter {

    private final AnalysisMapper analysisMapper;

    FileExplanationUsageCounter(AnalysisMapper analysisMapper) {
        this.analysisMapper = analysisMapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.FILE_EXPLANATION;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return analysisMapper.countFileExplainSince(userId, since);
    }
}
