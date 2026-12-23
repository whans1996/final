package com.vibenote.seedsource;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

/**
 * 공식 문서 HTML에서 본문 단락을 뽑는다 (K-3b AC3). 메뉴·머리·꼬리·옆·스크립트를 빼고 {@code main → article → [role=main] →
 * body} 순으로 찾은 첫 요소 안의 블록 요소를 단락으로 만든다. 블록 안에 블록이 있으면 안쪽을 단락으로 하고, 바깥의 직접 글자는 따로 한 단락이 된다.
 */
final class PageExtractor {

    /** 단락 하나의 최대 글자 수. 넘으면 자르고 {@code …}를 붙인다 (긴 코드 블록 하나가 상한을 다 쓰지 않게) */
    static final int MAX_PARAGRAPH = 3_000;

    /** 이보다 짧으면 스크립트로 그리는 페이지일 수 있다 */
    static final int SHORT_TEXT = 500;

    /**
     * @param paragraphs 본문 단락 (문서 순서)
     * @param fragment URL 조각 절에 속한 단락 번호(0부터). 조각이 없거나 못 찾으면 빈 목록
     * @param shortText 단락 합계가 {@link #SHORT_TEXT}자 미만
     */
    record Page(List<String> paragraphs, List<Integer> fragment, boolean shortText) {

        String text() {
            return String.join("\n\n", paragraphs);
        }
    }

    private static final Set<String> BLOCKS =
            Set.of(
                    "h1",
                    "h2",
                    "h3",
                    "h4",
                    "h5",
                    "h6",
                    "p",
                    "li",
                    "pre",
                    "dt",
                    "dd",
                    "blockquote",
                    "td",
                    "th",
                    "caption",
                    "figcaption",
                    "div",
                    "section",
                    "table",
                    "ul",
                    "ol",
                    "dl",
                    "tr",
                    "tbody",
                    "thead",
                    "article",
                    "main",
                    "figure",
                    "details",
                    "summary");

    private static final String REMOVED = "script,style,noscript,template,nav,header,footer,aside";

    private PageExtractor() {}

    static Page extract(String html, String fragment) {
        Document doc = Jsoup.parse(html);
        doc.select(REMOVED).remove();
        Element root = doc.selectFirst("main");
        if (root == null) root = doc.selectFirst("article");
        if (root == null) root = doc.selectFirst("[role=main]");
        if (root == null) root = doc.body();

        List<String> paragraphs = new ArrayList<>();
        List<Element> sources = new ArrayList<>();
        walk(root, true, paragraphs, sources); // 루트(body 등)는 블록으로 본다: 바로 안의 글자도 단락이 된다

        int total = paragraphs.stream().mapToInt(String::length).sum();
        return new Page(
                List.copyOf(paragraphs), fragment(root, fragment, sources), total < SHORT_TEXT);
    }

    private static void walk(Element el, boolean root, List<String> out, List<Element> sources) {
        boolean block = root || BLOCKS.contains(el.normalName());
        if (block && !hasBlockDescendant(el)) {
            add(el.normalName().equals("pre") ? el.wholeText() : el.text(), el, out, sources);
            return;
        }
        // 자식을 문서 순서대로 한 번에 돈다: 블록 자식을 만나면 그 앞까지 모은 글자를 한 단락으로 내보내고, 뒤의 글자는 새로 모은다
        // (<main>앞<p>중간</p>뒤</main> → 앞 · 중간 · 뒤. 앞뒤를 합치면 떨어진 설명이 한 근거로 붙는다, Codex 리뷰)
        StringBuilder inline = new StringBuilder();
        for (Node child : el.childNodes()) {
            if (child instanceof TextNode t) {
                inline.append(t.text());
            } else if (child instanceof Element e) {
                if (BLOCKS.contains(e.normalName()) || hasBlockDescendant(e)) {
                    add(inline.toString(), el, out, sources);
                    inline.setLength(0);
                    walk(e, false, out, sources);
                } else {
                    inline.append(e.text());
                }
            }
        }
        add(inline.toString(), el, out, sources);
    }

    private static boolean hasBlockDescendant(Element el) {
        for (Element d : el.getAllElements()) {
            if (d != el && BLOCKS.contains(d.normalName())) return true;
        }
        return false;
    }

    private static void add(String raw, Element source, List<String> out, List<Element> sources) {
        String text =
                source.normalName().equals("pre")
                        ? raw.replaceAll("\r\n?", "\n").strip()
                        : raw.replaceAll("\\s+", " ").strip();
        if (text.isEmpty()) return;
        if (text.length() > MAX_PARAGRAPH) text = text.substring(0, MAX_PARAGRAPH) + "…";
        out.add(text);
        sources.add(source);
    }

    /** 조각 id의 요소가 제목이면 같은 수준 이상의 다음 제목 전까지, 다른 요소면 그 안의 단락 */
    private static List<Integer> fragment(Element root, String fragment, List<Element> sources) {
        if (fragment == null || fragment.isBlank()) return List.of();
        Element target = root.getElementById(fragment);
        if (target == null) {
            target = root.getElementById(URLDecoder.decode(fragment, StandardCharsets.UTF_8));
        }
        if (target == null) return List.of();

        List<Integer> out = new ArrayList<>();
        int level = headingLevel(target);
        if (level > 0) {
            int start = sources.indexOf(target);
            if (start < 0) return List.of();
            out.add(start);
            for (int i = start + 1; i < sources.size(); i++) {
                int l = headingLevel(sources.get(i));
                if (l > 0 && l <= level) break;
                out.add(i);
            }
            return out;
        }
        for (int i = 0; i < sources.size(); i++) {
            Element s = sources.get(i);
            if (s == target || s.parents().contains(target)) out.add(i);
        }
        return out;
    }

    private static int headingLevel(Element el) {
        String n = el.normalName();
        return n.length() == 2 && n.charAt(0) == 'h' && Character.isDigit(n.charAt(1))
                ? n.charAt(1) - '0'
                : 0;
    }
}
