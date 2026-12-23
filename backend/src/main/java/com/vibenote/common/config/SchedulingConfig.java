package com.vibenote.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * {@code @Scheduled} 작업을 켠다 (끝난 챌린지 다시 세기 #146, 멈춘 작업 감시, 뉴스 수집 FR-1f 등). 스레드 수는 {@code
 * spring.task.scheduling.pool.size}(2): 오래 걸리는 뉴스 수집이 다른 작업을 막지 않게 한다.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {}
