package com.vibenote.analysis.pipeline;

import com.vibenote.analysis.deploy.DeployConfig;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 저장·LLM 전송 전에 키로 보이는 값을 {@code [REDACTED]}로 바꾼다 (F-05a 5.2절, AC6).
 *
 * <p>모든 파일: 알려진 키 형식, URL 안 계정 비밀번호({@code scheme://user:pass@host})와 {@code password=} 같은 쿼리
 * 값(#456). 설정 파일(.yml·.yaml·.properties): 키 이름에 password·secret 등이 들어가거나 마지막 단어가 key인 항목의 값. 값이 비어
 * 있거나 기본값 없는 환경변수 참조({@code ${NAME}})면 그대로 두고, {@code ${NAME:기본값}}이면 기본값만 가린다.
 *
 * <p>설정 파일이 아닌 텍스트 파일(#456): 마지막 단어가 비밀 키워드인 식별자({@code password}, {@code API_KEY}, {@code
 * clientSecret})에 대입한 문자열 리터럴, XML {@code <property name="password" value="…"/>}와 {@code
 * <secretKey>…</secretKey>}. 공백·한글이 든 값은 화면 문구로 보고 그대로 둔다.
 *
 * <p>설정 파일은 두 번 가린다. 1차는 줄 단위(형식이 깨져도 동작), 2차는 실제 파서로 비밀 키 아래 값을 모아 본문 전체에서 가린다({@link
 * ConfigSecretValues}).
 */
public final class SecretRedactor {

    public static final String REDACTED = "[REDACTED]";

    /** 2차 마스킹 토큰 상한. 넘으면 비정상 설정으로 보고 파일 전체를 가린다 (토큰 수 × 본문 길이 비용 제한). */
    static final int MAX_SECRET_TOKENS = 200;

    private static final List<Pattern> KEY_PATTERNS =
            List.of(
                    // 닫는 줄이 없으면 파일 끝까지 가린다
                    Pattern.compile(
                            "-----BEGIN [A-Z ]*PRIVATE KEY-----[\\s\\S]*?"
                                    + "(?:-----END [A-Z ]*PRIVATE KEY-----|\\z)"),
                    Pattern.compile("AIza[0-9A-Za-z_-]{35}"),
                    // "task-list-..."처럼 단어 중간의 sk-는 키가 아니다
                    Pattern.compile("(?<![A-Za-z0-9])sk-[A-Za-z0-9_-]{20,}"),
                    Pattern.compile("gh[pousr]_[A-Za-z0-9]{36,}"),
                    Pattern.compile("github_pat_[A-Za-z0-9_]{22,}"),
                    Pattern.compile("AKIA[0-9A-Z]{16}"),
                    // #456 추가 형식 8종: Stripe(sk_·rk_), Slack, JWT, AWS 임시 키, Google OAuth 클라이언트 비밀,
                    // GitLab, npm, SendGrid
                    Pattern.compile("(?<![A-Za-z0-9])[rs]k_(?:live|test)_[A-Za-z0-9]{16,}"),
                    Pattern.compile("(?<![A-Za-z0-9])xox[abposr]-[A-Za-z0-9-]{10,}"),
                    Pattern.compile(
                            "(?<![A-Za-z0-9_-])eyJ[A-Za-z0-9_-]{8,}+\\.eyJ[A-Za-z0-9_-]{8,}+\\.[A-Za-z0-9_-]{8,}+"),
                    Pattern.compile("(?<![A-Z0-9])ASIA[0-9A-Z]{16}(?![0-9A-Z])"),
                    Pattern.compile("GOCSPX-[A-Za-z0-9_-]{24,}"),
                    Pattern.compile("(?<![A-Za-z0-9])glpat-[A-Za-z0-9_-]{20,}"),
                    Pattern.compile("(?<![A-Za-z0-9])npm_[A-Za-z0-9]{36,}"),
                    Pattern.compile("(?<![A-Za-z0-9])SG\\.[A-Za-z0-9_-]{22}\\.[A-Za-z0-9_-]{43}"),
                    // HTTP 인증 헤더 값 (Bearer·Basic 뒤 토큰만, 접두어는 남긴다). 16자 이상만 봐 문장 속 단어는 건너뛴다
                    Pattern.compile(
                            "(?<=\\b(?:[Bb]earer|[Bb]asic)[ \\t]{1,4})[A-Za-z0-9._~+/-]{16,}+=*+"),
                    // Basic은 짧은 base64(user:pass)도 있다: 8자 이상이고 숫자·+/=·소문자 뒤 대문자가 있으면
                    // (Authentication 같은 단어 제외)
                    Pattern.compile(
                            "(?<=\\b[Bb]asic[ \\t]{1,4})"
                                    + "(?=[A-Za-z0-9+/]{0,64}?(?:[0-9+/=]|[a-z][A-Z]))"
                                    + "[A-Za-z0-9+/]{8,64}+={0,2}+(?![A-Za-z0-9+/=])"),
                    // SQL 계정 비밀번호 (IDENTIFIED BY '…', PASSWORD '…'). 따옴표 안 값만
                    Pattern.compile(
                            "(?i)(?<=\\b(?:IDENTIFIED[ \\t]{1,8}BY|PASSWORD)[ \\t]{1,8}')"
                                    // 따옴표 두 개와 역슬래시 이스케이프는 값의 일부 (PR #469 Codex)
                                    + "(?:''|\\\\.|[^'\\\\\\r\\n]){1,4096}+(?=')"));

    /** 따옴표 문자열 하나 (이스케이프 포함, 공백 없음). 이어 붙인 뒷부분을 가릴 때 쓴다. */
    private static final String STRING_LITERAL =
            "(?:\"(?:\\\\\\S|[^\"\\\\\\s]){0,4096}+\"|'(?:\\\\\\S|[^'\\\\\\s]){0,4096}+'"
                    + "|\u0060(?:\\\\\\S|[^\u0060\\\\\\s]){0,4096}+\u0060)";

    /**
     * 설정 파일 밖 대입 (#456). group 1: 식별자, group 2: 여는 따옴표, group 3: 값. 식별자 뒤 따옴표({@code "password":
     * "x"}), {@code = : := =>}와 타입 표기({@code apiKey: string = "x"}, {@code val password: String =
     * "x"})를 받는다. 값은 연 따옴표와 같은 따옴표 전까지다(다른 종류 따옴표는 값의 일부, PR #469 Codex). 소유 수량자와 앞 글자 검사로 긴 줄에서도
     * 선형 시간이다. 비밀 식별자인지는 매칭 뒤 {@link #isSecretIdentifier}로 본다.
     */
    private static final Pattern ASSIGNMENT =
            Pattern.compile(
                    // 키 이름은 하이픈·점으로 이어도 전체를 본다 ('api-key', this.db.password, PR #469 Codex)
                    "(?<![\\w$])([A-Za-z_$][\\w$.-]{0,128}+)['\"]?[ \\t\\r\\n]{0,64}+"
                            // 타입 표기 (TS·Kotlin·Python). 안 맞으면 ':' 단독 대입으로 돌아간다.
                            // 연산자 앞뒤 줄바꿈도 받는다 (const password =\n  '…', PR #469 Codex)
                            // 메서드 인자도 대입처럼 본다 (setPassword("…"), .apiKey("…"))
                            // Groovy·Gradle의 괄호 없는 호출(password 'x')은 공백 뒤 빈 연산자로 본다
                            + "(?::[ \\t]*+[\\w$.<>\\[\\]|? ]{1,64}+="
                            + "|=>|:=|=|:|\\(|(?<=[ \\t]))[ \\t\\r"
                            + "\\n"
                            + "]{0,64}+"
                            // 값: 역슬래시 이스케이프(\" 등)는 값의 일부, 연 따옴표와 같은 따옴표에서 끝난다
                            // 빈 값도 받는다: "" + "비밀"처럼 빈 조각 뒤 연결식이 올 수 있다 (PR #469 Codex)
                            + "([\"'\u0060])((?:\\\\\\S|(?!\\2)[^\\\\\\s]){0,4096}+)\\2"
                            // group 4: + 로 이어 붙인 문자열들 (뒷부분도 값이다)
                            + "((?:[ \\t\\r\\n]{0,64}+\\+[ \\t\\r\\n]{0,64}+"
                            + STRING_LITERAL
                            + "){0,16}+)");

    private static final Pattern STRING_LITERAL_VALUE =
            Pattern.compile("([\"'\u0060])((?:\\\\\\S|(?!\\1)[^\\\\\\s]){1,4096}+)\\1");

    /** 태그 이름 뒤 속성 부분. 따옴표 안의 {@code >}는 태그 끝이 아니다 (PR #469 Codex 4차 뒤 점검). */
    private static final String XML_ATTRIBUTES_BODY =
            "(?:\"[^\"<]{0,4096}+\"|'[^'<]{0,4096}+'|[^<>\"']){0,8192}+";

    /** XML 여는 태그 하나 (여러 줄 가능). 속성은 {@link #XML_ATTRIBUTE}로 나눈다. */
    private static final Pattern XML_TAG =
            Pattern.compile("<[A-Za-z_][\\w:.-]{0,128}+(?:\\s" + XML_ATTRIBUTES_BODY + ")?>");

    /** 태그 안 속성 하나. group 1: 이름, group 2: 따옴표, group 3: 값(같은 따옴표 전까지). */
    private static final Pattern XML_ATTRIBUTE =
            Pattern.compile(
                    "([A-Za-z_][\\w:.-]{0,128}+)[ \\t\\r"
                            + "\\n"
                            + "]{0,64}+=[ \\t\\r"
                            + "\\n"
                            + "]{0,64}+([\"'])((?:(?!\\2)[^<]){0,4096}+)\\2");

    /** 값 속성의 이름을 담는 속성 ({@code name="password"}·{@code key="ApiKey"}). */
    private static final Set<String> XML_NAME_ATTRIBUTES = Set.of("name", "key");

    /**
     * XML 요소 {@code <secretKey>x</secretKey>}. 속성·값 앞뒤 줄바꿈·CDATA를 받고, 요소 이름이나 {@code name}·{@code
     * key} 속성이 비밀 식별자면 가린다({@code <entry key="password">x</entry>}). group 1: 이름, 2: 속성, 3: 앞 공백,
     * 4: 값, 5: 뒤 공백.
     */
    private static final Pattern XML_ELEMENT =
            Pattern.compile(
                    "<([A-Za-z_][\\w:.-]{0,128}+)((?:\\s"
                            + XML_ATTRIBUTES_BODY
                            + ")?)>([ \\t\\r\\n]{0,64}+)"
                            + "(<!\\[CDATA\\[(?:(?!]]>)[^\\s]){1,4096}+]]>|[^<\\s]{1,4096}+)"
                            + "([ \\t\\r\\n]{0,64}+)</\\1>");

    /** URL 안 계정 정보 {@code scheme://user:pass@host}. group 1: 비밀번호 앞까지. */
    private static final Pattern URL_USERINFO =
            Pattern.compile(
                    "([A-Za-z][A-Za-z0-9+.-]{0,30}+://[^\\s/:@?#'\"<>\u0060]{1,256}+:)([^\\s@/?#'\"<>\u0060]{1,256}+)(?=@)");

    /** 비밀 쿼리 값 {@code ?password=x}, {@code &token=x}. group 1: 값 앞까지. */
    private static final Pattern URL_SECRET_QUERY =
            Pattern.compile(
                    "([?&;](?i:password|passwd|pwd|secret|client_secret|token|access_token|api_key|apikey)=)([^&\\s'\"#;<>\u0060]{1,1024}+)");

    /** 식별자 마지막 단어가 이것이면 비밀이다 (#456). */
    private static final Set<String> SECRET_LAST_WORDS =
            Set.of(
                    "password",
                    "passwd",
                    "pwd",
                    "passphrase",
                    "secret",
                    "token",
                    "credential",
                    "credentials",
                    "apikey");

    /** 마지막 단어가 key이면 바로 앞 단어가 이것일 때만 비밀이다 (cacheKey·storageKey는 아님). */
    private static final Set<String> SECRET_KEY_QUALIFIERS =
            Set.of(
                    "api",
                    "secret",
                    "private",
                    "access",
                    "signing",
                    "encryption",
                    "master",
                    "client");

    /**
     * 환경변수·템플릿 자리표시({@code ${NAME}}, {@code #{…}}, {@code {{…}}})로 시작하는 값. 비밀이 아니라 "밖으로 뺐다"는 근거라
     * 그대로 둔다 (F-05a: 기본값 없는 환경변수 참조는 그대로).
     */
    private static final Pattern PLACEHOLDER = Pattern.compile("^(?:\\$\\{|#\\{|\\{\\{)");

    private static final Pattern CAMEL_BOUNDARY = Pattern.compile("([a-z0-9])([A-Z])");
    private static final Pattern WORD_SEPARATOR = Pattern.compile("[^a-z0-9]+");

    /** 화면 문구로 볼 값: ASCII 밖 글자가 있다. */
    private static final Pattern NON_ASCII = Pattern.compile("[^\\x00-\\x7F]");

    /**
     * 한 줄 전체. group 1: 들여쓰기·키·구분자, group 2: 키, group 3: 값. 키에 '#'·'{'가 올 수 없으므로 주석 줄과 흐름 매핑 줄(- {a:
     * b})은 걸리지 않는다. 키를 소유 수량자로 읽어 구분자 없는 긴 줄에서도 백트래킹하지 않는다 (ReDoS 방지). 비밀 키워드가 들어 있는지는 매칭 뒤에 검사한다.
     */
    private static final Pattern CONFIG_ENTRY =
            Pattern.compile("([ \\t]*+(?:-[ \\t]++)?([^\\s:=#{]++)[ \\t]*+[:=][ \\t]*+)(.*)");

    /** .properties 한 줄. {@link #CONFIG_ENTRY}와 같되 키와 값을 공백만으로도 나눌 수 있다 ({@code key value}). */
    private static final Pattern PROPERTIES_ENTRY =
            Pattern.compile("([ \\t]*+([^\\s:=#!]++)(?:[ \\t]*+[:=][ \\t]*+|[ \\t]++))(.*)");

    /**
     * YAML 흐름 매핑 안의 항목 하나({@code {key: value, ...}}). group 1: 여는 기호·키·구분자, group 2: 키, group 3: 값.
     * 따옴표 문자열과 {@code ${...}} 안의 쉼표·중괄호는 값에 포함하고, 길이를 제한해 긴 줄에서도 선형 시간에 끝난다. 값에 '{'를 넣지 않아 중첩 매핑은
     * 다음 매칭에서 따로 검사한다.
     */
    private static final Pattern YAML_FLOW_ENTRY =
            Pattern.compile(
                    "([{,][ \\t]*+['\"]?([^\\s:,{}\\[\\]'\"]++)['\"]?[ \\t]*+:[ \\t]*+)"
                            + "((?:\"[^\"\\n]{0,4096}+\"|'[^'\\n]{0,4096}+'"
                            + "|\\$\\{[^}\\n]{0,256}+}|[^,{}\\n])*+)");

    /** YAML 블록 스칼라 지시자({@code |}, {@code >-} 등). 값은 다음 줄부터 더 깊은 들여쓰기로 이어진다. */
    private static final Pattern YAML_BLOCK_SCALAR =
            Pattern.compile("[|>][-+0-9]{0,2}[ \\t]*(?:#.*)?");

    private static final List<String> SECRET_KEYWORDS =
            List.of(
                    "password",
                    "secret",
                    "api-key",
                    "apikey",
                    "api_key",
                    "token",
                    "credential",
                    "privatekey",
                    "accesskey");

    /**
     * 마지막 단어가 key인 키 이름 ({@code key}, {@code private-key}, {@code ACCESS_KEY}, {@code aws.key},
     * {@code signingKey}, {@code JWTKey}). 단어 경계를 보므로 monkey·hockey는 걸리지 않는다 (#16).
     */
    private static final Pattern KEY_SUFFIX =
            Pattern.compile("(?:^|[-_.])(?i:key)$|[A-Za-z0-9]Key$");

    /** 공백이 아닌 글자 덩어리. 값 범위를 통째로 가릴 때 줄바꿈·들여쓰기를 남긴다. */
    private static final Pattern NON_SPACE = Pattern.compile("\\S+");

    /** key 규칙({@link #endsWithKeyWord})으로만 비밀인 값 중 본문 전체에서 가릴 토큰의 최소 길이. */
    static final int MIN_KEY_SUFFIX_TOKEN = 8;

    /**
     * key로 끝나도 비밀이 아닌 이름. 마지막 점 뒤 부분에서 구분자를 빼고 소문자로 비교한다 (#16). primary-key는 Azure 계정 키 이름이라 넣지
     * 않는다.
     */
    private static final Set<String> NON_SECRET_KEY_NAMES =
            Set.of("cachekey", "routingkey", "partitionkey", "sortkey", "foreignkey", "publickey");

    /** 기본값 없는 환경변수 참조 하나: {@code ${NAME}}, GitHub Actions의 {@code ${{ secrets.NAME }}} (따옴표 허용). */
    private static final Pattern PLAIN_ENV_REF =
            Pattern.compile(
                    "[ \\t]*['\"]?\\$\\{(?:[^}:]+|\\{[\\w .\\[\\]-]{0,200}})}['\"]?[ \\t]*");

    /** 기본값 있는 환경변수 참조 하나: group 1 앞부분, group 2 기본값, group 3 뒷부분. */
    private static final Pattern ENV_REF_WITH_DEFAULT =
            Pattern.compile("([ \\t]*['\"]?\\$\\{[^}:]+:)([^}]*)(}['\"]?[ \\t]*)");

    private SecretRedactor() {}

    public static String redact(String path, String content) {
        String result = content;
        for (Pattern pattern : KEY_PATTERNS) {
            result = pattern.matcher(result).replaceAll(Matcher.quoteReplacement(REDACTED));
        }
        String lower = path.toLowerCase(Locale.ROOT);
        boolean yaml = lower.endsWith(".yml") || lower.endsWith(".yaml");
        if (yaml && DeployConfig.Kind.of(path) != null) {
            result =
                    ShellSecretRedactor.redactJoined(
                            result, ConfigSecretValues.joinedLines(result));
        }
        if (yaml || lower.endsWith(".properties")) {
            ConfigSecretValues.Found found =
                    yaml
                            ? DeployConfig.Kind.of(path) != null
                                    ? ConfigSecretValues.fromDeployYaml(result)
                                    : ConfigSecretValues.fromYaml(result)
                            : ConfigSecretValues.fromProperties(result);
            Set<String> secrets = found.tokens();
            // 이스케이프·줄 이음으로 해석한 값이 원문 글자와 다르면 위치를 찾을 수 없으므로 파일 전체를 가린다
            String source = result;
            if (secrets.stream().anyMatch(secret -> !source.contains(secret))) {
                return REDACTED;
            }
            result = redactLocated(result, found.located());
            result = redactEverywhere(redactConfigValues(result, yaml), secrets);
            // 이스케이프·줄 이음으로 쓴 properties 키는 1차가 못 알아본다. 짧은 key 규칙 값이 남았으면 파일 전체를 가린다
            if (!yaml && ConfigSecretValues.hasShortSuffixSecrets(result)) {
                return REDACTED;
            }
        } else {
            result = redactCodeSecrets(result);
        }
        if (DeployConfig.Kind.of(path) != null) {
            result = ShellSecretRedactor.redact(result, yaml);
        }
        return redactUrlSecrets(result);
    }

    /** 설정 파일 밖: 비밀 식별자 대입, XML 속성 쌍·요소 (#456). */
    private static String redactCodeSecrets(String content) {
        String result =
                ASSIGNMENT
                        .matcher(content)
                        .replaceAll(m -> Matcher.quoteReplacement(redactAssignment(m)));
        if (result.indexOf('<') < 0) {
            return result;
        }
        result =
                XML_TAG.matcher(result)
                        .replaceAll(m -> Matcher.quoteReplacement(redactXmlTag(m.group())));
        return XML_ELEMENT
                .matcher(result)
                .replaceAll(m -> Matcher.quoteReplacement(redactXmlElement(m)));
    }

    /** 모든 파일: URL 계정 비밀번호와 비밀 쿼리 값 (#456). */
    private static String redactUrlSecrets(String content) {
        String result = content;
        if (result.contains("://")) {
            result =
                    URL_USERINFO
                            .matcher(result)
                            .replaceAll(
                                    m ->
                                            Matcher.quoteReplacement(
                                                    placeholder(m.group(2))
                                                            ? m.group()
                                                            : m.group(1) + REDACTED));
        }
        if (result.indexOf('=') < 0) {
            return result;
        }
        return URL_SECRET_QUERY
                .matcher(result)
                .replaceAll(
                        m ->
                                Matcher.quoteReplacement(
                                        placeholder(m.group(2))
                                                ? m.group()
                                                : m.group(1) + REDACTED));
    }

    /**
     * 식별자의 마지막 단어가 비밀 키워드다 (#456). camelCase·밑줄·하이픈·점으로 단어를 나눈다. {@code tokenType}·{@code
     * passwordHint}·{@code cacheKey}는 아니다.
     */
    static boolean isSecretIdentifier(String identifier) {
        String[] words =
                WORD_SEPARATOR.split(
                        CAMEL_BOUNDARY
                                .matcher(identifier)
                                .replaceAll("$1_$2")
                                .toLowerCase(Locale.ROOT));
        if (words.length == 0) {
            return false;
        }
        String last = words[words.length - 1];
        if (SECRET_LAST_WORDS.contains(last)) {
            return true;
        }
        return "key".equals(last)
                && words.length >= 2
                && SECRET_KEY_QUALIFIERS.contains(words[words.length - 2]);
    }

    /** 공백·ASCII 밖 글자가 없고 자리표시가 아닌 값만 비밀로 본다 (화면 문구 '비밀번호', {@code ${PW}} 제외). */
    /**
     * 한 태그 안에서 {@code name}·{@code key} 속성이 비밀 식별자면 {@code value} 속성 값을 가린다 (#456). 속성 순서와 상관없다 (PR
     * #469 Codex).
     */
    private static String redactXmlTag(String tag) {
        if (!hasSecretNameAttribute(tag)) {
            return tag;
        }
        return XML_ATTRIBUTE
                .matcher(tag)
                .replaceAll(
                        a ->
                                Matcher.quoteReplacement(
                                        "value".equalsIgnoreCase(a.group(1))
                                                        && looksLikeSecretValue(a.group(3))
                                                ? tag.substring(a.start(), a.start(3))
                                                        + REDACTED
                                                        + a.group(2)
                                                : a.group()));
    }

    private static String redactXmlElement(java.util.regex.MatchResult m) {
        String value = m.group(4);
        boolean cdata = value.startsWith("<![CDATA[");
        String inner = cdata ? value.substring(9, value.length() - 3) : value;
        boolean secret = isSecretIdentifier(m.group(1)) || hasSecretNameAttribute(m.group(2));
        if (!secret || !looksLikeSecretValue(inner)) {
            return m.group();
        }
        return "<"
                + m.group(1)
                + m.group(2)
                + ">"
                + m.group(3)
                + (cdata ? "<![CDATA[" + REDACTED + "]]>" : REDACTED)
                + m.group(5)
                + "</"
                + m.group(1)
                + ">";
    }

    private static boolean hasSecretNameAttribute(String attributes) {
        Matcher a = XML_ATTRIBUTE.matcher(attributes);
        while (a.find()) {
            if (XML_NAME_ATTRIBUTES.contains(a.group(1).toLowerCase(Locale.ROOT))
                    && isSecretIdentifier(a.group(3))) {
                return true;
            }
        }
        return false;
    }

    /** 대입 하나: 비밀 식별자면 첫 값(비었으면 그대로)과 이어 붙인 문자열들을 가린다. */
    private static String redactAssignment(java.util.regex.MatchResult m) {
        if (!isSecretIdentifier(m.group(1))) {
            return m.group();
        }
        String first = m.group(3);
        String tail = redactStrings(m.group(4));
        if (!looksLikeSecretValue(first)) {
            // 빈 첫 조각("" + "비밀")은 그대로 두고 뒤만 본다. 자리표시·화면 문구는 첫 조각 그대로
            return first.isEmpty()
                    ? m.group().substring(0, m.start(4) - m.start()) + tail
                    : m.group();
        }
        return m.group().substring(0, m.start(3) - m.start()) + REDACTED + m.group(2) + tail;
    }

    /** 이어 붙인 문자열 부분의 값만 가린다 (연산자·공백·빈 조각은 그대로). */
    private static String redactStrings(String tail) {
        if (tail.isEmpty()) {
            return tail;
        }
        return STRING_LITERAL_VALUE
                .matcher(tail)
                .replaceAll(
                        s ->
                                Matcher.quoteReplacement(
                                        looksLikeSecretValue(s.group(2))
                                                ? s.group(1) + REDACTED + s.group(1)
                                                : s.group()));
    }

    private static boolean looksLikeSecretValue(String value) {
        return !value.isEmpty() && !NON_ASCII.matcher(value).find() && !placeholder(value);
    }

    private static boolean placeholder(String value) {
        return PLACEHOLDER.matcher(value).find();
    }

    /**
     * 짧은 key 규칙 값이 든 YAML 값의 범위를 통째로 가린다 (#16). 공백·줄바꿈만 남기고 나머지 글자 덩어리를 모두 바꾼다. 토큰을 단어 경계로 골라 바꾸면
     * 이스케이프({@code "\tabc"})나 긴 비밀의 일부({@code abc-defghijk})에서 경계가 어긋나 새므로 범위 전체를 본다 (Codex 리뷰).
     */
    private static String redactLocated(String content, List<ConfigSecretValues.Located> located) {
        if (located.isEmpty()) {
            return content;
        }
        // 앞에서부터 한 번 훑어 이어 붙인다. 별칭으로 같은 값이 두 번 잡히면(겹치는 범위) 한 번만 바꾼다
        List<ConfigSecretValues.Located> sorted =
                located.stream()
                        .sorted(Comparator.comparingInt(ConfigSecretValues.Located::start))
                        .toList();
        StringBuilder result = new StringBuilder(content.length());
        int copied = 0;
        for (ConfigSecretValues.Located value : sorted) {
            if (value.start() < copied) {
                continue;
            }
            String segment = content.substring(value.start(), value.end());
            result.append(content, copied, value.start())
                    .append(
                            NON_SPACE
                                    .matcher(segment)
                                    .replaceAll(Matcher.quoteReplacement(REDACTED)));
            copied = value.end();
        }
        return result.append(content, copied, content.length()).toString();
    }

    /** 파서로 모은 비밀 토큰을 단어 경계 기준으로 본문 전체에서 가린다. 긴 토큰부터 맞춘다. */
    private static String redactEverywhere(String content, Set<String> secrets) {
        if (secrets.isEmpty()) {
            return content;
        }
        if (secrets.size() > MAX_SECRET_TOKENS) {
            return REDACTED;
        }
        return replaceTokens(content, secrets);
    }

    /** 토큰을 단어 경계 기준으로 가린다. 긴 토큰부터 맞춘다. */
    private static String replaceTokens(String content, Set<String> secrets) {
        String alternatives =
                secrets.stream()
                        .sorted(
                                Comparator.comparingInt(String::length)
                                        .reversed()
                                        .thenComparing(Comparator.naturalOrder()))
                        .map(Pattern::quote)
                        .collect(Collectors.joining("|"));
        return Pattern.compile("(?<![A-Za-z0-9_])(?:" + alternatives + ")(?![A-Za-z0-9_])")
                .matcher(content)
                .replaceAll(Matcher.quoteReplacement(REDACTED));
    }

    /**
     * 줄 단위로 비밀 항목의 값을 가린다. 줄 수와 CRLF는 유지한다.
     *
     * <ul>
     *   <li>YAML 블록 스칼라: 지시자를 남기고 이어지는 더 깊은 줄을 모두 가린다
     *   <li>YAML 흐름 매핑({@code {password: x}}): 안쪽 항목도 검사한다
     *   <li>.properties 줄 이음({@code \}로 끝남): 이어지는 줄까지 가린다
     * </ul>
     */
    private static String redactConfigValues(String content, boolean yaml) {
        String[] lines = content.split("\n", -1);
        // 가리는 중인 블록 스칼라 키의 들여쓰기. 블록 밖이면 -1
        int blockIndent = -1;
        // 비밀 값이 '\'로 다음 줄에 이어지는 중 (.properties)
        boolean continued = false;
        for (int i = 0; i < lines.length; i++) {
            boolean crlf = lines[i].endsWith("\r");
            String line = crlf ? lines[i].substring(0, lines[i].length() - 1) : lines[i];
            String eol = crlf ? "\r" : "";
            if (continued) {
                continued = endsWithContinuation(line);
                lines[i] = line.substring(0, indentOf(line)) + REDACTED + eol;
                continue;
            }
            if (blockIndent >= 0) {
                if (line.isBlank()) {
                    continue;
                }
                int indent = indentOf(line);
                if (indent > blockIndent) {
                    lines[i] = line.substring(0, indent) + REDACTED + eol;
                    continue;
                }
                blockIndent = -1;
            }
            if (yaml && line.indexOf('{') >= 0) {
                line = redactFlowEntries(line);
            }
            Matcher m = (yaml ? CONFIG_ENTRY : PROPERTIES_ENTRY).matcher(line);
            if (m.matches() && isSecretKey(m.group(2))) {
                if (yaml && YAML_BLOCK_SCALAR.matcher(m.group(3)).matches()) {
                    blockIndent = m.start(2);
                } else {
                    continued = !yaml && endsWithContinuation(m.group(3));
                    line = m.group(1) + redactValue(m.group(3));
                }
            }
            lines[i] = line + eol;
        }
        return String.join("\n", lines);
    }

    private static String redactFlowEntries(String line) {
        return YAML_FLOW_ENTRY
                .matcher(line)
                .replaceAll(
                        m ->
                                Matcher.quoteReplacement(
                                        isSecretKey(m.group(2))
                                                ? m.group(1) + redactValue(m.group(3))
                                                : m.group()));
    }

    /** 끝의 '\'가 홀수 개면 다음 줄로 이어진다 ('\\'는 글자 '\'). */
    private static boolean endsWithContinuation(String line) {
        int backslashes = 0;
        for (int i = line.length() - 1; i >= 0 && line.charAt(i) == '\\'; i--) {
            backslashes++;
        }
        return backslashes % 2 == 1;
    }

    private static int indentOf(String line) {
        int indent = 0;
        while (indent < line.length()
                && (line.charAt(indent) == ' ' || line.charAt(indent) == '\t')) {
            indent++;
        }
        return indent;
    }

    static boolean isSecretKey(String key) {
        return hasSecretKeyword(key) || endsWithKeyWord(key);
    }

    /** 키 이름에 password·secret 등이 들어 있다. 이 키의 값은 길이와 상관없이 본문 전체에서 가린다. */
    static boolean hasSecretKeyword(String key) {
        String lower = unquote(key).toLowerCase(Locale.ROOT);
        return SECRET_KEYWORDS.stream().anyMatch(lower::contains);
    }

    /**
     * 마지막 단어가 key이고 예외 이름이 아니다 (#16). 이 키의 값은 그 줄에서 가리고, 본문 전체 치환은 {@link #MIN_KEY_SUFFIX_TOKEN}자
     * 이상만 한다 ({@code key: id} 때문에 파일 곳곳의 id가 가려지지 않게).
     */
    static boolean endsWithKeyWord(String key) {
        String name = unquote(key);
        String lower = name.toLowerCase(Locale.ROOT);
        String lastName = lower.substring(lower.lastIndexOf('.') + 1).replaceAll("[-_]", "");
        return KEY_SUFFIX.matcher(name).find() && !NON_SECRET_KEY_NAMES.contains(lastName);
    }

    /** 줄 단위 1차 마스킹은 YAML 키를 따옴표째 넘긴다. */
    private static String unquote(String key) {
        return key.replaceAll("^['\"]|['\"]$", "");
    }

    /** 값에서 가려야 할 부분. 비었거나 기본값 없는 환경변수 참조면 null, {@code ${NAME:기본값}}이면 기본값(비면 null). */
    static String secretPartOf(String value) {
        if (value.isBlank() || PLAIN_ENV_REF.matcher(value).matches()) {
            return null;
        }
        Matcher withDefault = ENV_REF_WITH_DEFAULT.matcher(value);
        if (withDefault.matches()) {
            return withDefault.group(2).isEmpty() ? null : withDefault.group(2);
        }
        return value;
    }

    private static String redactValue(String value) {
        if (value.isBlank() || PLAIN_ENV_REF.matcher(value).matches()) {
            return value;
        }
        Matcher withDefault = ENV_REF_WITH_DEFAULT.matcher(value);
        if (withDefault.matches()) {
            return withDefault.group(2).isEmpty()
                    ? value
                    : withDefault.group(1) + REDACTED + withDefault.group(3);
        }
        return REDACTED;
    }
}
