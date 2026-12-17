package com.vibenote.analysis.full;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 설정 파일은 키만 남기고 값을 지운 본문을 LLM에 보낸다 (AX-1 AC7). 비밀 패턴 가림({@code SecretRedactor})은 저장 때 이미 했고, 이것은 그
 * 위에 값 전체를 지운다. 대상: {@code yml}·{@code yaml}·{@code properties}·{@code application*.json}·{@code
 * *.config.*}.
 */
public final class ConfigValueStripper {

    public static final String REMOVED = "«값 제거»";

    private static final Pattern PROPERTIES_LINE =
            Pattern.compile("^(\\s*[^#!\\s][^=:]*?\\s*[=:])\\s*\\S.*$");
    private static final Pattern YAML_KEY_VALUE =
            Pattern.compile("^(\\s*(?:-\\s+)?[^#\\s'\"][^:#]*?:)\\s+(?![|>]\\s*$)\\S.*$");
    // 목록 값은 콜론이 있어도(https://…, jdbc:…) 지운다. "- key:"(값이 다음 줄)는 키라 둔다 (PR 리뷰)
    private static final Pattern YAML_LIST_VALUE =
            Pattern.compile("^(\\s*-)\\s+(?!.*:\\s*$)\\S.*$");
    // properties 공백 구분 (key value)
    private static final Pattern PROPERTIES_SPACE_LINE =
            Pattern.compile("^(\\s*[^#!\\s=:][^\\s=:]*)\\s+\\S.*$");
    // JSON 문자열을 앞에서부터 차례로 모두 소비한다. 뒤에 콜론이 붙으면(group 1) 키라 그대로 두고, 아니면(배열 안 값 포함) 지운다.
    // 미리 보기만 쓰면 두 문자열 사이 '": "'가 문자열로 잡힌다
    private static final Pattern JSON_STRING = Pattern.compile("\"(?:[^\"\\\\]|\\\\.)*\"(\\s*:)?");
    // 여러 줄 값 머리: [- ][key: ][태그·앵커 ]|또는> [들여쓰기·잘라내기 표시] [# 주석]. 목록 항목 "- |"도 (Codex 리뷰)
    private static final Pattern YAML_BLOCK_START =
            Pattern.compile(
                    "^(\\s*)(-\\s+)?([^#\\s'\"\\-][^:#]*:\\s*)?(?:[&!]\\S*\\s+)*[|>](?:[1-9][-+]?|[-+][1-9]?)?\\s*(?:#.*)?$");
    private static final Pattern JSON_SCALAR =
            Pattern.compile(
                    "(\"[^\"\\\\]*(?:\\\\.[^\"\\\\]*)*\"\\s*:\\s*)(\"(?:[^\"\\\\]|\\\\.)*\"|-?\\d[\\d.eE+-]*|true|false|null)");
    private static final Pattern JS_PROPERTY_STRING =
            Pattern.compile("([\\w$\"']+\\s*:\\s*)(['\"`])(?:(?!\\2)[^\\\\]|\\\\.)*\\2");

    private ConfigValueStripper() {}

    /** 값을 지울 설정 파일인가. */
    public static boolean isConfig(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        return name.endsWith(".yml")
                || name.endsWith(".yaml")
                || name.endsWith(".properties")
                || (name.startsWith("application") && name.endsWith(".json"))
                || name.matches(".+\\.config\\.[a-z]+");
    }

    /** 설정 파일이면 값을 지운 본문, 아니면 그대로. */
    public static String strip(String path, String content) {
        if (content == null || !isConfig(path)) {
            return content;
        }
        String name = path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        if (name.endsWith(".properties")) {
            return properties(content);
        }
        if (name.endsWith(".yml") || name.endsWith(".yaml")) {
            return yaml(content);
        }
        if (name.endsWith(".json")) {
            String scalars =
                    JSON_SCALAR
                            .matcher(content)
                            .replaceAll(
                                    m ->
                                            Matcher.quoteReplacement(
                                                    m.group(1) + "\"" + REMOVED + "\""));
            return JSON_STRING
                    .matcher(scalars)
                    .replaceAll(
                            m ->
                                    Matcher.quoteReplacement(
                                            m.group(1) != null
                                                    ? m.group()
                                                    : "\"" + REMOVED + "\""));
        }
        return JS_PROPERTY_STRING
                .matcher(content)
                .replaceAll(m -> Matcher.quoteReplacement(m.group(1) + "'" + REMOVED + "'"));
    }

    /** 줄 이어쓰기(끝 \\) 뒷줄은 빈 줄로 둬 줄 번호를 지킨다. */
    private static String properties(String content) {
        StringBuilder out = new StringBuilder(content.length());
        boolean first = true;
        boolean continued = false;
        for (String line : (Iterable<String>) content.lines()::iterator) {
            if (!first) {
                out.append('\n');
            }
            first = false;
            boolean endsWithBackslash = line.endsWith("\\");
            if (continued) {
                continued = endsWithBackslash;
                continue;
            }
            Matcher m = PROPERTIES_LINE.matcher(line);
            if (m.matches()) {
                out.append(m.group(1)).append(' ').append(REMOVED);
                continued = endsWithBackslash;
                continue;
            }
            Matcher space = PROPERTIES_SPACE_LINE.matcher(line);
            if (space.matches()) {
                out.append(space.group(1)).append(' ').append(REMOVED);
                continued = endsWithBackslash;
                continue;
            }
            out.append(line);
        }
        return out.toString();
    }

    private static String yaml(String content) {
        StringBuilder out = new StringBuilder(content.length());
        int blockIndent = -1;
        boolean first = true;
        for (String line : (Iterable<String>) content.lines()::iterator) {
            // 첫 줄이 빈 줄이어도 줄 수가 그대로여야 근거 줄 번호가 맞는다 (지운 줄도 빈 줄로 남긴다)
            if (!first) {
                out.append('\n');
            }
            first = false;
            if (blockIndent >= 0) {
                int indent = line.length() - line.stripLeading().length();
                if (line.isBlank() || indent > blockIndent) {
                    // 여러 줄 값(| >) 안의 줄은 지운다
                    continue;
                }
                blockIndent = -1;
            }
            Matcher block = YAML_BLOCK_START.matcher(line);
            if (block.matches()) {
                blockIndent = block.group(1).length();
                String head =
                        (block.group(2) == null ? "" : block.group(2))
                                + (block.group(3) == null ? "" : block.group(3).stripTrailing());
                out.append(block.group(1)).append(head.stripTrailing()).append(' ').append(REMOVED);
                continue;
            }
            Matcher kv = YAML_KEY_VALUE.matcher(line);
            if (kv.matches()) {
                out.append(kv.group(1)).append(' ').append(REMOVED);
                continue;
            }
            Matcher item = YAML_LIST_VALUE.matcher(line);
            out.append(item.matches() ? item.group(1) + " " + REMOVED : line);
        }
        return out.toString();
    }
}
