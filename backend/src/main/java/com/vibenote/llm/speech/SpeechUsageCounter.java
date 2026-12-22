package com.vibenote.llm.speech;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageCounter;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * 받아쓰기 하루 사용량 (FR-1e AC62): 오늘 그 회원의 받아쓰기 성공 행 수({@code llm_usage_logs}, 단계 {@link
 * SpeechToTextClient#USAGE_STAGE}). 공급자 실패는 세지 않는다 (횟수 차감 없음).
 */
@Component
class SpeechUsageCounter implements AiUsageCounter {

    private final SpeechUsageMapper mapper;

    SpeechUsageCounter(SpeechUsageMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.SPEECH;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return mapper.countSuccessSince(userId, SpeechToTextClient.USAGE_STAGE, since);
    }
}
