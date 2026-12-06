package com.vibenote.recommendation;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 추천 이유 LLM 호출 방식 (WP-4 AC1·AC4, {@code recommendation.*}).
 *
 * @param reasonDeadline 요청이 LLM을 기다리는 최대 시간. 넘으면 규칙 이유로 먼저 답하고 생성은 백그라운드에서 끝까지 한다
 * @param failureBackoff LLM 호출이 실패·형식 오류였을 때 그 회원의 다음 호출까지 기다리는 시간
 */
@ConfigurationProperties("recommendation")
public record RecommendationProperties(
        @DefaultValue("25s") Duration reasonDeadline,
        @DefaultValue("10m") Duration failureBackoff) {}
