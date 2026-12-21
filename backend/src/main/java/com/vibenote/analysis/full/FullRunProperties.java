package com.vibenote.analysis.full;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 전체 파일 해설 설정 (AX-1, {@code analysis.full.*}). 단계마다 스위치로 끌 수 있고 꺼진 단계는 SKIPPED다 (spec 1.1절).
 *
 * @param enabled 전체 실행 자체. false면 분석이 끝나도 시작하지 않는다 (요청의 fullAnalysis와 함께 본다)
 * @param digest 파일 요약 단계 켬 (AC8)
 * @param module 모듈·층 요약 단계 켬 (AC13)
 * @param route 요청 경로 단계 켬 (AC22)
 * @param expand 개념·퀴즈 보강 단계 켬 (AC28·AC29)
 * @param embed 저장소 전체 임베딩 단계 켬 (AC30)
 * @param batchSize 파일 요약 한 번에 보낼 파일 수 (AC8)
 * @param maxFileChars 파일 하나를 넣는 글자 상한. 넘으면 앞부분 + 메서드 목록 (AC9)
 * @param modulesPerCall 모듈 요약 한 번에 보낼 모듈 수
 * @param routesPerCall 요청 경로 문장 한 번에 보낼 경로 수 (AC23)
 * @param maxConcepts 보강 개념 상한 (AC28). 개념당 문항은 2개까지 (AC29)
 * @param concurrency 동시에 보낼 LLM 호출 수 (AC16)
 * @param tokensPerMinute 분당 토큰 상한(추정 입력 + 출력, AC16). 공급자 등급을 몰라 보수적으로 둔다
 * @param maxRetries 429일 때 다시 보내는 최대 횟수 (AC16)
 * @param flows 흐름 단원 단계 켬 (UX-8a AC1·AC21)
 * @param explain 선별 밖 파일 자세한 해설 단계 (UX-8a AC19·AC21)
 */
@ConfigurationProperties("analysis.full")
public record FullRunProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("true") boolean digest,
        @DefaultValue("true") boolean module,
        @DefaultValue("true") boolean route,
        @DefaultValue("true") boolean expand,
        @DefaultValue("true") boolean embed,
        @DefaultValue("10") int batchSize,
        @DefaultValue("6000") int maxFileChars,
        @DefaultValue("20") int modulesPerCall,
        @DefaultValue("5") int routesPerCall,
        @DefaultValue("8") int maxConcepts,
        @DefaultValue("4") int concurrency,
        @DefaultValue("200000") long tokensPerMinute,
        @DefaultValue("5") int maxRetries,
        @DefaultValue("true") boolean flows,
        @DefaultValue Explain explain) {

    /**
     * 선별 밖 파일 자세한 해설 (UX-8a AC19, {@code analysis.full.explain.*}). 상한 둘 중 먼저 닿는 쪽에서 멈춘다.
     *
     * @param enabled 단계 켬. 꺼지면 EXPLAIN은 total=0으로 건너뛴다 (AC21)
     * @param maxFiles 분석당 해설할 선별 밖 파일 수 상한
     * @param maxTokens 분석당 이 단계 토큰(입력 + 출력) 상한
     */
    public record Explain(
            @DefaultValue("true") boolean enabled,
            @DefaultValue("150") int maxFiles,
            @DefaultValue("600000") long maxTokens) {

        public static final Explain DEFAULT = new Explain(true, 150, 600_000);
    }
}
