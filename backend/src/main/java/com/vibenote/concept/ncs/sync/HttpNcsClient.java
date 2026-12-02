package com.vibenote.concept.ncs.sync;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 공공데이터포털 NCS 상세 API ({@code GET
 * {apiBase}/ncsinfodetail.do?serviceKey=&pageNo=&numOfRows=&type=json}, K-2a AC10·AC11). 호스트는 설정값으로
 * 고정한다 (사용자 입력 주소 없음).
 *
 * <p>인증키는 요청 주소에만 들어간다. RestClient 예외 메시지에는 키가 든 주소가 들어가므로 원인 예외를 붙이지 않고 키 없는 메시지로 바꿔 던지고, 로그에도 주소를
 * 남기지 않는다.
 */
public class HttpNcsClient implements NcsClient {

    private static final Logger log = LoggerFactory.getLogger(HttpNcsClient.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient restClient;
    private final NcsProperties props;

    public HttpNcsClient(RestClient.Builder builder, NcsProperties props) {
        this.restClient = builder.build();
        this.props = props;
    }

    @Override
    public NcsPage fetchPage(int pageNo, int numOfRows) {
        URI uri;
        try {
            uri = uri(pageNo, numOfRows);
        } catch (IllegalArgumentException e) {
            // 예외 메시지에 키가 든 주소 전체가 있으므로 원인을 붙이지 않는다 (AC11, reviewer)
            throw fail(pageNo, "NCS 요청 주소를 만들 수 없습니다 (인증키 형식 확인)");
        }
        String body;
        try {
            body = restClient.get().uri(uri).retrieve().body(String.class);
        } catch (RestClientResponseException e) {
            throw fail(pageNo, "NCS API HTTP " + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw fail(pageNo, "NCS API에 연결하지 못했습니다 (시간 초과 또는 연결 실패)");
        } catch (RestClientException e) {
            throw fail(pageNo, "NCS API 호출에 실패했습니다");
        }
        return parse(pageNo, body);
    }

    private NcsApiException fail(int pageNo, String message) {
        log.warn("NCS 동기화 실패: pageNo={}, {}", pageNo, message);
        return new NcsApiException(message);
    }

    /**
     * 포털 키는 디코딩 값(+, /, =)과 인코딩 값(%2B …) 두 가지로 발급된다. 이미 인코딩된 값은 그대로 쓴다 (scripts/lib/ncs.mjs와 같다)
     */
    private URI uri(int pageNo, int numOfRows) {
        String key = props.serviceKey();
        String encoded = key.contains("%") ? key : URLEncoder.encode(key, StandardCharsets.UTF_8);
        return URI.create(
                props.apiBase()
                        + "/ncsinfodetail.do?serviceKey="
                        + encoded
                        + "&pageNo="
                        + pageNo
                        + "&numOfRows="
                        + numOfRows
                        + "&type=json");
    }

    private NcsPage parse(int pageNo, String body) {
        try {
            JsonNode response = JSON.readTree(body == null ? "" : body).path("response");
            JsonNode header = response.path("header");
            if (header.isMissingNode()) throw shape(pageNo);
            String resultCode = header.path("resultCode").asString("");
            if (!"00".equals(resultCode)) {
                throw fail(
                        pageNo,
                        ("NCS API 오류 " + resultCode + ": " + header.path("resultMsg").asString(""))
                                .strip());
            }
            JsonNode root = response.path("body").path("root");
            JsonNode total = root.path("info").path("totalCount");
            if (!total.isNumber() && !total.isString()) throw shape(pageNo);
            JsonNode raw = root.path("items");
            List<NcsApiItem> items = new ArrayList<>();
            if (raw.isArray()) raw.forEach(n -> items.add(item(n)));
            else if (raw.isObject()) items.add(item(raw));
            return new NcsPage(Integer.parseInt(total.asString().strip()), items);
        } catch (JacksonException | NumberFormatException | NullPointerException e) {
            throw shape(pageNo);
        }
    }

    private NcsApiException shape(int pageNo) {
        return fail(pageNo, "NCS API 응답 형식이 예상과 다릅니다");
    }

    /**
     * 거를 항목(6종 밖·구버전)은 세분류·이름만 보고 나머지는 느슨하게 읽는다. 15,520건 중 범위 밖 한 건의 빈 정의·수준 때문에 동기화 전체가 실패하지 않게
     * 한다. 받은 수(쪽 넘김 판정)에는 그대로 들어간다 (reviewer)
     */
    private static NcsApiItem item(JsonNode n) {
        String subClass = n.path("ncsSubdCdnm").asString("").strip();
        String name = n.path("compeUnitName").asString("").strip();
        if (!NcsApiItem.isKept(subClass, name)) {
            return new NcsApiItem(
                    n.path("ncsClCd").asString("").strip(),
                    name,
                    0,
                    "",
                    "",
                    "",
                    "",
                    subClass,
                    null);
        }
        return new NcsApiItem(
                required(n, "ncsClCd"),
                required(n, "compeUnitName"),
                Integer.parseInt(required(n, "compeUnitLevel")),
                required(n, "compeUnitDef"),
                required(n, "ncsLclasCdnm"),
                required(n, "ncsMclasCdnm"),
                required(n, "ncsSclasCdnm"),
                required(n, "ncsSubdCdnm"),
                date(n.path("ncsLastLinkDt").asString("")));
    }

    private static String required(JsonNode n, String field) {
        String v = n.path(field).asString(null);
        if (v == null || v.isBlank()) throw new NullPointerException(field);
        return v.strip();
    }

    /** YYYYMMDD → 날짜, 비었거나 형식이 다르면 null */
    private static LocalDate date(String s) {
        if (!s.matches("\\d{8}")) return null;
        try {
            return LocalDate.of(
                    Integer.parseInt(s.substring(0, 4)),
                    Integer.parseInt(s.substring(4, 6)),
                    Integer.parseInt(s.substring(6, 8)));
        } catch (DateTimeException e) {
            return null;
        }
    }
}
