package com.vibenote.concept.ncs.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** K-2a AC10·AC11 NCS API 응답 해석과 키 미노출. 실제 호출 없이 {@link MockRestServiceServer}로 돈다. */
@ExtendWith(OutputCaptureExtension.class)
class HttpNcsClientTest {

    private static final String BASE = "https://ncs.test/openapi/NcsInfo";
    private static final String KEY = "abc+/def==";
    private static final String ENCODED_KEY = "abc%2B%2Fdef%3D%3D";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    private HttpNcsClient client(String key) {
        return new HttpNcsClient(
                builder,
                new NcsProperties(BASE, key, 1000, Duration.ofSeconds(5), Duration.ofSeconds(30)));
    }

    private static String url(String encodedKey, int pageNo) {
        return BASE
                + "/ncsinfodetail.do?serviceKey="
                + encodedKey
                + "&pageNo="
                + pageNo
                + "&numOfRows=1000&type=json";
    }

    private static final String PAGE =
            """
            {"response":{"header":{"resultCode":"00","resultMsg":"NORMAL SERVICE."},
             "body":{"root":{"info":{"pageNo":2,"totalCount":15520,"numOfRows":1000},"items":[
              {"compeUnitDef":"서버프로그램 구현이란 … 능력이다.","compeUnitLevel":"5","compeUnitName":"서버프로그램 구현",
               "ncsClCd":"2001020211_23v6","ncsLastLinkDt":"20231229","ncsLclasCdnm":"정보통신","ncsMclasCdnm":"정보기술",
               "ncsSclasCdnm":"정보기술개발","ncsSubdCdnm":"응용SW엔지니어링","rn":1},
              {"compeUnitDef":"정의","compeUnitLevel":"3","compeUnitName":"화면 구현(구버전)","ncsClCd":"2001020225_20v5",
               "ncsLastLinkDt":"","ncsLclasCdnm":"정보통신","ncsMclasCdnm":"정보기술","ncsSclasCdnm":"정보기술개발",
               "ncsSubdCdnm":"응용SW엔지니어링","rn":2}]}}}}
            """;

    @Test
    void AC10_한_쪽을_받아_전체_건수와_능력단위로_읽는다_디코딩_키는_인코딩한다() {
        server.expect(requestTo(url(ENCODED_KEY, 2)))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(PAGE, MediaType.APPLICATION_JSON));

        NcsPage page = client(KEY).fetchPage(2, 1000);

        server.verify();
        assertThat(page.totalCount()).isEqualTo(15520);
        assertThat(page.items())
                .containsExactly(
                        new NcsApiItem(
                                "2001020211_23v6",
                                "서버프로그램 구현",
                                5,
                                "서버프로그램 구현이란 … 능력이다.",
                                "정보통신",
                                "정보기술",
                                "정보기술개발",
                                "응용SW엔지니어링",
                                LocalDate.of(2023, 12, 29)),
                        new NcsApiItem(
                                "2001020225_20v5",
                                "화면 구현(구버전)",
                                3,
                                "정의",
                                "정보통신",
                                "정보기술",
                                "정보기술개발",
                                "응용SW엔지니어링",
                                null));
        assertThat(page.items().get(0).kept()).isTrue();
        assertThat(page.items().get(1).kept()).isFalse();
    }

    @Test
    void AC10_이미_인코딩된_키는_그대로_보내고_항목이_하나면_객체로_와도_읽는다() {
        String single =
                """
                {"response":{"header":{"resultCode":"00","resultMsg":"NORMAL SERVICE."},
                 "body":{"root":{"info":{"pageNo":1,"totalCount":1,"numOfRows":1000},"items":
                  {"compeUnitDef":"정의","compeUnitLevel":"5","compeUnitName":"서버프로그램 구현",
                   "ncsClCd":"2001020211_23v6","ncsLastLinkDt":"20231229","ncsLclasCdnm":"정보통신",
                   "ncsMclasCdnm":"정보기술","ncsSclasCdnm":"정보기술개발","ncsSubdCdnm":"응용SW엔지니어링"}}}}}
                """;
        server.expect(requestTo(url("abc%2Bdef", 1)))
                .andRespond(withSuccess(single, MediaType.APPLICATION_JSON));

        NcsPage page = client("abc%2Bdef").fetchPage(1, 1000);

        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).code()).isEqualTo("2001020211_23v6");
    }

    @Test
    void AC11_결과_코드가_00이_아니면_메시지와_함께_실패한다() {
        server.expect(requestTo(url(ENCODED_KEY, 1)))
                .andRespond(
                        withSuccess(
                                "{\"response\":{\"header\":{\"resultCode\":\"30\",\"resultMsg\":\"SERVICE"
                                    + " KEY IS NOT REGISTERED ERROR.\"}}}",
                                MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client(KEY).fetchPage(1, 1000))
                .isInstanceOf(NcsApiException.class)
                .hasMessageContaining("30")
                .hasMessageContaining("SERVICE KEY IS NOT REGISTERED");
    }

    @Test
    void AC11_형식이_다른_응답은_실패한다() {
        server.expect(requestTo(url(ENCODED_KEY, 1)))
                .andRespond(withSuccess("<OpenAPI_ServiceResponse/>", MediaType.TEXT_XML));

        assertThatThrownBy(() -> client(KEY).fetchPage(1, 1000))
                .isInstanceOf(NcsApiException.class)
                .hasMessageContaining("형식");
    }

    @Test
    void AC11_서버_오류와_시간_초과는_키_없는_메시지로_실패하고_로그에도_키가_없다(CapturedOutput output) {
        server.expect(requestTo(url(ENCODED_KEY, 1))).andRespond(withServerError());
        server.expect(requestTo(url(ENCODED_KEY, 2)))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));
        HttpNcsClient client = client(KEY);

        assertThatThrownBy(() -> client.fetchPage(1, 1000))
                .isInstanceOf(NcsApiException.class)
                .hasMessageContaining("500")
                .satisfies(e -> assertThat(e.getMessage()).doesNotContain(KEY, ENCODED_KEY));
        assertThatThrownBy(() -> client.fetchPage(2, 1000))
                .isInstanceOf(NcsApiException.class)
                .satisfies(
                        e -> {
                            assertThat(e.getMessage())
                                    .doesNotContain(KEY, ENCODED_KEY, "serviceKey");
                            assertThat(e.getCause()).isNull();
                        });
        assertThat(output.getAll()).doesNotContain(KEY).doesNotContain(ENCODED_KEY);
    }

    @Test
    void 설정_toString은_키를_가린다() {
        NcsProperties props =
                new NcsProperties(BASE, KEY, 1000, Duration.ofSeconds(5), Duration.ofSeconds(30));
        assertThat(props.toString()).doesNotContain(KEY).contains("****");
    }
}
