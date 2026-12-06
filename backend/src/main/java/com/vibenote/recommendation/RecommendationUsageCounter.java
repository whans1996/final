package com.vibenote.recommendation;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageCounter;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** 추천 이유 LLM 호출 하루 사용량 (WP-4 AC3): 성공·형식 오류·실패를 모두 1회로 센다 (R18). */
@Component
class RecommendationUsageCounter implements AiUsageCounter {

    private final RecommendationMapper mapper;

    RecommendationUsageCounter(RecommendationMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.RECOMMENDATION;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return mapper.countLlmCallsSince(userId, since);
    }
}
