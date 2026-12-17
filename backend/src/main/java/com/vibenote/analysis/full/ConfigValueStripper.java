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
    private static final Pattern YAML_LIST_VALUE = Pattern.compile("^(\\s*-)\\s+[^\\s:][^:]*$");
    private static final Pattern YAML_BLOCK_START =
            Pattern.compile("^(\\s*)[^#\\s][^:]*:\\s*[|>][-+]?\\s*$");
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
            return eachLine(content, ConfigValueStripper::properties);
        }
        if (name.endsWith(".yml") || name.endsWith(".yaml")) {
            return yaml(content);
        }
        if (name.endsWith(".json")) {
            return JSON_SCALAR
                    .matcher(content)
                    .replaceAll(m -> Matcher.quoteReplacement(m.group(1) + "\"" + REMOVED + "\""));
        }
        return JS_PROPERTY_STRING
                .matcher(content)
                .replaceAll(m -> Matcher.quoteReplacement(m.group(1) + "'" + REMOVED + "'"));
    }

    private static String properties(String line) {
        Matcher m = PROPERTIES_LINE.matcher(line);
        return m.matches() ? m.group(1) + " " + REMOVED : line;
    }

    private static String yaml(String content) {
        StringBuilder out = new StringBuilder(content.length());
        int blockIndent = -1;
        for (String line : (Iterable<String>) content.lines()::iterator) {
            if (!out.isEmpty()) {
                out.append('\n');
            }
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
                out.append(line.substring(0, line.indexOf(':') + 1)).append(' ').append(REMOVED);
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

    private static String eachLine(String content, java.util.function.UnaryOperator<String> op) {
        StringBuilder out = new StringBuilder(content.length());
        for (String line : (Iterable<String>) content.lines()::iterator) {
            if (!out.isEmpty()) {
                out.append('\n');
            }
            out.append(op.apply(line));
        }
        return out.toString();
    }
}
