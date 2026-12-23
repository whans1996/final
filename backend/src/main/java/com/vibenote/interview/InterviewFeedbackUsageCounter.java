package com.vibenote.interview;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageCounter;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * 면접 답 피드백 하루 사용량: 오늘 요청한(보냄·다시 시도) 사용 기록 수 (F-28a AC1·AC3·AC4). 답 행이 아니라 {@code
 * interview_feedback_usages}를 세므로 분석을 지워 답이 사라져도 횟수는 남는다 (V92). 실패한 답의 기록은 지운다.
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
