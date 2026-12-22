package com.vibenote.analysis.pipeline;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dockerfile·Docker Compose·GitHub Actions에 적힌 셸 명령과 환경변수의 비밀 값을 가린다 (AS-1 AC5). {@link
 * SecretRedactor}의 규칙은 따옴표 문자열과 YAML 키를 보므로, 따옴표 없는 {@code ENV PASSWORD=x}·{@code --token x}·{@code
 * mysql -px}를 여기서 본다. {@code $NAME}·{@code ${NAME}}·{@code ${{ … }}}처럼 밖에서 넣는 값은 그대로 둔다.
 */
final class ShellSecretRedactor {

    /** Dockerfile의 줄 이음: {@code \\}와 줄바꿈, 이어서 나오는 빈 줄과 주석 줄. */
    private static final String JOIN =
            "\\\\[ \\t]{0,64}+\\r?\\n(?:[ \\t]*+(?:#[^\\n]*+)?+\\r?\\n){0,64}+";

    /**
     * 값 하나: 공백 전까지 이어진 따옴표·이스케이프·글자. {@code ;|&)}는 {@code ENV}와 YAML에서 값의 일부라 함께 가린다. 줄 끝의 {@code
     * ]}와 뒤에 공백이 오는 쉼표만 목록의 기호로 보고 남긴다. 줄 이음은 따옴표 안팎에서 다음 줄까지 값으로 보되, 따옴표 밖에서 다음 줄이 옵션·다른 이름·명령을 잇는
     * 기호로 시작하면 거기서 끝난다.
     */
    private static final String WORD =
            "(?:\"(?:"
                    + JOIN
                    + "|\\\\.|[^\"\\\\\\n]++){0,512}+\"|'(?:"
                    + JOIN
                    + "|\\\\|[^'\\\\\\n]++){0,512}+'"
                    + "|\\$\\{\\{[^}\\n]{0,256}+}}|\\$\\{[^}\\n]{0,256}+}|"
                    + JOIN
                    + "[ \\t]*+(?![-&|;#]|[A-Za-z_][\\w.-]*+=)(?=\\S)|\\\\[^\\r\\n]"
                    + "|,(?!\\s)|](?!\\s{0,20}(?:\\n|$))|[^\\s\"'\\\\,\\]]){1,512}+";

    private static final Pattern VALUE = Pattern.compile("(?:\\\\\\r?\\n[ \\t]*+)?(" + WORD + ")");

    /** 같은 명령 안에서 건너뛰는 글자: 명령을 끊는 기호 앞까지, 이어 쓴 줄과 YAML 목록의 다음 줄 포함. */
    private static final String SAME_COMMAND =
            "(?:[^;&|\\n\\\\]|\\\\\\r?\\n|\\\\.|\\n[ \\t]{0,40}-[ \\t]){0,300}?";

    /** 옵션과 값 사이: 공백, 배열의 {@code ", "}, 이어 쓴 줄, YAML 목록의 다음 줄. */
    private static final String GAP =
            "[\"']?(?:[ \\t]*+,\\s{0,64}+|(?:[ \\t]|\\\\\\r?\\n){1,64}+"
                    + "|\\s{1,64}+-[ \\t]{1,8}+)";

    /** 이름과 {@code =}. 값은 비밀 이름일 때만 따로 읽는다 (긴 줄에서도 선형 시간). */
    private static final Pattern NAME_EQUALS =
            Pattern.compile("(?<![\\w$.-])-{0,2}+([A-Za-z_][\\w.-]{0,128}+)=");

    /** {@code ENV NAME value} (예전 형식). 값은 줄 끝까지다. */
    private static final Pattern ENV_SPACE =
            Pattern.compile(
                    "(?im)^([ \\t]*+(?:ENV|ARG)[ \\t]++([\\w.-]{1,128}+)"
                            + "(?:[ \\t]|\\\\\\r?\\n)++)(?=\\S)((?:"
                            + JOIN
                            + "|[^\\\\\\n]++|\\\\){1,512}+)$");

    /** YAML 매핑의 {@code DB_PASS: x}와 따옴표 없는 목록 {@code - DB_PASS=a b}. 값은 줄 끝까지다. */
    private static final Pattern YAML_ENTRY =
            Pattern.compile(
                    "(?m)^([ \\t]*+(?:-[ \\t]++)?[\"']?([\\w.-]{1,128}+)[\"']?[ \\t]*+:[ \\t]++)"
                            + "(?![|>&*\\[{])(\\S.*)$");

