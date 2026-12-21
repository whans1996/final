package com.vibenote.analysis.flow.unit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 흐름 단원 설정 (UX-8, {@code analysis.flow-units.*}).
 *
 * @param ui 되돌리기 스위치 (환경변수 {@code FLOW_UNITS_UI}). false면 목록이 {@code ui=CLASSIC}을 준다. 흐름 생성·API는 계속
 *     동작한다 (AC21, 결정 Q1)
 * @param max 분석당 흐름 단원 상한 (AC1)
 * @param min 목표 하한. 후보가 이보다 적어도 있는 만큼(0~2개) 만든다 (AC3)
 */
@ConfigurationProperties("analysis.flow-units")
public record FlowUnitProperties(
        @DefaultValue("true") boolean ui, @DefaultValue("5") int max, @DefaultValue("3") int min) {}
