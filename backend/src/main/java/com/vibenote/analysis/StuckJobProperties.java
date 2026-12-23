package com.vibenote.analysis;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 멈춘 작업 감시 기준 (WP-2 AC25, N3). 감시 주기는 {@code jobs.stuck.cron}(기본 5분마다, {@code -}면 끔)이고 {@link
 * StuckJobWatchdog}이 읽는다.
 *
 * @param analysis 분석·수준 전환이 이보다 오래 진행 중이면 멈춘 것으로 본다 (분석은 마지막 단계 갱신, 수준 전환은 요청 시각부터)
 * @param task 실행 흐름·면접 질문·소개 자료·면접 답 피드백·파일 설명이 이보다 오래 PENDING이면 멈춘 것으로 본다
 * @param question 코드 질문(요청 때 동기로 답함)이 이보다 오래 PENDING이면 멈춘 것으로 본다 (O-1a AC7, LLM 대기 상한 + 여유)
 * @param fullRun 전체 파일 해설이 마지막 진행 뒤 이보다 오래 RUNNING·PENDING이면 PARTIAL(STUCK)로 둔다 (AX-1 AC5)
 */
@ConfigurationProperties("jobs.stuck")
public record StuckJobProperties(
        @DefaultValue("30m") Duration analysis,
        @DefaultValue("15m") Duration task,
        @DefaultValue("10m") Duration question,
        @DefaultValue("60m") Duration fullRun) {}