    private static final Pattern YAML_LIST_ENTRY =
            Pattern.compile("(?m)^([ \\t]*+-[ \\t]++([\\w.-]{1,128}+)=)(?![\"'])(\\S.*)$");

    /** {@code --token x}·{@code "--requirepass", "x"}. */
    private static final Pattern OPTION =
            Pattern.compile(
                    "(?<![\\w-])(--?([A-Za-z][\\w.-]{0,128}+)" + GAP + ")(?!-)(" + WORD + ")");

    /** {@code mysql -p비밀번호}: 붙여 쓴 것만 비밀번호다. {@code -p3306:3306}은 포트다. */
    private static final Pattern MYSQL_PASSWORD =
            Pattern.compile(
                    "(?i)(\\b(?:mysql|mariadb)(?:-?[a-z]{1,20})?+\\b(?!:)"
                            + SAME_COMMAND
                            + "(?<![\\w-])(?-i:-p))(?!\\d{1,5}:\\d)("
                            + WORD
                            + ")");

    /** 띄어 쓴 짧은 옵션이 비밀번호인 명령. */
    private static final Pattern SHORT_PASSWORD =
            Pattern.compile(
                    "(\\b(?:(?:login|sshpass|mongo(?:sh|dump|restore|export|import)?)\\b"
                            + SAME_COMMAND
                            + "(?<![\\w-])-p|redis-cli\\b"
                            + SAME_COMMAND
                            + "(?<![\\w-])-a)(?:"
                            + GAP
                            + ")?)(?!-)("
                            + WORD
                            + ")");

    /** 따옴표 안의 나머지. 줄 이음을 건너 닫는 따옴표 앞까지다. */
    private static final String QUOTED_REST =
            "((?:" + JOIN + "|[^\"'\\\\\\n]|\\\\.){1,2048}+)(?=[\"'])";

    private static final String CURL_USER =
            "(\\bcurl\\b" + SAME_COMMAND + "(?<![\\w-])(?:-u|--user)(?:=|" + GAP + ")?";

    /** {@code curl -u 이름:비밀번호}. */
    private static final Pattern USER_PASSWORD =
            Pattern.compile(CURL_USER + "[\\w.@-]{1,128}+:)(" + WORD + ")");

    private static final Pattern QUOTED_USER_PASSWORD =
            Pattern.compile(CURL_USER + "[\"'][\\w.@-]{1,128}+:)" + QUOTED_REST);

    /** 따옴표 안 HTTP 헤더 {@code 'X-Api-Key: x'}. */
    private static final Pattern HEADER =
            Pattern.compile(
                    "(?i)([\"'](?:[\\w-]{0,64}(?:token|key|secret|password)|authorization|cookie)"
                            + ":[ \\t]*+(?:(?:token|bearer|basic)[ \\t]++)?+)"
                            + QUOTED_REST);

    /** {@code aws configure set 이름 값}·{@code npm config set 이름 값}. */
    private static final Pattern CONFIG_SET =
            Pattern.compile(
                    "(\\bconfig(?:ure)?[ \\t]++set[ \\t]++(?:\\S{0,200}[:/])?"
                            + "([\\w.-]{1,128}+)[ \\t]++)("
                            + WORD
                            + ")");

    /** {@code echo 값 | chpasswd}처럼 비밀번호를 받는 명령에 넘긴 값. */
    private static final Pattern PIPED =
            Pattern.compile(
                    "(\\b(?:echo|printf)[ \\t]++(?:-\\w++[ \\t]++)*+)((?:"
                            + JOIN
                            + "|[^|\\\\\\n]|\\\\.){1,1024}+)"
                            + "(?=\\|[^\\n]{0,300}?(?:passwd|password-stdin))");

    /** 명령 안 JSON의 {@code "password": "x"} (따옴표를 이스케이프한 것 포함). */
    private static final Pattern JSON_ENTRY =
            Pattern.compile(
                    "(\\\\?[\"']([\\w.-]{1,128}+)\\\\?[\"'][ \\t]*+:[ \\t]*+\\\\?[\"'])"
                            + "([^\"'\\\\\\n]{1,4096}+)(?=\\\\?[\"'])");

    /** {@code .netrc}의 {@code login 이름 password 값}. */
    private static final Pattern NETRC =
            Pattern.compile("(\\blogin\\s++\\S{1,256}+\\s++password\\s++)([^\\s\"'\\\\]{1,1024}+)");

