package com.vibenote.interview;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageCounter;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * 면접 답 피드백 하루 사용량: 오늘 만든 답 중 FAILED가 아닌 것 (F-28a AC1·AC3). 다시 시도(FAILED → PENDING)는 같은 행이라 그 답을 만든
 * 날의 사용량으로 다시 센다. 면접 질문을 다시 만들면 답이 CASCADE로 지워져 덜 세지는데, 다시 만들기는 분석당 2회라 받아들인다 (결정로그 12-03).
 */
@Component
class InterviewFeedbackUsageCounter implements AiUsageCounter {

    private final InterviewMapper mapper;

    InterviewFeedbackUsageCounter(InterviewMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public AiLimitKind kind() {
        return AiLimitKind.INTERVIEW_FEEDBACK;
    }

    @Override
    public long countSince(long userId, LocalDateTime since) {
        return mapper.countFeedbackSince(userId, since);
    }
}
