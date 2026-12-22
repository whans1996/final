package com.vibenote.analysis.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * 키 패턴 마스킹 (F-05a 5.2절, AC6). 테스트용 키는 형식만 맞춘 가짜 값이고, 하네스 키 가드(guard-files)에 걸리지 않게 문자열을 이어 붙여 만든다.
 */
class SecretRedactorTest {

    /**
     * 선형 시간 테스트의 제한. 평소 0.1~0.3초라 느린 PC·부하(전체 검증이 평소의 4배 넘게 걸림)에서도 넘지 않게 넉넉히 잡는다 (#278). 잡으려는
     * 회귀(ReDoS·위치 변환 2차 시간)는 아래 입력 크기에서 이 제한을 훨씬 넘는다.
     */
    private static final Duration LINEAR_LIMIT = Duration.ofSeconds(10);

    /** 짧은 값 개수. 2차 시간이면 처리량이 개수의 제곱으로 늘어 LINEAR_LIMIT을 넘도록 키웠다 (#278, 4만 → 12만). */
    private static final int MANY = 120_000;

    private static final String GOOGLE = "AIza" + "a".repeat(35);
    private static final String OPENAI = "sk-" + "b".repeat(24);
    private static final String GHP = "ghp_" + "c".repeat(36);
    private static final String GHO = "gho_" + "C".repeat(36);
    private static final String GITHUB_PAT = "github_pat_" + "d".repeat(30);
    private static final String AWS = "AKIA" + "E".repeat(16);
    private static final String PEM_BEGIN = "-----BEGIN " + "RSA PRIVATE KEY-----";
    private static final String PEM_END = "-----END " + "RSA PRIVATE KEY-----";

    @Test
    void AC6_코드_안의_키_패턴을_가린다() {
        String code =
                String.join(
                        "\n",
                        "class Keys {",
                        "  String g = \"" + GOOGLE + "\";",
                        "  String o = \"" + OPENAI + "\";",
                        "  String h = \"" + GHP + "\";",
                        "  String h2 = \"" + GHO + "\";",
                        "  String p = \"" + GITHUB_PAT + "\";",
                        "  String a = \"" + AWS + "\";",
                        "}");

        String redacted = SecretRedactor.redact("src/Keys.java", code);

        assertThat(redacted)
                .doesNotContain(GOOGLE, OPENAI, GHP, GHO, GITHUB_PAT, AWS)
                .isEqualTo(
                        String.join(
                                "\n",
                                "class Keys {",
                                "  String g = \"[REDACTED]\";",
                                "  String o = \"[REDACTED]\";",
                                "  String h = \"[REDACTED]\";",
                                "  String h2 = \"[REDACTED]\";",
                                "  String p = \"[REDACTED]\";",
                                "  String a = \"[REDACTED]\";",
                                "}"));
    }

    @Test
    void AC6_개인키_블록을_통째로_가린다() {
        String pem =
                String.join(
                        "\n",
                        "const key = `",
                        PEM_BEGIN,
                        "MIIEowIBAAKCAQEAsecretsecret",
                        "abcdefg==",
                        PEM_END,
                        "`;",
                        "export default key;");

        String redacted = SecretRedactor.redact("src/key.js", pem);

        assertThat(redacted)
                .isEqualTo(
                        String.join(
                                "\n", "const key = `", "[REDACTED]", "`;", "export default key;"));
    }

    @Test
    void AC6_닫는_줄이_없는_개인키는_끝까지_가린다() {
        String redacted = SecretRedactor.redact("a.js", "x\n" + PEM_BEGIN + "\nMIIEsecret\nmore");

        assertThat(redacted).isEqualTo("x\n[REDACTED]");
    }

    @Test
    void AC6_짧거나_다른_단어의_일부인_문자열은_그대로_둔다() {
        String code = "const sk = 'sk-short'; const css = 'task-list-item-container-wrapper';";

        assertThat(SecretRedactor.redact("a.js", code)).isEqualTo(code);
    }

    @Test
    void AC6_yml_설정의_비밀_항목_값을_가린다() {
        String yml =
                String.join(
                        "\n",
                        "spring:",
                        "  datasource:",
                        "    url: jdbc:mysql://localhost/db",
                        "    password: hunter2",
                        "app:",
                        "  jwt:",
                        "    secret: abc",
                        "  api-key: xyz",
                        "  apiKey: \"quoted\"",
                        "  github_token: t0k",
                        "  client-credential: cred",
                        "  db-password: ${DB_PASSWORD}",
                        "  other-secret: ${OTHER:default}",
                        "  empty-secret:",
                        "  name: vibenote");

        String redacted = SecretRedactor.redact("src/main/resources/application.yml", yml);

        assertThat(redacted)
                .doesNotContain("hunter2", "abc", "xyz", "quoted", "t0k", "cred\n")
                .isEqualTo(
                        String.join(
                                "\n",
                                "spring:",
                                "  datasource:",
                                "    url: jdbc:mysql://localhost/db",
                                "    password: [REDACTED]",
                                "app:",
                                "  jwt:",
                                "    secret: [REDACTED]",
                                "  api-key: [REDACTED]",
                                "  apiKey: [REDACTED]",
                                "  github_token: [REDACTED]",
                                "  client-credential: [REDACTED]",
                                "  db-password: ${DB_PASSWORD}",
                                "  other-secret: ${OTHER:[REDACTED]}",
                                "  empty-secret:",
                                "  name: vibenote"));
    }

    @Test
    void AC6_properties_설정의_비밀_항목_값을_가린다() {
        String props =
                String.join(
                        "\n",
                        "jwt.secret=abc",
                        "spring.datasource.password = hunter2",
                        "api_key: xyz",
                        "db.password=${DB_PASSWORD}",
                        "server.port=8080");

        String redacted = SecretRedactor.redact("application.properties", props);

        assertThat(redacted)
                .isEqualTo(
                        String.join(
                                "\n",
                                "jwt.secret=[REDACTED]",
                                "spring.datasource.password = [REDACTED]",
                                "api_key: [REDACTED]",
                                "db.password=${DB_PASSWORD}",
                                "server.port=8080"));
    }

    @Test
    void AC6_환경변수_참조의_기본값은_가린다() {
        String yml =
                String.join(
                        "\n",
                        "password: ${DB_PASSWORD:hunter2}",
                        "jwt.secret: \"${JWT_SECRET:my-real-secret}\"",
                        "api-key: ${API_KEY:}",
                        "token: ${A}${B:leak}",
                        "credential: ${OUTER:${INNER:leak}}");

        String redacted = SecretRedactor.redact("application.yml", yml);

        assertThat(redacted)
                .doesNotContain("hunter2", "my-real-secret", "leak")
                .isEqualTo(
                        String.join(
                                "\n",
                                "password: ${DB_PASSWORD:[REDACTED]}",
                                "jwt.secret: \"${JWT_SECRET:[REDACTED]}\"",
                                "api-key: ${API_KEY:}",
                                "token: [REDACTED]",
                                "credential: [REDACTED]"));
    }

