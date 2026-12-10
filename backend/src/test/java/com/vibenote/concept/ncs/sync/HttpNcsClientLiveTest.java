package com.vibenote.concept.ncs.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.Duration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * 실제 공공데이터포털 NCS 상세 API 한 쪽(3건)을 받는다 (K-2a). 외부 네트워크와 인증키를 쓰므로 {@code test}에서 빠지고 사람이 {@code
 * DATA_GO_KR_SERVICE_KEY}를 환경변수로 주고 {@code ./gradlew liveTest}로만 돌린다. 키가 없으면 건너뛴다.
 */
@Tag("live")
class HttpNcsClientLiveTest {

    @Test
    void 실제_API_첫_쪽을_받아_전체_건수와_능력단위를_읽는다() {
        String key = System.getenv("DATA_GO_KR_SERVICE_KEY");
        assumeTrue(key != null && !key.isBlank(), "DATA_GO_KR_SERVICE_KEY 없음");
        NcsProperties props =
                new NcsProperties(
                        "https://c.q-net.or.kr/openapi/NcsInfo",
                        key,
                        3,
                        Duration.ofSeconds(5),
                        Duration.ofSeconds(30),
                        null);
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeout());
        factory.setReadTimeout(props.readTimeout());

        NcsPage page =
                new HttpNcsClient(RestClient.builder().requestFactory(factory), props)
                        .fetchPage(1, 3);

        assertThat(page.totalCount()).isGreaterThan(10_000);
        assertThat(page.items()).hasSize(3);
        assertThat(page.items().get(0).code()).isNotBlank();
        assertThat(page.items().get(0).level()).isBetween(1, 8);
    }
}
