package com.vibenote.news;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;
import org.springframework.web.util.HtmlUtils;

/** 출처에서 받은 글자를 저장할 모양으로 정리한다 (FR-1f AC73: 제목·링크·발췌 200자만). */
final class NewsText {

    static final int MAX_URL = 500;
    static final int MAX_TITLE = 300;
    static final int MAX_EXCERPT = 200;

    private static final Pattern BLOCK = Pattern.compile("(?is)<(script|style)\\b.*?</\\1\\s*>");
    private static final Pattern TAG = Pattern.compile("(?s)<[^>]*>");
    private static final Pattern SPACE = Pattern.compile("[\\s\\p{Cntrl}\\u00a0]+");

    private NewsText() {}

    /** http·https 절대 주소만 받는다. 아니거나 너무 길면 null (그 글을 버린다). */
    static String url(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.strip();
        if (value.isEmpty() || value.length() > MAX_URL) {
            return null;
        }
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            if (uri.getHost() == null
                    || scheme == null
                    || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
                return null;
            }
            return value;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    /** 태그·제어 문자를 지운 제목. 비면 null. */
    static String title(String raw) {
        return plain(raw, MAX_TITLE);
    }

    /** 태그를 지운 요약 앞 200자. 비면 null. */
    static String excerpt(String raw) {
        return plain(raw, MAX_EXCERPT);
    }

    private static String plain(String raw, int max) {
        if (raw == null) {
            return null;
        }
        String text = BLOCK.matcher(raw).replaceAll(" ");
        text = TAG.matcher(text).replaceAll(" ");
        text = HtmlUtils.htmlUnescape(text);
        // 엔티티로 숨겨 둔 태그(&lt;b&gt;)가 풀려 나왔으면 한 번 더 지운다
        text = TAG.matcher(text).replaceAll(" ");
        text = SPACE.matcher(text).replaceAll(" ").strip();
        if (text.isEmpty()) {
            return null;
        }
        if (text.length() <= max) {
            return text;
        }
        // 대리 쌍(이모지) 가운데에서 자르지 않는다
        int end = Character.isHighSurrogate(text.charAt(max - 1)) ? max - 1 : max;
        return text.substring(0, end).strip();
    }

    /** RSS(RFC 1123)·Atom(ISO 8601) 시각을 서비스 시간대로. 못 읽으면 null, 미래면 지금. */
    static LocalDateTime time(String raw, Clock clock) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.strip();
        Instant instant;
        try {
            instant = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
        } catch (DateTimeException e) {
            try {
                instant = OffsetDateTime.parse(value).toInstant();
            } catch (DateTimeException e2) {
                return null;
            }
        }
        return time(instant, clock);
    }

    static LocalDateTime time(Instant instant, Clock clock) {
        Instant now = clock.instant();
        return LocalDateTime.ofInstant(instant.isAfter(now) ? now : instant, clock.getZone());
    }
}
