package com.vibenote.analysis.qa;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageCounter;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** 코드 질문 하루 사용량: 사용 기록 행 수 (WP-11 AC25). 지운 질문은 남고 LLM 실패는 행을 지워 빠진다. */
@Component
class QaUsageCounter implements AiUsageCounter {

    private final CodeQuestionMapper mapper;

    QaUsageCounter(CodeQuestionMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.QA;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return mapper.countUsageSince(userId, since);
    }
}
