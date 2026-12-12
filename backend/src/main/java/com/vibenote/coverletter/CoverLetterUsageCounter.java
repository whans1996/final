package com.vibenote.coverletter;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageCounter;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** 자소서 확인 하루 사용량: 오늘 요청한 검증 중 FAILED가 아닌 것, CHECK·MATERIAL 합 (WP-9 AC8, 4절). */
@Component
class CoverLetterUsageCounter implements AiUsageCounter {

    private final CoverLetterMapper mapper;

    CoverLetterUsageCounter(CoverLetterMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.COVER_LETTER;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return mapper.countSince(userId, since);
    }
}