    @Test
    void AC6_yml_블록_스칼라_값은_이어지는_줄까지_가린다() {
        String yml =
                String.join(
                        "\n",
                        "app:",
                        "  jwt-secret: |",
                        "    line-one",
                        "",
                        "    line-two",
                        "  private-token: >-",
                        "    folded",
                        "  name: vibenote",
                        "password: |",
                        "  top",
                        "url: x");

        String redacted = SecretRedactor.redact("application.yaml", yml);

        assertThat(redacted)
                .doesNotContain("line-one", "line-two", "folded", "top")
                .isEqualTo(
                        String.join(
                                "\n",
                                "app:",
                                "  jwt-secret: |",
                                "    [REDACTED]",
                                "",
                                "    [REDACTED]",
                                "  private-token: >-",
                                "    [REDACTED]",
                                "  name: vibenote",
                                "password: |",
                                "  [REDACTED]",
                                "url: x"));
    }

    @Test
    void AC6_yml_흐름_매핑_안의_비밀_항목을_가린다() {
        String yml =
                String.join(
                        "\n",
                        "datasource: {username: app, password: hunter2}",
                        "jwt: {\"secret\": \"a,b\", ttl: 3600, nested: {api-key: xyz}}",
                        "- {token: ${TOKEN:t0k}, name: n}",
                        "env: {db-password: ${DB_PASSWORD}}");

        String redacted = SecretRedactor.redact("application.yml", yml);

        assertThat(redacted)
                .doesNotContain("hunter2", "a,b", "xyz", "t0k")
                .isEqualTo(
                        String.join(
                                "\n",
                                "datasource: {username: app, password: [REDACTED]}",
                                "jwt: {\"secret\": [REDACTED], ttl: 3600, nested: {api-key:"
                                        + " [REDACTED]}}",
                                "- {token: ${TOKEN:[REDACTED]}, name: n}",
                                "env: {db-password: ${DB_PASSWORD}}"));
    }

    @Test
    void AC6_properties_줄_이음으로_이어진_비밀_값을_끝까지_가린다() {
        String props =
                String.join(
                        "\n",
                        "spring.datasource.password=\\",
                        "    hunter2",
                        "jwt.secret=ab\\\\",
                        "server.port=8080");

        String redacted = SecretRedactor.redact("application.properties", props);

        assertThat(redacted)
                .doesNotContain("hunter2", "ab")
                .isEqualTo(
                        String.join(
                                "\n",
                                "spring.datasource.password=[REDACTED]",
                                "    [REDACTED]",
                                "jwt.secret=[REDACTED]",
                                "server.port=8080"));
    }

    @Test
    void AC6_원문에_그대로_없는_비밀_값이_있으면_파일_전체를_가린다() {
        // 이스케이프·줄 이음으로 해석한 값이 원문 글자와 다르면 위치를 찾을 수 없다
        assertThat(
                        SecretRedactor.redact(
                                "application.properties",
                                "spring.datasource.password hun\\u0074er2\nserver.port 8080"))
                .isEqualTo("[REDACTED]");
        assertThat(
                        SecretRedactor.redact(
                                "application.yml", "secret:\n  key: \"hun\\x74er2\"\nname: x"))
                .isEqualTo("[REDACTED]");
        assertThat(
                        SecretRedactor.redact(
                                "application.properties", "password=hun\\\n    ter2\nport=1"))
                .isEqualTo("[REDACTED]");
    }

    @Test
    void AC6_properties_공백_구분_항목도_줄_단위로_가린다() {
        // 파서가 읽지 못하는 파일(잘못된 유니코드 이스케이프)이라도 1차에서 가린다
        String props = "spring.datasource.password hunter2\nbad=\\uZZZZ";

        assertThat(SecretRedactor.redact("application.properties", props))
                .isEqualTo("spring.datasource.password [REDACTED]\nbad=\\uZZZZ");
    }

    @Test
    void AC6_yml_다음_줄에_오는_값과_비밀_키_아래_하위_값을_가린다() {
        String yml =
                String.join(
                        "\n",
                        "password:",
                        "  hunter2",
                        "jwt-secret:",
                        "  key: s3cr3t-value",
                        "  ttl: 3600",
                        "token-enabled: true",
                        "flag: true",
                        "ttl: 3600",
                        "url: jdbc:mysql://localhost/app");

        String redacted = SecretRedactor.redact("application.yml", yml);

        assertThat(redacted)
                .doesNotContain("hunter2", "s3cr3t-value")
                .isEqualTo(
                        String.join(
                                "\n",
                                "password:",
                                "  [REDACTED]",
                                "jwt-secret:",
                                "  key: [REDACTED]",
                                "  ttl: 3600",
                                "token-enabled: [REDACTED]",
                                "flag: true",
                                "ttl: 3600",
                                "url: jdbc:mysql://localhost/app"));
    }

    @Test
    void AC6_properties_공백으로_구분한_비밀_항목을_가린다() {
        String props = "spring.datasource.password hunter2\nserver.port 8080\napp.name hunter";

        assertThat(SecretRedactor.redact("application.properties", props))
                .isEqualTo(
                        "spring.datasource.password [REDACTED]\nserver.port 8080\napp.name hunter");
    }

    @Test
    void AC6_순환하는_yml_별칭도_끝난다() {
        String yml = "secret: &a\n  - leaked\n  - *a\nname: x";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .doesNotContain("leaked")
                .isEqualTo("secret: [REDACTED]\n  - [REDACTED]\n  - *a\nname: x");
    }

    @Test
    void AC6_비밀_키_밖에서_정의한_yml_별칭을_비밀_키_아래에서_쓰면_가린다() {
        String yml = "defaults: &creds\n  value: hunter2\nsecret: *creds\n";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .doesNotContain("hunter2")
                .isEqualTo("defaults: &creds\n  value: [REDACTED]\nsecret: [REDACTED]\n");
    }

    @Test
    void AC6_비밀_토큰이_상한을_넘으면_파일_전체를_가린다() {
        String yml =
                "password: |\n  "
                        + String.join(
                                " ",
                                IntStream.rangeClosed(0, SecretRedactor.MAX_SECRET_TOKENS)
                                        .mapToObj(i -> "w" + i)
                                        .toList());

        assertThat(SecretRedactor.redact("application.yml", yml)).isEqualTo("[REDACTED]");
    }

    @Test
    void AC6_해석할_수_없는_yml도_줄_단위로_가린다() {
        String yml = "password: hunter2\n  bad: [\n";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo("password: [REDACTED]\n  bad: [\n");
    }

    @Test
    void AC6_CRLF_줄바꿈을_유지한다() {
        String yml = "password: hunter2\r\nsecret: |\r\n  abc\r\nname: x\r\n";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo("password: [REDACTED]\r\nsecret: |\r\n  [REDACTED]\r\nname: x\r\n");
    }

    @Test
    void AC6_구분자_없는_긴_줄도_선형_시간에_처리한다() {
        String line = "token".repeat(200_000);

        String redacted =
                assertTimeoutPreemptively(
                        LINEAR_LIMIT,
                        () -> SecretRedactor.redact("application.yml", line + "\npassword: x"));

        assertThat(redacted).isEqualTo(line + "\npassword: [REDACTED]");

        String flow = "a: {password: " + "${\"".repeat(200_000);
        assertTimeoutPreemptively(
                LINEAR_LIMIT, () -> SecretRedactor.redact("application.yml", flow));
    }

