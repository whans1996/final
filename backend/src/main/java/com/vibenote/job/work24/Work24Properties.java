package com.vibenote.job.work24;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 고용24 공채속보 Open API 설정 ({@code app.work24.*}, WP-8 H5). 키는 환경변수 {@code WORK24_RECRUIT_AUTH_KEY}로만
 * 받고, 비어 있으면 고용24를 부르지 않는다 (검색 링크만).
 *
 * @param recruitAuthKey 채용정보 API 인증키 (개인 회원 키는 공채속보만 쓸 수 있다)
 * @param baseUrl 고용24 주소 (테스트가 바꾼다)
 * @param timeout 연결·응답 대기 상한
 * @param successTtl 성공 결과 캐시 시간
 * @param failureTtl 실패 결과 캐시 시간
 */
@ConfigurationProperties("app.work24")
public record Work24Properties(
        @DefaultValue("") String recruitAuthKey,
        @DefaultValue("https://www.work24.go.kr") String baseUrl,
        @DefaultValue("3s") Duration timeout,
        @DefaultValue("1h") Duration successTtl,
        @DefaultValue("5m") Duration failureTtl) {

    public boolean enabled() {
        return recruitAuthKey != null && !recruitAuthKey.isBlank();
    }
}
