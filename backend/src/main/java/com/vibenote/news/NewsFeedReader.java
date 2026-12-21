package com.vibenote.news;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * 기업 기술블로그 RSS·Atom 피드 읽기 (DS-13, FR-1f AC74). 피드마다 앞에서 {@code perFeed}개의 제목·원문 링크·요약 앞 200자·발행 시각만
 * 꺼낸다. 본문은 저장하지 않는다.
 */
@Component
public class NewsFeedReader {

    private static final String ACCEPT =
            "application/rss+xml, application/atom+xml, application/xml, text/xml";

    private final RestClient restClient;
    private final NewsProperties props;
    private final Clock clock;

    @Autowired
    public NewsFeedReader(RestClient.Builder builder, NewsProperties props, Clock clock) {
        this(builder, props, clock, true);
    }

    NewsFeedReader(
            RestClient.Builder builder, NewsProperties props, Clock clock, boolean withTimeout) {
        this.restClient = NewsHttp.client(builder, props, withTimeout);
        this.props = props;
        this.clock = clock;
    }

    /**
     * @throws NewsFetchException 받지 못했거나 RSS·Atom이 아님
     */
    public List<FetchedNews> read(NewsProperties.Feed feed) {
        URI uri;
        try {
            uri = URI.create(feed.url());
        } catch (IllegalArgumentException e) {
            throw new NewsFetchException("FORMAT");
        }
        byte[] body = NewsHttp.get(restClient, uri, ACCEPT);
        return parse(body, feed.name(), props.perFeed(), clock);
    }

    /** RSS 2.0({@code item})·Atom({@code entry}) 항목을 앞에서부터, 쓸 수 있는 글 {@code max}개까지. */
    static List<FetchedNews> parse(byte[] body, String source, int max, Clock clock) {
        if (body == null || body.length == 0) {
            throw new NewsFetchException("EMPTY");
        }
        Document doc;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(body));
        } catch (Exception e) {
            throw new NewsFetchException("FORMAT");
        }
        Element root = doc.getDocumentElement();
        NodeList entries = root.getElementsByTagName("item");
        if (entries.getLength() == 0) {
            entries = root.getElementsByTagName("entry");
        }
        if (entries.getLength() == 0 && !isFeed(root)) {
            throw new NewsFetchException("FORMAT");
        }
        List<FetchedNews> out = new ArrayList<>();
        for (int i = 0; i < entries.getLength() && out.size() < max; i++) {
            Element entry = (Element) entries.item(i);
            String url = NewsText.url(link(entry));
            String title = NewsText.title(text(entry, "title"));
            if (url == null || title == null) {
                continue;
            }
            out.add(
                    new FetchedNews(
                            source,
                            url,
                            title,
                            NewsText.excerpt(
                                    text(
                                            entry,
                                            "description",
                                            "summary",
                                            "content:encoded",
                                            "content")),
                            NewsText.time(
                                    text(entry, "pubDate", "published", "updated", "dc:date"),
                                    clock)));
        }
        return out;
    }

    private static boolean isFeed(Element root) {
        String name = root.getTagName();
        return "rss".equals(name) || "feed".equals(name) || name.endsWith(":RDF");
    }

    /**
     * RSS는 {@code <link>주소</link>}, Atom은 {@code <link rel="alternate" href="주소"/>}(rel 생략도 같다).
     */
    private static String link(Element entry) {
        String fallback = null;
        for (Node n = entry.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element e) || !"link".equals(e.getTagName())) {
                continue;
            }
            if (e.hasAttribute("href")) {
                String rel = e.getAttribute("rel");
                if (rel.isEmpty() || "alternate".equals(rel)) {
                    return e.getAttribute("href");
                }
            } else if (fallback == null) {
                fallback = e.getTextContent();
            }
        }
        return fallback;
    }

    /** 바로 아래 자식 가운데 이름이 맞고 내용이 있는 첫 요소의 글 (이름 순서가 우선순위). */
    private static String text(Element parent, String... tags) {
        for (String tag : tags) {
            for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
                if (n instanceof Element e && tag.equals(e.getTagName())) {
                    String value = e.getTextContent();
                    if (value != null && !value.isBlank()) {
                        return value;
                    }
                }
            }
        }
        return null;
    }
}