    @Test
    void 이슈16_key로_끝나는_설정_키의_값을_가린다() {
        String yml =
                String.join(
                        "\n",
                        "jwt:",
                        "  key: k1-value",
                        "  private-key: k2-value",
                        "aws:",
                        "  access_key: k3-value",
                        "  signingKey: k4-value",
                        "  privatekey: k5-value",
                        "  accesskey: k6-value",
                        "azure:",
                        "  primary-key: k7-value");
        String properties =
                String.join(
                        "\n",
                        "cloud.aws.access-key=p1-value",
                        "encryption.key=p2-value",
                        "MASTER_KEY=p3-value");

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo(
                        String.join(
                                "\n",
                                "jwt:",
                                "  key: [REDACTED]",
                                "  private-key: [REDACTED]",
                                "aws:",
                                "  access_key: [REDACTED]",
                                "  signingKey: [REDACTED]",
                                "  privatekey: [REDACTED]",
                                "  accesskey: [REDACTED]",
                                "azure:",
                                "  primary-key: [REDACTED]"));
        assertThat(SecretRedactor.redact("application.properties", properties))
                .isEqualTo(
                        String.join(
                                "\n",
                                "cloud.aws.access-key=[REDACTED]",
                                "encryption.key=[REDACTED]",
                                "MASTER_KEY=[REDACTED]"));
    }

    @Test
    void 이슈16_대문자_약어_뒤의_Key도_가린다() {
        String yml = "JWTKey: a1-value\nhmac:\n  HMACKey: a2-value";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo("JWTKey: [REDACTED]\nhmac:\n  HMACKey: [REDACTED]");
    }

    @Test
    void 이슈16_key_규칙으로만_비밀인_짧은_값은_그_줄만_가린다() {
        String yml =
                String.join(
                        "\n",
                        "sort:",
                        "  key: id",
                        "id: 5",
                        "user-id: 3",
                        "# id comment",
                        "selector:",
                        "  - key: app",
                        "labels:",
                        "  app: web");

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo(
                        String.join(
                                "\n",
                                "sort:",
                                "  key: [REDACTED]",
                                "id: 5",
                                "user-id: 3",
                                "# id comment",
                                "selector:",
                                "  - key: [REDACTED]",
                                "labels:",
                                "  app: web"));
    }

    @Test
    void 이슈16_다음_줄_값과_하위_매핑의_짧은_값도_원래_자리에서_가린다() {
        String yml =
                String.join(
                        "\n",
                        "private-key:",
                        "  abc1234",
                        "jwt:",
                        "  key:",
                        "    value: abc1234",
                        "    list:",
                        "      - \"s1 s2\"",
                        "signingKey:",
                        "  ${SIGNING:dflt}",
                        "other: abc1234");

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo(
                        String.join(
                                "\n",
                                "private-key:",
                                "  [REDACTED]",
                                "jwt:",
                                "  key:",
                                "    value: [REDACTED]",
                                "    list:",
                                "      - [REDACTED] [REDACTED]",
                                "signingKey:",
                                "  [REDACTED]",
                                "other: abc1234"));
    }

    @Test
    void 이슈16_properties_이스케이프나_줄_이음_키의_짧은_값이_남으면_파일_전체를_가린다() {
        assertThat(SecretRedactor.redact("application.properties", "private\\u002dkey=abc1234"))
                .isEqualTo("[REDACTED]");
        // 줄 이음: 1차가 다음 줄을 가리든 파일 전체를 가리든 값은 남지 않는다
        assertThat(SecretRedactor.redact("application.properties", "private\\\n  -key=abc1234"))
                .doesNotContain("abc1234");
        assertThat(
                        SecretRedactor.redact(
                                "application.properties", "priv\\\n  ate-k\\\n  ey=abc1234"))
                .doesNotContain("abc1234");
    }

    @Test
    void 이슈16_BMP_밖_문자가_앞에_있어도_짧은_값의_자리를_맞춘다() {
        String yml = "emoji: 😀😀\nprivate-key:\n  abc1234\nother: abc1234";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo("emoji: 😀😀\nprivate-key:\n  [REDACTED]\nother: abc1234");
    }

    @Test
    void 이슈16_짧은_값이_아주_많아도_선형_시간에_모두_가린다() {
        String yml =
                "key:\n"
                        + IntStream.range(0, MANY)
                                .mapToObj(i -> "  - abc")
                                .collect(Collectors.joining("\n"));

        String redacted =
                assertTimeoutPreemptively(
                        LINEAR_LIMIT, () -> SecretRedactor.redact("application.yml", yml));

        assertThat(redacted).doesNotContain("abc").startsWith("key:\n  - [REDACTED]\n");
    }

    @Test
    void 이슈16_이스케이프가_앞에_붙은_짧은_값도_가린다() {
        String yml = "key:\n  value: \"\\tabc1234\"";

        assertThat(SecretRedactor.redact("application.yml", yml)).doesNotContain("abc1234");
    }

    @Test
    void 이슈16_짧은_값과_긴_비밀이_한_값에_있어도_긴_비밀이_쪼개져_새지_않는다() {
        String yml = "key:\n  value: \"abc abc-defghijk\"\nother: abc-defghijk";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .doesNotContain("defghijk")
                .contains("other: [REDACTED]");
    }

    @Test
    void 이슈16_값_하나에_짧은_토큰이_아주_많아도_선형_시간에_모두_가린다() {
        String yml =
                "key:\n  value: \""
                        + IntStream.range(0, MANY)
                                .mapToObj(i -> String.format("t%06d", i))
                                .collect(Collectors.joining(" "))
                        + "\"";

        String redacted =
                assertTimeoutPreemptively(
                        LINEAR_LIMIT, () -> SecretRedactor.redact("application.yml", yml));

        assertThat(redacted).doesNotContain("t000000", "t119999");
    }

    @Test
    void 이슈16_목록이나_매핑을_키로_쓴_yml도_안의_이름으로_비밀을_판정한다() {
        String yml =
                String.join(
                        "\n",
                        "? [password]",
                        ": hunter2",
                        "? {private-key: a}",
                        ": abc1234",
                        "? [cache-key]",
                        ": users",
                        "name: x");

        assertThat(SecretRedactor.redact("application.yml", yml))
                .doesNotContain("hunter2", "abc1234")
                .contains(": users", "name: x");
    }

    @Test
    void 이슈16_비밀_키_아래_yml_set의_원소를_가린다() {
        String yml = "secret: !!set\n  ? hunter2\nprivate-key: !!set\n  ? abc1234\nname: x";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .doesNotContain("hunter2", "abc1234")
                .contains("name: x");
    }

    @Test
    void 이슈16_key_규칙으로_비밀인_8자_이상_값은_본문_전체에서_가린다() {
        String yml =
                String.join(
                        "\n",
                        "\"private-key\": \"long-key-1\"",
                        "jwt:",
                        "  key:",
                        "    value: long-key-2",
                        "copy: long-key-1 long-key-2");

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo(
                        String.join(
                                "\n",
                                "\"private-key\": [REDACTED]",
                                "jwt:",
                                "  key:",
                                "    value: [REDACTED]",
                                "copy: [REDACTED] [REDACTED]"));
    }

