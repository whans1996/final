package com.vibenote.analysis.full;

import com.vibenote.analysis.deploy.DeployConfig;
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
    // properties 공백 구분 (key value)
    private static final Pattern PROPERTIES_SPACE_LINE =
            Pattern.compile("^(\\s*[^#!\\s=:][^\\s=:]*)\\s+\\S.*$");
    // YAML은 형식을 하나씩 쫓지 않고 허용 목록으로 본다 (Codex 리뷰 2회): 키 줄은 키 이름만, 목록 값은 "-"만 남기고, 값 뒤에 이어지는 줄(여러
    // 줄 값·따옴표 이어쓰기·흐름 모음)과 알아보지 못한 줄은 빈 줄로 둔다. 키는 일반·큰따옴표·작은따옴표 모두
    private static final String YAML_KEY =
            "(?:\"(?:[^\"\\\\]|\\\\.)*\"|'(?:[^']|'')*'|[^\\s#'\"\\-?:,\\[\\]{}&*!|>%@`][^:#]*?|-[^\\s:#][^:#]*?)";
    private static final Pattern YAML_KEY_LINE =
            Pattern.compile("^(\\s*)(-\\s+)?(" + YAML_KEY + ")\\s*:(?:\\s+(.*))?$");
    private static final Pattern YAML_LIST_ITEM = Pattern.compile("^(\\s*)-(?:\\s+(.*))?$");
    // 값이 앵커·태그뿐이면(base: &base) 아래 줄이 그 키의 하위 키다
    private static final Pattern YAML_ANCHOR_ONLY = Pattern.compile("^(?:[&!]\\S*\\s*)+(?:#.*)?$");
    private static final Pattern YAML_DOC_MARKER = Pattern.compile("^(?:---|\\.\\.\\.)(?:\\s.*)?$");
    // JSON·JS도 허용 목록이다 (Codex 리뷰 3회): 키만 남기고 모든 값 글자(문자열·숫자·true/false/null, 배열 원소 포함)를 지운다.
    // 문자열을 앞에서부터 통째로 소비하므로 문자열 안의 숫자·낱말은 따로 잡히지 않는다. 뒤에 콜론이 붙은 문자열(group 1)이 키다
    private static final Pattern JSON_TOKEN =
            Pattern.compile(
                    "\"(?:[^\"\\\\]|\\\\.)*\"(\\s*:)?|-?\\d[\\d.eE+-]*|\\btrue\\b|\\bfalse\\b|\\bnull\\b");
    // JS 설정: 주석(group 1)은 둔다. 문자열·템플릿(group 2)과 숫자(group 3)는 지우되, 객체 키 문자열({ 또는 , 뒤, : 앞)과 모듈
    // 이름(import·from·require( 뒤)은 둔다. 따옴표 문자열은 백슬래시 줄 이어쓰기(LF·CRLF)까지 한 문자열로 소비한다 (Codex 리뷰)
    private static final Pattern JS_TOKEN =
            Pattern.compile(
                    "(//[^\\n"
                        + "]*|/\\*[\\s\\S]*?\\*/)|('(?:[^'\\\\\\n"
                        + "]|\\\\(?:\\r"
                        + "\\n"
                        + "|[\\s\\S]))*'|\"(?:[^\"\\\\\\n"
                        + "]|\\\\(?:\\r"
                        + "\\n"
                        + "|[\\s\\S]))*\"|`(?:[^`\\\\]|\\\\[\\s\\S])*`)"
                        + "|((?<![\\w$.])(?:0[xXoObB][\\da-fA-F_]+|\\d[\\d_]*(?:\\.\\d[\\d_]*)?(?:[eE][+-]?\\d+)?|\\.\\d+)n?(?![\\w$]))");
    private static final Pattern JS_MODULE_BEFORE =
            Pattern.compile("(?:\\bfrom|\\bimport|\\brequire\\s*\\(|\\bimport\\s*\\()\\s*$");

    private static final Pattern DOCKER_WORD =
            Pattern.compile(
                    "(?i)ENV|ARG|RUN|CMD|ENTRYPOINT|COPY|ADD|WORKDIR|USER|VOLUME|LABEL|HEALTHCHECK|SHELL|STOPSIGNAL|ONBUILD");

    private ConfigValueStripper() {}

    /** 값을 지울 설정 파일인가. */
    public static boolean isConfig(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        return DeployConfig.Kind.of(path) == DeployConfig.Kind.DOCKERFILE
                || name.endsWith(".yml")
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
        if (DeployConfig.Kind.of(path) == DeployConfig.Kind.DOCKERFILE) {
            return dockerfile(content);
        }
        if (name.endsWith(".properties")) {
            return properties(content);
        }
        if (name.endsWith(".yml") || name.endsWith(".yaml")) {
            return yaml(content);
        }
        if (name.endsWith(".json")) {
            return JSON_TOKEN
                    .matcher(content)
                    .replaceAll(
                            m ->
                                    Matcher.quoteReplacement(
                                            m.group(1) != null
                                                    ? m.group()
                                                    : "\"" + REMOVED + "\""));
        }
        return javascript(content);
    }

    private static String javascript(String content) {
        Matcher m = JS_TOKEN.matcher(content);
        StringBuilder out = new StringBuilder(content.length());
        while (m.find()) {
            String keep;
            if (m.group(1) != null) {
                keep = m.group();
            } else if (m.group(2) != null) {
                // 여러 줄 문자열을 지워도 줄 번호가 그대로이게 줄바꿈 수만큼 남긴다
                keep =
                        jsKeyOrModule(content, m.start(), m.end())
                                ? m.group()
                                : "'" + REMOVED + "'" + "\n".repeat(newlines(m.group()));
            } else {
                keep = REMOVED;
            }
            m.appendReplacement(out, Matcher.quoteReplacement(keep));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Dockerfile은 {@code FROM}·{@code EXPOSE}와 명령 이름만 남긴다. 줄 수는 그대로다 (AS-1 AC5). */
    private static String dockerfile(String content) {
        String[] lines = content.split("\n", -1);
        boolean continued = false;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            boolean next = line.endsWith("\\");
            if (continued) {
                lines[i] = "";
            } else if (!line.isEmpty() && !line.startsWith("#")) {
                String word = line.split("\\s", 2)[0];
                boolean open = word.equalsIgnoreCase("FROM") || word.equalsIgnoreCase("EXPOSE");
                boolean instruction = DOCKER_WORD.matcher(word).matches();
                lines[i] = open ? line : (instruction ? word + " " : "") + REMOVED;
            }
            continued = next && !line.startsWith("#");
        }
        return String.join("\n", lines);
    }

    private static int newlines(String s) {
        return (int) s.chars().filter(c -> c == '\n').count();
    }

    /** 객체 키 문자열({ 또는 , 뒤이고 : 앞)이거나 모듈 이름(import·from·require( 뒤)인가. */
    private static boolean jsKeyOrModule(String content, int start, int end) {
        int after = end;
        while (after < content.length() && Character.isWhitespace(content.charAt(after))) {
            after++;
        }
        int before = start - 1;
        while (before >= 0 && Character.isWhitespace(content.charAt(before))) {
            before--;
        }
        if (after < content.length()
                && content.charAt(after) == ':'
                && before >= 0
                && (content.charAt(before) == '{' || content.charAt(before) == ',')) {
            return true;
        }
        return JS_MODULE_BEFORE.matcher(content.substring(Math.max(0, start - 20), start)).find();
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
        int valueCol = -1; // 이 열보다 깊은 줄은 앞 값의 이어지는 줄
        char quote = 0; // 닫히지 않은 따옴표 값
        boolean first = true;
        for (String line : (Iterable<String>) content.lines()::iterator) {
            // 지운 줄도 빈 줄로 남겨 줄 수(근거 줄 번호)를 지킨다
            if (!first) {
                out.append('\n');
            }
            first = false;
            if (quote != 0) {
                if (closes(line, 0, quote)) {
                    quote = 0;
                }
                continue;
            }
            int indent = line.length() - line.stripLeading().length();
            if (valueCol >= 0) {
                if (line.isBlank() || indent > valueCol) {
                    continue;
                }
                valueCol = -1;
            }
            String body = line.strip();
            if (body.isEmpty() || body.startsWith("#") || YAML_DOC_MARKER.matcher(body).matches()) {
                out.append(line);
                continue;
            }
            Matcher key = YAML_KEY_LINE.matcher(line);
            if (key.matches()) {
                String dash = key.group(2) == null ? "" : key.group(2);
                String rest = key.group(4) == null ? "" : key.group(4).strip();
                out.append(key.group(1)).append(dash).append(key.group(3)).append(':');
                if (rest.isEmpty()
                        || rest.startsWith("#")
                        || YAML_ANCHOR_ONLY.matcher(rest).matches()) {
                    continue;
                }
                out.append(' ').append(REMOVED);
                valueCol = indent + dash.length();
                quote = openQuote(rest);
                continue;
            }
            Matcher item = YAML_LIST_ITEM.matcher(line);
            if (item.matches()) {
                String rest = item.group(2) == null ? "" : item.group(2).strip();
                out.append(item.group(1)).append('-');
                if (rest.isEmpty() || rest.startsWith("#")) {
                    continue;
                }
                out.append(' ').append(REMOVED);
                valueCol = indent;
                quote = openQuote(rest);
            }
            // 알아보지 못한 줄은 빈 줄
        }
        return out.toString();
    }

    /** 값이 따옴표로 시작해 그 줄에서 닫히지 않으면 그 따옴표, 아니면 0. */
    private static char openQuote(String value) {
        char q = value.charAt(0);
        if (q != '"' && q != '\'') {
            return 0;
        }
        return closes(value, 1, q) ? 0 : q;
    }

    /** from부터 닫는 따옴표가 있는가. 큰따옴표는 \\ 이스케이프, 작은따옴표는 '' 이스케이프. */
    private static boolean closes(String s, int from, char q) {
        for (int i = from; i < s.length(); i++) {
            char c = s.charAt(i);
            if (q == '"' && c == '\\') {
                i++;
            } else if (c == q) {
                if (q == '\'' && i + 1 < s.length() && s.charAt(i + 1) == '\'') {
                    i++;
                } else {
                    return true;
                }
            }
        }
        return false;
    }
}
