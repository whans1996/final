package com.vibenote.analysis.usage;

import java.time.LocalDateTime;

/**
 * 한 종류의 AI 사용 횟수를 그 기능의 도메인이 센다 (F-28a 5.1절). 다른 도메인의 Mapper를 {@link AiUsageService}가 직접 부르지 않게
 * 기능마다 빈 하나를 둔다 (분석 → {@code analysis}, 면접 피드백 → {@code interview}, 오답 해설 → F-31).
 */
public interface AiUsageCounter {

    AiLimitKind kind();

    /** {@code since} 이후 그 회원이 쓴 횟수. 실패한 요청은 세지 않는다. */
    long countSince(long userId, LocalDateTime since);
}