    /** {@code https://토큰@github.com}. 짧은 것은 계정 이름일 수 있어 둔다. */
    private static final Pattern URL_TOKEN =
            Pattern.compile("(://)([^\\s/@:\"'$\\[]{16,1024}+)(?=@)");

    /** 밖에서 넣는 값만으로 된 것. */
    private static final Pattern REFERENCE =
            Pattern.compile(
                    "[\"']?(?:\\$\\w++|\\$\\{\\w++}"
                            + "|\\$\\{\\{[\\w .\\[\\]-]{0,200}+}}|\\$\\([^\"'\\n]*+)[\"']?\\s*");

    /** {@code ${NAME:-기본값}}: 기본값만 가린다. */
    private static final Pattern REFERENCE_WITH_DEFAULT =
            Pattern.compile("([\"']?\\$\\{\\w++:?[-=])([^}]++)(}[\"']?)");

    /** 비밀번호를 줄여 쓴 이름 ({@code DB_PASS}·{@code requirepass}). {@code BYPASS}·{@code COMPASS}는 아니다. */
    private static final Pattern PASS_NAME =
            Pattern.compile(
                    "(?i)(?:^|[_.-])(?:pass|pw)$"
                        + "|(?:db|user|root|admin|sql|redis|mail|smtp|require)pass$|^masterauth$");

    private static final Pattern NEWLINE = Pattern.compile("\\r?\\n[ \\t]*+");

    private static final Pattern LINE_END = Pattern.compile("\\r?\\n");

    private static final Pattern JOINED_END = Pattern.compile(" ?\\\\(\\r?\\n)");

    private static final Pattern OPTION_NAME = Pattern.compile("--?[A-Za-z][\\w.-]{0,128}");

    private ShellSecretRedactor() {}

    static String redact(String content, boolean yaml) {
        String result = content;
        if (yaml) {
            // 값이 줄 끝까지인 것을 먼저 본다 (낱말 하나만 가리고 뒤가 남지 않게)
            result = replace(YAML_ENTRY, result, 2, 3);
            result = replace(YAML_LIST_ENTRY, result, 2, 3);
        }
        result = assignments(result);
        if (!yaml) {
            result = replace(ENV_SPACE, result, 2, 3);
        }
        result = options(result);
        result = replace(MYSQL_PASSWORD, result, 0, 2);
        result = replace(SHORT_PASSWORD, result, 0, 2);
        result = replace(USER_PASSWORD, result, 0, 2);
        result = replace(QUOTED_USER_PASSWORD, result, 0, 2);
        result = replace(HEADER, result, 0, 2);
        result = replace(CONFIG_SET, result, 2, 3);
        result = replace(JSON_ENTRY, result, 2, 3);
        result = replace(NETRC, result, 0, 2);
        result = replace(URL_TOKEN, result, 0, 2);
        return replace(PIPED, result, 0, 2);
    }

    /**
     * YAML이 한 줄로 이어 읽는 값({@code run: >} 등)은 줄을 이은 명령으로 보고 가린다. 규칙이 보는 동안만 줄 끝에 {@code \\}를 붙였다 뗀다:
     * 줄 번호와 들여쓰기가 그대로다.
     */
    static String redactJoined(String content, List<ConfigSecretValues.Located> values) {
        StringBuilder out = new StringBuilder(content.length());
        int copied = 0;
        for (ConfigSecretValues.Located value :
                values.stream()
                        .sorted(Comparator.comparingInt(ConfigSecretValues.Located::start))
                        .toList()) {
            if (value.start() < copied) {
                continue; // 별칭으로 두 번 잡힌 값
            }
            String joined =
                    LINE_END.matcher(content.substring(value.start(), value.end()))
                            .replaceAll(" \\\\$0");
            out.append(content, copied, value.start())
                    .append(JOINED_END.matcher(redact(joined, true)).replaceAll("$1"));
            copied = value.end();
        }
        return out.append(content, copied, content.length()).toString();
    }

    /** {@code --token}처럼 값을 다음 원소로 받는 비밀 옵션인가. */
    static boolean isSecretOptionName(String text) {
        return OPTION_NAME.matcher(text).matches()
                && isSecretOption(text.substring(text.startsWith("--") ? 2 : 1));
    }

    static boolean isOptionOrReference(String text) {
        return text.startsWith("-") || REFERENCE.matcher(text).matches();
    }