    @Test
    void 이슈16_비밀_키워드의_짧은_값은_지금처럼_본문_전체에서_가린다() {
        String yml = "password: pw1\nurl: db?user=pw1";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo("password: [REDACTED]\nurl: db?user=[REDACTED]");
    }

    @Test
    void 이슈16_예외_이름_아래_하위_매핑은_가리지_않는다() {
        String yml = "cache-key:\n  value: plain-value-1\nother: plain-value-1";

        assertThat(SecretRedactor.redact("application.yml", yml)).isEqualTo(yml);
    }

    @Test
    void 이슈16_properties_공백_구분_key_항목을_가린다() {
        String properties = "private-key long-key-3\ncopy=long-key-3";

        assertThat(SecretRedactor.redact("application.properties", properties))
                .isEqualTo("private-key [REDACTED]\ncopy=[REDACTED]");
    }

    @Test
    void 이슈16_해석할_수_없는_yml에서도_따옴표_키의_key_규칙을_적용한다() {
        String yml = "\"private-key\": q1-value\n'key': q2-value\nbroken: [unclosed";

        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo("\"private-key\": [REDACTED]\n'key': [REDACTED]\nbroken: [unclosed");
    }

    @Test
    void 이슈16_비밀이_아닌_key_설정과_key로_끝나는_일반_단어는_그대로_둔다() {
        String yml =
                String.join(
                        "\n",
                        "cache:",
                        "  cache-key: users",
                        "  key-prefix: app",
                        "  keys: a",
                        "rabbit:",
                        "  routing-key: orders",
                        "  partitionKey: id",
                        "  sort_key: created",
                        "db:",
                        "  foreign-key: user_id",
                        "ssh:",
                        "  public-key: ssh-ed25519 AAAA",
                        "zoo:",
                        "  monkey: george",
                        "  hockey: puck");
        String properties = "spring.cache.redis.key-prefix=app\nkafka.routing.key.cache-key=x";

        assertThat(SecretRedactor.redact("application.yml", yml)).isEqualTo(yml);
        assertThat(SecretRedactor.redact("application.properties", properties))
                .isEqualTo(properties);
    }

    // ---- #456 설정 파일 밖 대입·URL 계정 정보·추가 키 형식 ----

    @Test
    void 이슈456_AC1_코드_파일에서_비밀_키워드_식별자에_대입한_문자열을_가린다() {
        String java =
                "String password = \"hunter2\";\n"
                        + "private static final String API_KEY = \"abc123XYZ\";";
        String js =
                "const apiKey = 'k-12345678';\n"
                        + "export default { clientSecret: \"s3cr3t!\", token: `t0k3n` }";
        String vue = "<script>\nconst DB_PASSWORD = \"pa55\"\n</script>";
        String xml =
                "<property name=\"password\" value=\"dbpass\"/>\n"
                        + "<property name=\"url\" value=\"jdbc:h2:mem\"/>\n"
                        + "<secretKey>xyz987</secretKey>";

        assertThat(SecretRedactor.redact("src/A.java", java))
                .isEqualTo(
                        "String password = \"[REDACTED]\";\n"
                                + "private static final String API_KEY = \"[REDACTED]\";");
        assertThat(SecretRedactor.redact("src/a.js", js))
                .doesNotContain("k-12345678", "s3cr3t!", "t0k3n")
                .contains("const apiKey = '[REDACTED]'", "clientSecret: \"[REDACTED]\"");
        assertThat(SecretRedactor.redact("src/A.vue", vue))
                .isEqualTo("<script>\nconst DB_PASSWORD = \"[REDACTED]\"\n</script>");
        assertThat(SecretRedactor.redact("config/beans.xml", xml))
                .isEqualTo(
                        "<property name=\"password\" value=\"[REDACTED]\"/>\n"
                                + "<property name=\"url\" value=\"jdbc:h2:mem\"/>\n"
                                + "<secretKey>[REDACTED]</secretKey>");
    }

    @Test
    void 이슈456_AC1_타입을_적은_선언도_가린다_TS_Kotlin_Python() {
        assertThat(SecretRedactor.redact("src/a.ts", "const apiKey: string = 'abc123';"))
                .isEqualTo("const apiKey: string = '[REDACTED]';");
        assertThat(
                        SecretRedactor.redact(
                                "src/A.vue",
                                "<script setup lang=\"ts\">\n"
                                        + "let token: string | null = \"t0k3n\"\n"
                                        + "</script>"))
                .isEqualTo(
                        "<script setup lang=\"ts\">\n"
                                + "let token: string | null = \"[REDACTED]\"\n"
                                + "</script>");
        assertThat(SecretRedactor.redact("src/A.kt", "val password: String = \"pw1234\""))
                .isEqualTo("val password: String = \"[REDACTED]\"");
        assertThat(SecretRedactor.redact("app/settings.py", "API_KEY: str = \"k-999\""))
                .isEqualTo("API_KEY: str = \"[REDACTED]\"");
        assertThat(SecretRedactor.redact("src/a.js", "{ password: \"x1\" }"))
                .isEqualTo("{ password: \"[REDACTED]\" }");
    }

    @Test
    void 이슈456_환경변수_참조와_템플릿_자리표시는_그대로_둔다() {
        String text =
                String.join(
                        "\n",
                        "url = \"mysql://${DB_USER}:${DB_PASSWORD}@h/db?password=${DB_PASSWORD}\"",
                        "<property name=\"password\" value=\"${db.password}\"/>",
                        "const password = '${PW}';",
                        "fetch(`/reset?token=${token}`)",
                        "<secretKey>#{env.key}</secretKey>");

        assertThat(SecretRedactor.redact("src/a.vue", text)).isEqualTo(text);
        String yml = "spring:\n  datasource:\n    url: mysql://u:${DB_PASSWORD}@h/x\n";
        assertThat(SecretRedactor.redact("application.yml", yml)).isEqualTo(yml);
    }

    @Test
    void 이슈456_쿼리에_at이_든_URL은_계정_정보로_보지_않는다() {
        String text = "http://localhost:5173?email=a@b.com";

        assertThat(SecretRedactor.redact("src/a.js", text)).isEqualTo(text);
    }

    @Test
    void 이슈456_가려지는_오탐_예시_안전한_쪽() {
        // 영어 한 단어 값은 비밀과 구분할 수 없어 가린다 (화면 문구가 한 단어면 가려진다)
        assertThat(SecretRedactor.redact("src/en.json", "{\"password\": \"Password\"}"))
                .isEqualTo("{\"password\": \"[REDACTED]\"}");
        // 마지막 단어가 key이고 앞 단어가 api·secret 등이 아니면 남긴다
        assertThat(SecretRedactor.redact("src/a.js", "const TOKEN_KEY = 'vibenote.token'"))
                .isEqualTo("const TOKEN_KEY = 'vibenote.token'");
    }

