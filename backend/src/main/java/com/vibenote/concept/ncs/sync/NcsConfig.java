package com.vibenote.concept.ncs.sync;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** NCS API 클라이언트 조립 (K-2a). 연결·읽기 시간 상한은 {@link NcsProperties}. */
@Configuration
public class NcsConfig {

    @Bean
    NcsClient ncsClient(RestClient.Builder builder, NcsProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeout());
        factory.setReadTimeout(props.readTimeout());
        return new HttpNcsClient(builder.clone().requestFactory(factory), props);
    }
}