    private static String assignments(String content) {
        Matcher name = NAME_EQUALS.matcher(content);
        Matcher value = VALUE.matcher(content);
        StringBuilder out = new StringBuilder(content.length());
        int copied = 0;
        int from = 0;
        while (name.find(from)) {
            from = name.end();
            if (!isSecret(name.group(1))) {
                continue;
            }
            int[] range = valueRange(content, name.start(), name.end(), value);
            if (range != null) {
                out.append(content, copied, range[0])
                        .append(hide(content.substring(range[0], range[1])));
                copied = range[1];
                from = range[1];
            }
        }
        return copied == 0 ? content : out.append(content, copied, content.length()).toString();
    }

    /** {@code "NAME=값 값"}처럼 이름부터 따옴표로 감쌌으면 닫는 따옴표까지, 아니면 낱말 하나. */
    private static int[] valueRange(String content, int nameStart, int start, Matcher value) {
        char before = nameStart > 0 ? content.charAt(nameStart - 1) : ' ';
        if (before == '"' || before == '\'') {
            int close = content.indexOf(before, start);
            int newline = lineEnd(content, start);
            if (close >= 0 && (newline < 0 || close < newline)) {
                return new int[] {start, close};
            }
        }
        value.region(start, content.length());
        return value.lookingAt() ? new int[] {value.start(1), value.end(1)} : null;
    }

    /** 줄 이음을 건너뛴 줄의 끝. 없으면 -1. */
    private static int lineEnd(String content, int start) {
        int newline = content.indexOf('\n', start);
        while (newline > start) {
            int last = newline - 1;
            while (last > start && Character.isWhitespace(content.charAt(last))) {
                last--;
            }
            if (content.charAt(last) != '\\') {
                return newline;
            }
            newline = content.indexOf('\n', newline + 1);
        }
        return newline;
    }

    private static String options(String content) {
        return OPTION.matcher(content)
                .replaceAll(
                        m ->
                                Matcher.quoteReplacement(
                                        isSecretOption(m.group(2))
                                                ? m.group(1) + hide(m.group(3))
                                                : m.group()));
    }

    private static boolean isSecretOption(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return !lower.endsWith("stdin")
                && !lower.endsWith("file")
                && !lower.endsWith("path")
                && !lower.endsWith("tokens")
                && isSecret(name);
    }

    /** 다른 규칙이 비밀로 보지 않는, 비밀번호를 줄여 쓴 이름. */
    static boolean isPassName(String name) {
        return PASS_NAME.matcher(name).find();
    }

    /** {@code 이름=값}의 이름이 비밀인가. */
    static boolean isSecretAssignment(String text) {
        Matcher m = NAME_EQUALS.matcher(text);
        return m.lookingAt() && isSecret(m.group(1));
    }

    private static boolean isSecret(String name) {
        return SecretRedactor.isSecretKey(name)
                || SecretRedactor.isSecretIdentifier(name)
                || PASS_NAME.matcher(name).find();
    }

    /** {@code nameGroup}이 0이면 늘 가리고, 아니면 그 묶음이 비밀 이름일 때만 가린다. */
    private static String replace(Pattern pattern, String content, int nameGroup, int valueGroup) {
        return pattern.matcher(content)
                .replaceAll(
                        m ->
                                Matcher.quoteReplacement(
                                        nameGroup == 0 || isSecret(m.group(nameGroup))
                                                ? m.group(1) + hide(m.group(valueGroup))
                                                : m.group()));
    }

    private static String hide(String value) {
        if (value.isBlank()
                || value.contains(SecretRedactor.REDACTED)
                || (SecretRedactor.REDACTED).startsWith(value) && value.length() > 1
                || REFERENCE.matcher(value).matches()) {
            return value;
        }
        Matcher withDefault = REFERENCE_WITH_DEFAULT.matcher(value);
        if (withDefault.matches()) {
            return withDefault.group(1) + SecretRedactor.REDACTED + withDefault.group(3);
        }
        boolean quoted =
                value.length() >= 2
                        && (value.charAt(0) == '"' || value.charAt(0) == '\'')
                        && value.charAt(value.length() - 1) == value.charAt(0);
        // 이어 쓴 줄까지 가려도 줄 번호가 그대로이게, 줄 이음을 값 앞에 남긴다 (YAML 안에서도 읽히게 들여쓰기까지)
        StringBuilder lines = new StringBuilder();
        Matcher newline = NEWLINE.matcher(value);
        while (newline.find()) {
            lines.append('\\').append(newline.group());
        }
        return quoted
                ? lines.toString() + value.charAt(0) + SecretRedactor.REDACTED + value.charAt(0)
                : lines + SecretRedactor.REDACTED;
    }
}