    @Test
    void 이슈456_AC2_URL_계정_정보와_password_쿼리_값을_가린다() {
        String text =
                "url = \"jdbc:mysql://localhost:3306/db?user=root&password=rootpw&useSSL=false\"\n"
                        + "REDIS=redis://admin:redispw@cache:6379/0\n"
                        + "see https://example.com/docs?page=2";

        assertThat(SecretRedactor.redact("src/Db.java", text))
                .isEqualTo(
                        "url ="
                            + " \"jdbc:mysql://localhost:3306/db?user=root&password=[REDACTED]&useSSL=false\"\n"
                            + "REDIS=redis://admin:[REDACTED]@cache:6379/0\n"
                            + "see https://example.com/docs?page=2");
        String yml = "spring:\n  datasource:\n    url: mongodb://u:mongopw@db/x\n";
        assertThat(SecretRedactor.redact("application.yml", yml))
                .isEqualTo("spring:\n  datasource:\n    url: mongodb://u:[REDACTED]@db/x\n");
    }

    @Test
    void 이슈456_AC3_추가_키_형식_8종을_가린다() {
        String stripe = "sk_" + "live_" + "a".repeat(24);
        String restricted = "rk_" + "test_" + "b".repeat(24);
        String slack = "xox" + "b-" + "1234567890-abcdefABCDEF";
        String jwt =
                "eyJ" + "hbGciOiJIUzI1NiJ9" + ".eyJ" + "zdWIiOiIxMjM0In0" + "." + "c".repeat(20);
        String awsTemp = "ASIA" + "F".repeat(16);
        String googleOauth = "GOCSPX-" + "d".repeat(28);
        String gitlab = "glpat-" + "e".repeat(20);
        String npm = "npm_" + "f".repeat(36);
        String sendgrid = "SG." + "g".repeat(22) + "." + "h".repeat(43);
        String code =
                String.join(
                        "\n",
                        "a(" + stripe + ")",
                        "b(" + restricted + ")",
                        "c(" + slack + ")",
                        "d(" + jwt + ")",
                        "e(" + awsTemp + ")",
                        "f(" + googleOauth + ")",
                        "g(" + gitlab + ")",
                        "h(" + npm + ")",
                        "i(" + sendgrid + ")");

        assertThat(SecretRedactor.redact("src/keys.ts", code))
                .isEqualTo(
                        String.join(
                                "\n",
                                "a([REDACTED])",
                                "b([REDACTED])",
                                "c([REDACTED])",
                                "d([REDACTED])",
                                "e([REDACTED])",
                                "f([REDACTED])",
                                "g([REDACTED])",
                                "h([REDACTED])",
                                "i([REDACTED])"));
    }

    @Test
    void 이슈456_AC4_키가_아닌_문자열과_문구는_그대로_둔다() {
        String code =
                String.join(
                        "\n",
                        "const id = 'task-list-" + "x".repeat(24) + "';",
                        "const tokenType = 'Bearer';",
                        "label: { password: '비밀번호', token: 'Enter your token' }",
                        "String passwordHint = \"\";",
                        "if (password == \"\") return;",
                        "const secretPath = process.env.SECRET_PATH;",
                        "<input name=\"password\" type=\"password\">",
                        "see http://example.com/a?b=c");

        assertThat(SecretRedactor.redact("src/a.vue", code)).isEqualTo(code);
    }

    @Test
    void 이슈456_대입_규칙은_긴_줄에서도_선형_시간에_끝난다() {
        String longLine = "password = \"" + "a".repeat(200_000) + "\n" + "token=".repeat(50_000);

        assertTimeoutPreemptively(
                LINEAR_LIMIT, () -> SecretRedactor.redact("src/A.java", longLine));
    }

    @Test
    void 이슈456_XML_URL_규칙도_긴_줄에서_선형_시간에_끝난다() {
        String xml =
                "<property name=\"password\" " + "a".repeat(200_000) + "\n" + "<a>".repeat(50_000);
        String url =
                "x://"
                        + "u".repeat(100_000)
                        + ":"
                        + "p".repeat(100_000)
                        + "\n"
                        + "?token=".repeat(50_000);

        assertTimeoutPreemptively(
                LINEAR_LIMIT,
                () -> {
                    SecretRedactor.redact("a.xml", xml);
                    SecretRedactor.redact("a.js", url);
                });
    }

    @Test
    void 이슈456_값_안에_다른_종류_따옴표가_있어도_연_따옴표까지_가린다() {
        // PR #469 Codex P1: 값에서 세 따옴표를 모두 빼면 닫는 따옴표에 닿지 못해 그대로 남았다
        assertThat(SecretRedactor.redact("src/A.java", "String password = \"abc'def123\";"))
                .isEqualTo("String password = \"[REDACTED]\";");
        assertThat(SecretRedactor.redact("src/a.js", "const token = 'abc\u0060def123';"))
                .isEqualTo("const token = '[REDACTED]';");
        assertThat(
                        SecretRedactor.redact(
                                "config/beans.xml",
                                "<property name=\"password\" value=\"abc'def123\"/>"))
                .isEqualTo("<property name=\"password\" value=\"[REDACTED]\"/>");
        // 이어 붙인 문자열도 모두 값이다 (뒷부분이 새지 않게)
        assertThat(SecretRedactor.redact("src/a.js", "const apiKey = \"abc\" + \"def\";"))
                .isEqualTo("const apiKey = \"[REDACTED]\" + \"[REDACTED]\";");
    }

    @Test
    void 이슈456_이스케이프된_따옴표는_값의_일부로_보고_끝까지_가린다() {
        // PR #469 Codex 2차 P1
        assertThat(SecretRedactor.redact("src/A.java", "String password = \"abc\\\"def123\";"))
                .isEqualTo("String password = \"[REDACTED]\";");
        assertThat(SecretRedactor.redact("src/a.js", "const token = 'abc\\'def123';"))
                .isEqualTo("const token = '[REDACTED]';");
        // 값 끝의 역슬래시 두 개는 닫는 따옴표를 이스케이프하지 않는다
        assertThat(SecretRedactor.redact("src/a.js", "const apiKey = \"abc\\\\\"; f(\"x\");"))
                .isEqualTo("const apiKey = \"[REDACTED]\"; f(\"x\");");
    }

    @Test
    void 이슈456_하이픈_점으로_이은_키_이름도_단어로_나눠_본다() {
        // PR #469 Codex 2차 P1: 'api-key'의 마지막 key만 보면 앞 단어 api가 빠져 비밀로 보지 않았다
        assertThat(
                        SecretRedactor.redact(
                                "src/a.js", "const config = { 'api-key': 'realSecret123456' };"))
                .isEqualTo("const config = { 'api-key': '[REDACTED]' };");
        assertThat(
                        SecretRedactor.redact(
                                "src/a.js",
                                "const config = { \"api.key\": \"realSecret123456\" };"))
                .isEqualTo("const config = { \"api.key\": \"[REDACTED]\" };");
        assertThat(SecretRedactor.redact("src/a.ts", "this.db.password = 'pa55word';"))
                .isEqualTo("this.db.password = '[REDACTED]';");
        // 비밀 단어가 아닌 키는 그대로
        assertThat(SecretRedactor.redact("src/a.js", "const c = { 'cache-key': 'todos' };"))
                .isEqualTo("const c = { 'cache-key': 'todos' };");
    }

