package com.vibenote.analysis.sample;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 비회원 샘플 체험에 쓸 미리 만든 분석 (WP-4 AC14, B3·P1, 12-04 결정: 관리자 화면 없이 설정값으로). 환경변수 {@code
 * SAMPLE_ANALYSIS_IDS}(쉼표 구분)로 넣고, 배포 때 사전 분석 뒤 넣고 재기동한다.
 *
 * @param analysisIds 보여 줄 순서대로의 분석 ID
 */
@ConfigurationProperties("app.samples")
public record SampleProperties(@DefaultValue List<Long> analysisIds) {}
