package com.vibenote.concept.selfexplain;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageCounter;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** 설명 피드백 하루 사용량: 오늘 요청 중 FAILED가 아닌 것, 지운 것 포함 (WP-7 AC33). */
@Component
class SelfExplanationUsageCounter implements AiUsageCounter {

    private final SelfExplanationMapper mapper;

    SelfExplanationUsageCounter(SelfExplanationMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.SELF_EXPLANATION;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return mapper.countSince(userId, since);
    }
}