    @Test
    void 이슈456_연산자_앞뒤_줄바꿈이_있어도_가린다() {
        // PR #469 Codex 3차 P1
        assertThat(SecretRedactor.redact("src/a.js", "const password =\n  'realSecret123456';"))
                .isEqualTo("const password =\n  '[REDACTED]';");
        assertThat(
                        SecretRedactor.redact(
                                "src/a.js",
                                "const c = {\n  apiKey:\n    \"realSecret123456\",\n};"))
                .isEqualTo("const c = {\n  apiKey:\n    \"[REDACTED]\",\n};");
        assertThat(SecretRedactor.redact("src/A.kt", "val token: String =\r\n    \"t0k3nValue\""))
                .isEqualTo("val token: String =\r\n    \"[REDACTED]\"");
    }

    @Test
    void 이슈456_XML은_속성_순서와_name_key_속성에_상관없이_가린다() {
        // PR #469 Codex 3차 P1: value가 name보다 앞이면 그대로 남았다
        assertThat(
                        SecretRedactor.redact(
                                "config/beans.xml",
                                "<property value=\"realSecret123456\" name=\"password\"/>"))
                .isEqualTo("<property value=\"[REDACTED]\" name=\"password\"/>");
        // .NET appSettings·여러 줄 태그
        assertThat(
                        SecretRedactor.redact(
                                "web.config",
                                "<add key=\"ApiKey\"\n"
                                        + "     value='realSecret123456' />\n"
                                        + "<add key=\"Theme\" value=\"dark\" />"))
                .isEqualTo(
                        "<add key=\"ApiKey\"\n"
                                + "     value='[REDACTED]' />\n"
                                + "<add key=\"Theme\" value=\"dark\" />");
        // 자리표시·화면 문구는 그대로
        assertThat(
                        SecretRedactor.redact(
                                "config/beans.xml",
                                "<property value=\"${DB_PASSWORD}\" name=\"password\"/>"))
                .isEqualTo("<property value=\"${DB_PASSWORD}\" name=\"password\"/>");
    }

    @Test
    void 이슈456_XML_태그_규칙도_긴_줄에서_선형_시간에_끝난다() {
        String longTag = "<a " + "x=\"1\" ".repeat(20_000) + "name=\"password\" value=\"v\"/>";
        String unclosed = "<a " + "b=\"".repeat(20_000);
        long started = System.nanoTime();
        SecretRedactor.redact("config/a.xml", longTag);
        SecretRedactor.redact("config/b.xml", unclosed);
        assertThat(java.time.Duration.ofNanos(System.nanoTime() - started))
                .isLessThan(java.time.Duration.ofSeconds(2));
    }

    @Test
    void 이슈456_메서드_인자_이어_붙인_문자열_Bearer_SQL_비밀번호도_가린다() {
        // Codex 3차 뒤 자체 점검: 분석 대상(java·js·ts·vue·xml·sql·md)에서 흔한 우회
        assertThat(SecretRedactor.redact("src/A.java", "ds.setPassword(\"realSecret123\");"))
                .isEqualTo("ds.setPassword(\"[REDACTED]\");");
        assertThat(
                        SecretRedactor.redact(
                                "src/A.java",
                                "Client.builder()\n    .apiKey(\"realSecret123\")\n    .build();"))
                .isEqualTo("Client.builder()\n    .apiKey(\"[REDACTED]\")\n    .build();");
        assertThat(SecretRedactor.redact("src/A.java", "String token = \"abc\"\n    + \"def123\";"))
                .isEqualTo("String token = \"[REDACTED]\"\n    + \"[REDACTED]\";");
        assertThat(
                        SecretRedactor.redact(
                                "src/a.js",
                                "headers: { Authorization: 'Bearer abcdef0123456789xyz' }"))
                .isEqualTo("headers: { Authorization: 'Bearer [REDACTED]' }");
        assertThat(
                        SecretRedactor.redact(
                                "db/init.sql",
                                "CREATE USER 'app'@'%' IDENTIFIED BY 'realSecret123';\n"
                                        + "CREATE ROLE web LOGIN PASSWORD 'pa55word';"))
                .isEqualTo(
                        "CREATE USER 'app'@'%' IDENTIFIED BY '[REDACTED]';\n"
                                + "CREATE ROLE web LOGIN PASSWORD '[REDACTED]';");
        // 비밀이 아닌 호출·문장은 그대로
        assertThat(
                        SecretRedactor.redact(
                                "src/A.java",
                                "log.info(\"hello\"); findByEmail(\"a@b.c\"); s = \"a\" + \"b\";"))
                .isEqualTo("log.info(\"hello\"); findByEmail(\"a@b.c\"); s = \"a\" + \"b\";");
        assertThat(SecretRedactor.redact("README.md", "Bearer authentication uses tokens."))
                .isEqualTo("Bearer authentication uses tokens.");
    }

    @Test
    void 이슈456_SQL_이스케이프_따옴표와_빈_문자열이_낀_연결식도_끝까지_가린다() {
        // PR #469 Codex 4차 P1
        assertThat(
                        SecretRedactor.redact(
                                "db/init.sql",
                                "CREATE USER 'app'@'%' IDENTIFIED BY 'abc''def123';"))
                .isEqualTo("CREATE USER 'app'@'%' IDENTIFIED BY '[REDACTED]';");
        assertThat(SecretRedactor.redact("db/init.sql", "ALTER ROLE web PASSWORD 'a\\'b123';"))
                .isEqualTo("ALTER ROLE web PASSWORD '[REDACTED]';");
        assertThat(
                        SecretRedactor.redact(
                                "src/a.js", "const password = \"\" + \"realSecret123456\";"))
                .isEqualTo("const password = \"\" + \"[REDACTED]\";");
        assertThat(SecretRedactor.redact("src/a.js", "const password = 'abc' + '' + 'def123';"))
                .isEqualTo("const password = '[REDACTED]' + '' + '[REDACTED]';");
        // 빈 값만이면 그대로
        assertThat(SecretRedactor.redact("src/a.js", "let password = '';"))
                .isEqualTo("let password = '';");
    }

