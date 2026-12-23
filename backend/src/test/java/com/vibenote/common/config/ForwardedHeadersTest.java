package com.vibenote.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

/**
 * WP-2 AC7: 프록시(Caddy)가 붙인 {@code X-Forwarded-For}·{@code X-Forwarded-Proto}를 실제 Tomcat이 읽는다. prod
 * 가드를 피하려고 prod 프로필 대신 같은 설정({@code server.forward-headers-strategy=native})만 켜고, 그 값이
 * application-prod.yml에 있는지 따로 본다.
 *
 * <p>IP는 요청 한도(AC17, login 1회로 줄임)로, isSecure는 Spring Security가 secure 요청에만 붙이는 HSTS 헤더로 확인한다. 테스트
 * 클라이언트는 127.0.0.1에서 오므로 Tomcat 기본 internal-proxies에 든다.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "llm.provider=mock",
            "app.jwt.secret=test-only-jwt-secret-for-integration-tests-0123456789",
            "app.upload-dir=build/test-uploads",
            "challenge.recount-cron=-",
            "notification.purge-cron=-",
            "ai-limits.exempt-user-ids=2000000001,2010000001,2020000001",
            "server.forward-headers-strategy=native",
            "rate-limit.auth.enabled=true",
            "rate-limit.auth.rules.login.requests=1",
            "rate-limit.auth.rules.login.window=1m"
        })
class ForwardedHeadersTest extends IntegrationTestBase {

    @LocalServerPort int port;

    private ResponseEntity<String> login(String forwardedFor, String proto) {
        return RestClient.create("http://localhost:" + port)
                .post()
                .uri("/api/auth/login")
                .header("X-Forwarded-For", forwardedFor)
                .header("X-Forwarded-Proto", proto)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"email\":\"nobody@forwarded.test\",\"password\":\"wrong-pw\"}")
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {})
                .toEntity(String.class);
    }

    @Test
    void AC7_X_Forwarded_For의_클라이언트_주소를_요청_IP로_쓴다() {
        assertThat(login("203.0.113.7", "https").getStatusCode().value()).isEqualTo(401);
        assertThat(login("203.0.113.7", "https").getStatusCode().value()).isEqualTo(429);
        // 같은 연결(127.0.0.1)이라도 프록시가 알린 다른 클라이언트는 따로 센다
        assertThat(login("203.0.113.8", "https").getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void AC7_X_Forwarded_Proto가_https면_secure_요청이다() {
        assertThat(login("203.0.113.20", "https").getHeaders().get("Strict-Transport-Security"))
                .isNotEmpty();
        assertThat(login("203.0.113.21", "http").getHeaders().get("Strict-Transport-Security"))
                .isNull();
    }

    @Test
    void AC7_prod_프로필은_forward_headers_strategy가_native다() throws Exception {
        var prod =
                new YamlPropertySourceLoader()
                        .load("prod", new ClassPathResource("application-prod.yml"))
                        .getFirst();
        assertThat(String.valueOf(prod.getProperty("server.forward-headers-strategy")))
                .isEqualTo("native");
    }
}
