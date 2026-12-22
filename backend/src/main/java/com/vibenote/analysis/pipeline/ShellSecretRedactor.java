package com.vibenote.analysis.pipeline;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dockerfile·Docker Compose·GitHub Actions에 적힌 셸 명령과 환경변수의 비밀 값을 가린다 (AS-1 AC5). {@link
 * SecretRedactor}의 규칙은 따옴표 문자열과 YAML 키를 보므로, 따옴표 없는 {@code ENV PASSWORD=x}·{@code --token x}·{@code
 * mysql -px}를 여기서 본다. {@code $NAME}·{@code ${NAME}}·{@code ${{ … }}}처럼 밖에서 넣는 값은 그대로 둔다.
 */
final class ShellSecretRedactor {

    /**
     * 값 하나: 공백 전까지 이어진 따옴표·이스케이프·글자. {@code ;|&)}는 {@code ENV}와 YAML에서 값의 일부라 함께 가린다. 줄 끝의 {@code
     * ]}와 뒤에 공백이 오는 쉼표만 목록의 기호로 보고 남긴다.
     */
    private static final String WORD =
            "(?:\"(?:\\\\.|[^\"\\\\\\n]){0,4096}+\"|'[^'\\n]{0,4096}+'"
                    + "|\\$\\{\\{[^}\\n]{0,256}+}}|\\$\\{[^}\\n]{0,256}+}"
                    + "|\\\\\\r?\\n(?=\\S)|\\\\[^\\r\\n]"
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
                            + "(?:[ \\t]|\\\\\\r?\\n)++)(?!=)(\\S.*)$");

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

    /** {@code curl -u 이름:비밀번호}. */
    private static final Pattern USER_PASSWORD =
            Pattern.compile(
                    "(\\bcurl\\b"
                            + SAME_COMMAND
                            + "(?<![\\w-])(?:-u|--user)(?:=|"
                            + GAP
                            + ")?[\"']?[\\w.@-]{1,128}+:)([^\\s\"']{1,1024}+)");

    /** 따옴표 안 HTTP 헤더 {@code 'X-Api-Key: x'}. */
    private static final Pattern HEADER =
            Pattern.compile(
                    "(?i)([\"'](?:[\\w-]{0,64}(?:token|key|secret|password)|authorization|cookie):["
                            + " \\t]*+(?:(?:token|bearer|basic)[ \\t]++)?+)([^\"'\\n"
                            + "]{1,4096}+)(?=[\"'])");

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
                    "(\\b(?:echo|printf)[ \\t]++(?:-\\w++[ \\t]++)*+)([^|\\n]{1,1024}+)"
                            + "(?=\\|[^\\n]{0,300}?(?:passwd|password-stdin))");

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
        result = replace(HEADER, result, 0, 2);
        result = replace(CONFIG_SET, result, 2, 3);
        return replace(PIPED, result, 0, 2);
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
            int newline = content.indexOf('\n', start);
            if (close >= 0 && (newline < 0 || close < newline)) {
                return new int[] {start, close};
            }
        }
        value.region(start, content.length());
        return value.lookingAt() ? new int[] {value.start(1), value.end(1)} : null;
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
        // 이어 쓴 줄까지 가려도 줄 번호가 그대로이게 줄 수만큼 남긴다
        String lines = "\\\n".repeat((int) value.chars().filter(c -> c == '\n').count());
        return quoted
                ? value.charAt(0) + SecretRedactor.REDACTED + value.charAt(0) + lines
                : SecretRedactor.REDACTED + lines;
    }
}
