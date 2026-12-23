package com.vibenote.interview;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 소개 자료 설정 ({@code pitch.*}, I-2 5절). 코드 예산은 면접({@code interview.*})과 같은 값을 쓴다.
 *
 * @param maxRegenerations DONE 다시 만들기 횟수 (분석당)
 * @param minTechChoices 저장하는 기술 선택 항목 수 하한. 검증을 거친 항목이 이보다 적으면 형식 오류로 1회 다시 묻는다 (AC4)
 * @param maxTechChoices 저장하는 기술 선택 항목 수 상한
 */
@ConfigurationProperties("pitch")
public record PitchProperties(
        @DefaultValue("2") int maxRegenerations,
        @DefaultValue("2") int minTechChoices,
        @DefaultValue("6") int maxTechChoices,
        @DefaultValue("3") int maxRetries) {}