    @Test
    void 이슈456_XML_요소_속성_줄바꿈_CDATA_key_속성과_Gradle_괄호_없는_호출_Basic_토큰도_가린다() {
        // Codex 4차 뒤 자체 점검: 남은 재리뷰가 한 번이라 같은 종류를 한꺼번에 막는다
        String xml =
                "<password>\n  s3cretValue\n</password>\n"
                        + "<secretKey type=\"text\">abc123xyz</secretKey>\n"
                        + "<password><![CDATA[s3cret]]></password>\n"
                        + "<entry key=\"password\">pa55word</entry>\n"
                        + "<property name=\"password\" value=\"a>b123\"/>\n"
                        + "<entry key=\"theme\">dark</entry>";
        assertThat(SecretRedactor.redact("config/app.xml", xml))
                .isEqualTo(
                        "<password>\n  [REDACTED]\n</password>\n"
                                + "<secretKey type=\"text\">[REDACTED]</secretKey>\n"
                                + "<password><![CDATA[[REDACTED]]]></password>\n"
                                + "<entry key=\"password\">[REDACTED]</entry>\n"
                                + "<property name=\"password\" value=\"[REDACTED]\"/>\n"
                                + "<entry key=\"theme\">dark</entry>");
        assertThat(
                        SecretRedactor.redact(
                                "build.gradle",
                                "credentials {\n"
                                        + "    username 'deploy'\n"
                                        + "    password 'realSecret123'\n"
                                        + "}"))
                .isEqualTo("credentials {\n    username 'deploy'\n    password '[REDACTED]'\n}");
        assertThat(
                        SecretRedactor.redact(
                                "src/a.js", "headers.Authorization = 'Basic dXNlcjpwYXNz'"))
                .isEqualTo("headers.Authorization = 'Basic [REDACTED]'");
        assertThat(SecretRedactor.redact("README.md", "Basic Authentication and Basic auth"))
                .isEqualTo("Basic Authentication and Basic auth");
    }

    @Test
    void 이슈456_XML_요소_규칙도_긴_입력에서_선형_시간에_끝난다() {
        String many = "<a x='" + "<".repeat(30_000);
        String deep = "<password " + "a=\"b\" ".repeat(10_000);
        long started = System.nanoTime();
        SecretRedactor.redact("config/a.xml", many);
        SecretRedactor.redact("config/b.xml", deep);
        assertThat(java.time.Duration.ofNanos(System.nanoTime() - started))
                .isLessThan(java.time.Duration.ofSeconds(2));
    }

    @Test
    void AS1_AC5_Dockerfile과_배포_구성의_비밀_값을_가린다() {
        String docker =
                SecretRedactor.redact(
                        "Dockerfile",
                        """
                        FROM mysql:8
                        ENV MYSQL_ROOT_PASSWORD=hunter2a MYSQL_DATABASE=board
                        ENV JWT_SECRET hunter2b
                        ARG API_KEY="hunter2c d"
                        ENV DB_PASSWORD=$PW
                        ENV A_PASSWORD=${PW:-hunter2d}
                        RUN mysql -uroot -phunter2e -e "select 1"
                        RUN echo "root:hunter2f" | chpasswd
                        CMD ["redis-server", "--requirepass", "hunter2g"]
                        """);
        assertThat(docker)
                .doesNotContain("hunter2")
                .contains(
                        "FROM mysql:8",
                        "MYSQL_DATABASE=board",
                        "DB_PASSWORD=$PW",
                        "-uroot",
                        "select 1");

        String compose =
                SecretRedactor.redact(
                        "docker-compose.yml",
                        """
                        services:
                          db:
                            image: mysql:8
                            environment:
                              - MYSQL_ROOT_PASSWORD=hunter2a
                            healthcheck:
                              test: ["CMD", "mysqladmin", "ping", "-uroot", "-phunter2b"]
                            command: redis-server --requirepass hunter2c
                        """);
        assertThat(compose).doesNotContain("hunter2").contains("image: mysql:8", "mysqladmin");

        String workflow =
                SecretRedactor.redact(
                        ".github/workflows/ci.yml",
                        """
                        jobs:
                          test:
                            steps:
                              - run: |
                                  export DB_PASSWORD=hunter2a
                                  ./deploy --token hunter2b
                              - env:
                                  TOKEN: ${{ secrets.TOKEN }}
                        """);
        assertThat(workflow).doesNotContain("hunter2").contains("${{ secrets.TOKEN }}");
    }

    @Test
    void AS1_AC5_셸_명령의_비밀이_아닌_값은_그대로_두고_일부러_만든_파일도_금방_끝난다() {
        String safe =
                """
                RUN mkdir -p /app && docker run -p 8080:8080 -u 1000:1000 app
                RUN echo "$TOKEN" | docker login ghcr.io -u bot --password-stdin
                RUN mysql -uroot -p"$MYSQL_ROOT_PASSWORD" --port 3306
                ENV NODE_ENV=production PATH=/a:/b
                RUN tool --token-file /run/secrets/a --token $TOKEN
                """;
        assertThat(SecretRedactor.redact("Dockerfile", safe)).isEqualTo(safe);

        for (String piece :
                List.of(
                        "a=",
                        "PASSWORD=\"",
                        "PASSWORD=",
                        "ENV A_PASSWORD ",
                        "--token \"",
                        "--token ",
                        "login ",
                        "-p'",
                        "echo ",
                        "echo a|",
                        "-u a:",
                        "mysql -p\\",
                        "${",
                        "ENV \\\n")) {
            String text = piece.repeat(500_000 / piece.length());
            assertTimeoutPreemptively(
                    Duration.ofSeconds(10), () -> SecretRedactor.redact("Dockerfile", text), piece);
        }
    }

    @Test
    void AS1_AC5_흔한_배포_구성의_비밀은_어떤_모양이어도_가린다() {
        List<String> docker =
                List.of(
                        "RUN mysqladmin ping -uroot -p7391",
                        "HEALTHCHECK CMD [\"mysqladmin\", \"ping\", \"-uroot\", \"-p7391\"]",
                        "ENV PASSWORD=abc&7391",
                        "ENV PASSWORD=\\\n  7391",
                        "ENV A_PASSWORD=ab\\\n7391",
                        "RUN redis-cli -a 7391 ping",
                        "HEALTHCHECK CMD [\"redis-cli\", \"-a\", \"7391\", \"ping\"]",
                        "RUN curl -H 'X-Api-Key: 7391' https://a.b",
                        "RUN curl -H \"PRIVATE-TOKEN: 7391\" https://a.b",
                        "RUN curl -H \"Authorization: token 7391\" https://a.b",
                        "RUN curl -s -u bot:7391 https://a.b",
                        "RUN aws configure set aws_secret_access_key 7391",
                        "RUN npm config set //registry.npmjs.org/:_authToken 7391",
                        "RUN mongosh -u root -p 7391",
                        "RUN echo \"7391\" \\\n  | passwd --stdin root",
                        "RUN echo '{\"password\": \"7391\"}' > /a",
                        "RUN echo \"machine a login b password 7391\" > ~/.netrc",
                        "RUN git clone https://abcdefghijkl7391@github.com/a/b",
                        "RUN curl -H 'X-Api-Key: a\\\n  7391' https://a.b",
                        "RUN curl -u \"bot:a 7391\" https://a.b",
                        "ENV PASSWORD = 7391",
                        "CMD [\"java\", \"--spring.datasource.password\", \"7391\"]");
        for (String line : docker) {
            assertThat(SecretRedactor.redact("Dockerfile", line + "\nEXPOSE 80"))
                    .as(line)
                    .doesNotContain("7391")
                    .endsWith("EXPOSE 80");
        }
        List<String> yaml =
                List.of(
                        "    environment:\n      - DB_PASS=p)7391]r",
                        "    environment:\n      - DB_PASS=p 7391",
                        "    environment: [DB_PASSWORD=p7391, B=1]",
                        "    environment:\n      DB_PASS: 7391",
                        "    environment:\n      - \"DB_PASS=p\n        7391\"",
                        "    environment:\n      DB_PW: p7391",
                        "    environment:\n      MYSQL_PWD: p7391",
                        "    healthcheck:\n"
                                + "      test:\n"
                                + "        - CMD\n"
                                + "        - mysqladmin\n"
                                + "        - -p7391");
        for (String entry : yaml) {
            assertThat(
                            SecretRedactor.redact(
                                    "compose.yml", "services:\n  db:\n" + entry + "\n  api: {}"))
                    .as(entry)
                    .doesNotContain("7391")
                    .endsWith("  api: {}");
        }
    }

