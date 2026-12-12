package com.vibenote.analysis.flow;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageCounter;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** 실행 흐름 하루 사용량 (#458): 접수 기록 중 흐름이 지금 FAILED가 아닌 것. 지운 흐름의 기록도 센다. */
@Component
class FlowUsageCounter implements AiUsageCounter {

    private final FlowMapper flowMapper;

    FlowUsageCounter(FlowMapper flowMapper) {
        this.flowMapper = flowMapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.FLOW;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return flowMapper.countRequestsSince(userId, since);
    }
}
