package com.vibenote.concept.ncs.sync;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * NCS 공공데이터 동기화 설정 ({@code ncs.*}, K-2a AC10·AC11). 호스트는 설정값으로 고정하고 사용자 입력 주소는 받지 않는다.
 *
 * @param apiBase 상세 API 주소 ({@code …/openapi/NcsInfo}). 끝에 {@code /}를 붙이지 않는다
 * @param serviceKey 공공데이터포털 인증키 ({@code DATA_GO_KR_SERVICE_KEY}). 없으면 동기화는 503 NCS_001. 로그·{@link
 *     #toString()}에 남기지 않는다
 * @param pageSize 한 쪽에 받을 능력단위 수
 * @param connectTimeout 연결 시간 상한
 * @param readTimeout 읽기 시간 상한. 넘으면 502 NCS_002
 * @param totalTimeout 모든 쪽 받기 전체 마감 (O-1a AC10, #327). 넘거나 남은 시간이 한 쪽 상한(연결 + 읽기)보다 짧으면 남은 쪽을 받지 않고
 *     502 NCS_002. FE 대기(120초)보다 짧게 둔다
 */
@ConfigurationProperties("ncs")
public record NcsProperties(
        @DefaultValue("https://c.q-net.or.kr/openapi/NcsInfo") String apiBase,
        String serviceKey,
        @DefaultValue("1000") int pageSize,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("30s") Duration readTimeout,
        @DefaultValue("100s") Duration totalTimeout) {

    static final Duration DEFAULT_TOTAL_TIMEOUT = Duration.ofSeconds(100);

    /** {@code ~/.vibenote/.env}는 값 앞뒤 공백을 그대로 남기므로 키는 지워서 쓴다 (reviewer) */
    public NcsProperties {
        serviceKey = serviceKey == null ? null : serviceKey.strip();
        totalTimeout = totalTimeout == null ? DEFAULT_TOTAL_TIMEOUT : totalTimeout;
    }

    public boolean hasServiceKey() {
        return serviceKey != null && !serviceKey.isBlank();
    }

    @Override
    public String toString() {
        return ("NcsProperties[apiBase=%s, serviceKey=%s, pageSize=%d, connectTimeout=%s,"
                        + " readTimeout=%s, totalTimeout=%s]")
                .formatted(
                        apiBase,
                        hasServiceKey() ? "****" : "(none)",
                        pageSize,
                        connectTimeout,
                        readTimeout,
                        totalTimeout);
    }
}
