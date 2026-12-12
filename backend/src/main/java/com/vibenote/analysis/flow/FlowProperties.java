package com.vibenote.analysis.flow;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 실행 흐름 설정 ({@code analysis.flow.*}, F-07 5절).
 *
 * @param maxChars 프롬프트에 넣는 코드 합계 상한 (파일당 상한은 {@code analysis.explain.max-file-chars})
 * @param maxFiles 입력 파일 수 상한
 * @param maxPerAnalysis 분석당 FAILED가 아닌 흐름 수 상한 (WP-5 AC24: 정상·실패 경로 시나리오가 따로 세져 3 → 6)
 * @param maxSteps 저장하는 단계 수 상한
 * @param maxRetries 흐름 하나의 FAILED 다시 시도 상한 (WP-2 AC23, R24)
 * @param webCacheSize 웹 바깥 층 근거를 메모리에 두는 분석 수 (W-1 AC10, LRU)
 */
@ConfigurationProperties("analysis.flow")
public record FlowProperties(
        @DefaultValue("24000") int maxChars,
        @DefaultValue("8") int maxFiles,
        @DefaultValue("6") int maxPerAnalysis,
        @DefaultValue("12") int maxSteps,
        @DefaultValue("3") int maxRetries,
        @DefaultValue("50") int webCacheSize) {}
