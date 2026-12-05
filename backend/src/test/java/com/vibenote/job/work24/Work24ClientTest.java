package com.vibenote.job.work24;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** WP-8 AC17·AC19 고용24 공채속보 클라이언트 (실제 고용24는 부르지 않는다, MockRestServiceServer). */
class Work24ClientTest {

    static final String KEY = "test-work24-secret-key";

    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    final Work24Client client =
            new Work24Client(
                    builder,
                    new Work24Properties(
                            KEY,
                            "https://work24.test",
                            Duration.ofSeconds(3),
                            Duration.ofHours(1),
                            Duration.ofMinutes(5)),
                    false);

    static final String LIST =
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <dhsOpenEmpInfoList>
              <total>2</total><startPage>1</startPage><display>100</display>
              <dhsOpenEmpInfo>
                <empSeqno>101</empSeqno>
                <empWantedTitle>  2026년 하반기 신입 공채 (IT)  </empWantedTitle>
                <empBusiNm>○○공사</empBusiNm>
                <empWantedStdt>20261201</empWantedStdt>
                <empWantedEndt>20261215</empWantedEndt>
                <empWantedHomepgDetail>https://recruit.example.or.kr/notice/123</empWantedHomepgDetail>
              </dhsOpenEmpInfo>
              <dhsOpenEmpInfo>
                <empSeqno>102</empSeqno>
                <empWantedTitle>데이터 엔지니어 채용</empWantedTitle>
                <empBusiNm>△△</empBusiNm>
                <empWantedStdt>20261120</empWantedStdt>
                <empWantedEndt>20261210</empWantedEndt>
                <empWantedHomepgDetail></empWantedHomepgDetail>
              </dhsOpenEmpInfo>
            </dhsOpenEmpInfoList>
            """;

    @Test
    void AC17_직종코드로_목록을_받아_앞뒤_공백만_뺀다() {
        server.expect(
                        requestTo(
                                startsWith(
                                        "https://work24.test/cm/openApi/call/wk/callOpenApiSvcInfo210L21.do")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("authKey", KEY))
                .andExpect(queryParam("callTp", "L"))
                .andExpect(queryParam("returnType", "XML"))
                .andExpect(queryParam("jobsCd", "026"))
                .andRespond(withSuccess(LIST, MediaType.APPLICATION_XML));

        List<Work24Posting> postings = client.fetch("026");

        assertThat(postings)
                .containsExactly(
                        new Work24Posting(
                                "101",
                                "2026년 하반기 신입 공채 (IT)",
                                "○○공사",
                                "20261201",
                                "20261215",
                                "https://recruit.example.or.kr/notice/123"),
                        new Work24Posting(
                                "102", "데이터 엔지니어 채용", "△△", "20261120", "20261210", null));
        server.verify();
    }

    @Test
    void AC19_오류_본문_5xx_시간초과_형식오류는_키_없는_예외() {
        server.expect(requestTo(startsWith("https://work24.test/")))
                .andRespond(
                        withSuccess(
                                "<?xml version='1.0' encoding='UTF-8'?><GO24><error>인증키가 존재하지"
                                        + " 않습니다</error></GO24>",
                                MediaType.APPLICATION_XML));
        server.expect(requestTo(startsWith("https://work24.test/"))).andRespond(withServerError());
        server.expect(requestTo(startsWith("https://work24.test/")))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));
        server.expect(requestTo(startsWith("https://work24.test/")))
                .andRespond(withSuccess("<html>점검 중", MediaType.TEXT_HTML));

        for (String reason : List.of("API_ERROR", "HTTP 500", "TIMEOUT", "FORMAT")) {
            assertThatThrownBy(() -> client.fetch("024"))
                    .isInstanceOf(Work24Exception.class)
                    .hasMessage(reason)
                    .satisfies(e -> assertThat(e.toString()).doesNotContain(KEY));
        }
        server.verify();
    }

    @Test
    void AC19_DOCTYPE이_있는_응답은_읽지_않는다() {
        String xxe =
                "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]>"
                        + "<dhsOpenEmpInfoList><dhsOpenEmpInfo><empWantedTitle>&e;</empWantedTitle>"
                        + "</dhsOpenEmpInfo></dhsOpenEmpInfoList>";
        assertThatThrownBy(() -> Work24Client.parse(xxe)).hasMessage("FORMAT");
    }

    @Test
    void AC17_항목_안의_error_요소는_오류로_보지_않는다() {
        String body =
                "<dhsOpenEmpInfoList><dhsOpenEmpInfo><empSeqno>1</empSeqno>"
                        + "<empWantedTitle>오류 없는 공고</empWantedTitle><error>x</error>"
                        + "</dhsOpenEmpInfo></dhsOpenEmpInfoList>";
        assertThat(Work24Client.parse(body))
                .extracting(Work24Posting::title)
                .containsExactly("오류 없는 공고");
        assertThatThrownBy(
                        () ->
                                Work24Client.parse(
                                        "<dhsOpenEmpInfoList><error>인증"
                                                + " 실패</error></dhsOpenEmpInfoList>"))
                .hasMessage("API_ERROR");
    }
}