    @Test
    void AS1_AC5_이미지나_서비스_이름과_같은_비밀번호는_그_값만_가린다() {
        String redacted =
                SecretRedactor.redact(
                        "compose.yml",
                        """
                        services:
                          postgres:
                            image: postgres:16
                            environment:
                              POSTGRES_PASSWORD: postgres
                              REDIS_PASSWORD: long-enough-secret
                            command: server long-enough-secret
                        """);
        assertThat(redacted)
                .contains("  postgres:\n", "image: postgres:16", "POSTGRES_PASSWORD: [REDACTED]")
                .doesNotContain("long-enough-secret");
    }

    @Test
    void AS1_AC5_비밀이_아닌_옵션과_이름은_가리지_않는다() {
        String safe =
                """
                RUN apt-get install -y mysql-client && mkdir -p /srv/app
                RUN mvn -pl api package && cp -pr a b && tar -pxzf a.tgz
                RUN docker login ghcr.io && mkdir -p /srv/app
                RUN docker run -u app:app --name mysql -p3306:3306 mysql:8
                ENV BYPASS=true COMPASS=north
                CMD ["llm", "--max-tokens", "100"]
                """;
        assertThat(SecretRedactor.redact("Dockerfile", safe)).isEqualTo(safe);
        assertThat(
                        SecretRedactor.redact(
                                ".github/workflows/a.yml",
                                "permissions:\n  id-token: write\n  contents: write\n"))
                .contains("contents: write");
    }

    @Test
    void AS1_AC5_줄을_이어_쓴_비밀은_끝까지_가리고_줄_번호는_그대로다() {
        List<String> docker =
                List.of(
                        "ENV PASSWORD=\"first\\\n  7391\"",
                        "ENV PASSWORD='first\\\n  7391'",
                        "ENV PASSWORD=first\\\n  7391",
                        "ENV PASSWORD=first\\\n# 주석\n\n  7391",
                        "ENV PASSWORD first\\\n  7391",
                        "ENV PASSWORD first \\  \n  7391 \\\n  7391",
                        "ENV \"PASSWORD=first\\\n  7391\"",
                        "RUN tool --token \"first\\\n  7391\"",
                        "RUN tool --token first\\\n7391",
                        "RUN mysql -uroot -p\"first\\\n  7391\"",
                        "ENV PASSWORD=\"first\\\r\n  7391\"");
        for (String line : docker) {
            String redacted =
                    SecretRedactor.redact("Dockerfile", "FROM a\n" + line + "\nEXPOSE 80\n");
            assertThat(redacted).as(line).doesNotContain("7391", "first").endsWith("\nEXPOSE 80\n");
            assertThat(redacted.lines().count()).as(line).isEqualTo(line.lines().count() + 2);
        }
        assertThat(
                        SecretRedactor.redact(
                                "Dockerfile", "ENV PASSWORD=first\\\n    PORT=8080\nEXPOSE 80"))
                .isEqualTo("ENV PASSWORD=[REDACTED]\\\n    PORT=8080\nEXPOSE 80");
        for (String entry :
                List.of(
                        "DB_PASS: \"first\n        7391\"",
                        "DB_PASS: first-long\n        x7391",
                        "DB_PASS: |\n        x7391")) {
            assertThat(
                            SecretRedactor.redact(
                                    "compose.yml",
                                    "services:\n  db:\n    environment:\n      "
                                            + entry
                                            + "\n  api: {}"))
                    .as(entry)
                    .doesNotContain("7391", "first")
                    .endsWith("\n  api: {}");
        }
    }

    @Test
    void AS1_AC5_따옴표와_줄_이음이_아주_많아도_금방_끝난다() {
        for (String text :
                List.of(
                        "ENV PASSWORD=" + "\\\n".repeat(20_000) + "a",
                        "ENV PASSWORD " + "a\\\n".repeat(20_000),
                        "RUN x --token \"" + "\\a".repeat(40_000),
                        "RUN x --token '" + "a\\\n#\n".repeat(20_000),
                        "curl -u \"a:".repeat(20_000),
                        "curl -u a:".repeat(20_000),
                        "'token: ".repeat(20_000),
                        "\"token\": \"".repeat(20_000),
                        "login a password ".repeat(10_000),
                        "://" + "a".repeat(100_000),
                        "://aaaaaaaaaaaaaaaaaaaaaaaa".repeat(5_000),
                        "ENV PASSWORD=\"".repeat(10_000),
                        "echo \\a".repeat(20_000))) {
            org.junit.jupiter.api.Assertions.assertTimeoutPreemptively(
                    java.time.Duration.ofSeconds(8),
                    () -> SecretRedactor.redact("Dockerfile", text));
        }
    }

    @Test
    void AS1_AC5_YAML이_한_줄로_이어_읽는_명령은_다음_줄의_비밀도_가린다() {
        for (String value :
                List.of(
                        ">\n        tool --token\n        x7391\n        --port 80",
                        ">-\n        tool --token\n        \"a\n        7391\"\n        --port 80",
                        ">\n        tool\n        --token\n\n        x7391",
                        ">\n        mysql -uroot\n        -px7391",
                        ">\n        curl -u\n        bot:7391 https://a.b",
                        ">\n        curl\n        -H \"X-Api-Key:\n        7391\" https://a.b",
                        "tool --token\n        x7391",
                        "\"tool --token\n        x7391\"",
                        "'tool --token\n        x7391'",
                        "[tool, --token, # 값\n        x7391]",
                        "\n        - tool\n        - --token\n        # 값\n        - x7391")) {
            for (String path : List.of("compose.yml", ".github/workflows/a.yml")) {
                String yaml = "services:\n  a:\n    command: " + value + "\n    image: b:1\n";
                String redacted = SecretRedactor.redact(path, yaml);
                assertThat(redacted)
                        .as(value)
                        .doesNotContain("7391")
                        .contains("[REDACTED]")
                        .endsWith("\n    image: b:1\n");
                assertThat(redacted.lines().count()).as(value).isEqualTo(yaml.lines().count());
            }
        }
        // 줄마다 따로인 | 블록과 비밀이 아닌 값은 그대로다
        String safe =
                """
                services:
                  a:
                    command: >
                      tool --token $TOKEN
                      --port 80 \\
                      --name b
                    entrypoint: [tool, --token, $TOKEN, --token-file, /run/a]
                """;
        assertThat(SecretRedactor.redact("compose.yml", safe)).isEqualTo(safe);
    }
}
