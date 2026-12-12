package com.vibenote.job.work24;

import java.io.ByteArrayInputStream;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * 고용24 공채속보 목록 (OPEN-API 210L21, DS-11). 오류도 HTTP 200으로 오고 본문이 {@code
 * <GO24><error>…</error></GO24>}다. 실패하면 키·주소가 없는 사유만 담은 {@link Work24Exception}을 던진다 (RestClient 예외
 * 메시지에는 요청 주소와 키가 들어 있다).
 */
@Component
public class Work24Client {

    static final String LIST_PATH = "/cm/openApi/call/wk/callOpenApiSvcInfo210L21.do";
    static final int DISPLAY = 100;

    private final RestClient restClient;
    private final Work24Properties props;

    @Autowired
    public Work24Client(RestClient.Builder builder, Work24Properties props) {
        this(builder, props, true);
    }

    /** {@code withTimeout}이 false면 빌더의 요청 팩토리를 그대로 쓴다 (MockRestServiceServer 테스트). */
    Work24Client(RestClient.Builder builder, Work24Properties props, boolean withTimeout) {
        RestClient.Builder b = builder.clone().baseUrl(props.baseUrl());
        if (withTimeout) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(props.timeout());
            factory.setReadTimeout(props.timeout());
            b.requestFactory(factory);
        }
        this.restClient = b.build();
        this.props = props;
    }

    /** 그 직종코드(3자리 중분류)의 공채속보 첫 페이지 최대 {@value #DISPLAY}건. */
    public List<Work24Posting> fetch(String jobsCd) {
        byte[] body;
        try {
            body =
                    restClient
                            .get()
                            .uri(
                                    uri ->
                                            uri.path(LIST_PATH)
                                                    .queryParam("authKey", props.recruitAuthKey())
                                                    .queryParam("callTp", "L")
                                                    .queryParam("returnType", "XML")
                                                    .queryParam("startPage", 1)
                                                    .queryParam("display", DISPLAY)
                                                    .queryParam("jobsCd", jobsCd)
                                                    .build())
                            .retrieve()
                            .body(byte[].class);
        } catch (RestClientResponseException e) {
            throw new Work24Exception("HTTP " + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new Work24Exception(
                    e.getCause() instanceof SocketTimeoutException ? "TIMEOUT" : "IO");
        } catch (RestClientException e) {
            throw new Work24Exception("CLIENT " + e.getClass().getSimpleName());
        }
        return parse(body);
    }

    /** 테스트용: 문자열을 UTF-8로 읽는다. */
    static List<Work24Posting> parse(String body) {
        return parse(body == null ? null : body.getBytes(StandardCharsets.UTF_8));
    }

    /** 바이트로 읽어 XML 선언의 인코딩을 따른다 (Content-Type에 charset이 없어도 깨지지 않게). */
    static List<Work24Posting> parse(byte[] body) {
        if (body == null || body.length == 0) {
            throw new Work24Exception("EMPTY");
        }
        Document doc;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            doc = builder.parse(new ByteArrayInputStream(body));
        } catch (Exception e) {
            throw new Work24Exception("FORMAT");
        }
        Element root = doc.getDocumentElement();
        if ("GO24".equals(root.getTagName()) || hasChild(root, "error")) {
            // 오류 문구(예: 인증키가 존재하지 않습니다)에는 키가 없지만 로그에는 종류만 남긴다
            throw new Work24Exception("API_ERROR");
        }
        if (!"dhsOpenEmpInfoList".equals(root.getTagName())) {
            throw new Work24Exception("FORMAT");
        }
        List<Work24Posting> out = new ArrayList<>();
        NodeList items = root.getElementsByTagName("dhsOpenEmpInfo");
        for (int i = 0; i < items.getLength(); i++) {
            Element item = (Element) items.item(i);
            out.add(
                    new Work24Posting(
                            text(item, "empSeqno"),
                            text(item, "empWantedTitle"),
                            text(item, "empBusiNm"),
                            text(item, "empWantedStdt"),
                            text(item, "empWantedEndt"),
                            text(item, "empWantedHomepgDetail")));
        }
        return out;
    }

    /** 바로 아래 자식만 본다 (목록 항목 안의 같은 이름 요소를 오류로 보지 않게). */
    private static boolean hasChild(Element parent, String tag) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && tag.equals(e.getTagName())) {
                return true;
            }
        }
        return false;
    }

    private static String text(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagName(tag);
        if (nodes.getLength() == 0) {
            return null;
        }
        Node node = nodes.item(0);
        String value = node.getTextContent();
        if (value == null) {
            return null;
        }
        value = value.strip();
        return value.isEmpty() ? null : value;
    }
}
