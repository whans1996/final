package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** AX-1 AC7: 설정 파일은 키만 남기고 값을 지운다. */
class ConfigValueStripperTest {

    @Test
    void AC7_yml은_키만_남기고_값과_여러_줄_값을_지운다() {
        String yml =
                """
                spring:
                  datasource:
                    password: abc123
                    url: "jdbc:mysql://db:3306/todo"
                  key: |
                    -----BEGIN KEY-----
                    secretline
                list:
                  - item-one
                # 주석은 그대로
                """;

        String out = ConfigValueStripper.strip("src/main/resources/application.yml", yml);

        assertThat(out)
                .contains(
                        "spring:", "datasource:", "password: «값 제거»", "url: «값 제거»", "key: «값 제거»")
                .contains("- «값 제거»", "# 주석은 그대로")
                .doesNotContain("abc123", "jdbc:mysql", "secretline", "BEGIN KEY", "item-one");
    }

    @Test
    void AC7_properties와_json과_config_js는_값을_지운다() {
        assertThat(
                        ConfigValueStripper.strip(
                                "a/application.properties", "jwt.secret=supersecret\n# c=d"))
                .isEqualTo("jwt.secret= «값 제거»\n# c=d");
        assertThat(
                        ConfigValueStripper.strip(
                                "a/application-dev.json", "{\"token\": \"t0k\", \"n\": 3}"))
                .doesNotContain("t0k")
                .contains("\"token\": \"«값 제거»\"", "\"n\": \"«값 제거»\"");
        assertThat(
                        ConfigValueStripper.strip(
                                "vite.config.js", "export default { base: '/app/', port: 1 }"))
                .doesNotContain("/app/")
                .contains("base: '«값 제거»'");
    }

    @Test
    void AC7_yml_목록_값은_콜론이_있어도_지우고_목록_안_키는_남긴다_PR_리뷰() {
        String yml =
                """
                hosts:
                  - https://internal.example.com
                  - jdbc:mysql://db:3306/todo
                users:
                  - name: admin
                    pass: p4ss
                  -
                """;

        String out = ConfigValueStripper.strip("application.yml", yml);

        assertThat(out)
                .doesNotContain("internal.example.com", "jdbc:mysql", "admin", "p4ss")
                .contains("hosts:", "users:", "- name: «값 제거»", "pass: «값 제거»");
    }

    @Test
    void AC7_properties_공백_구분과_줄_이어쓰기_뒷줄도_지운다_PR_리뷰() {
        String props = "db.password secret1\nlong.value=first\\\n    second-secret\nport 8080";

        String out = ConfigValueStripper.strip("application.properties", props);

        assertThat(out)
                .doesNotContain("secret1", "first", "second-secret", "8080")
                .contains("db.password «값 제거»", "long.value= «값 제거»", "port «값 제거»");
        // 줄 번호(근거 줄)가 어긋나지 않게 줄 수는 그대로다
        assertThat(out.split("\\n", -1)).hasSize(4);
    }

    @Test
    void AC7_json_배열_안_문자열도_지운다_PR_리뷰() {
        String out =
                ConfigValueStripper.strip(
                        "application.json", "{\"hosts\": [\"a.internal\", \"b.internal\"]}");

        assertThat(out).doesNotContain("a.internal", "b.internal").contains("\"hosts\"");
    }

    @Test
    void AC7_여러_줄_값을_지워도_줄_수는_그대로다_PR_리뷰() {
        String yml = "\nkey: |\n  line1\n  line2\nnext: v";

        String out = ConfigValueStripper.strip("application.yml", yml);

        assertThat(out.split("\\n", -1)).hasSize(5);
        assertThat(out).doesNotContain("line1", "line2");
    }

    @Test
    void AC7_yml_블록_값은_주석_들여쓰기_표시_태그_목록_항목이어도_본문을_지운다_Codex_리뷰() {
        String yml =
                """
                message: | # 설명
                  internal-value
                folded: >-2
                  folded-secret
                bin: !!binary |
                  c2VjcmV0
                lines:
                  - |
                    list-secret
                next: v
                """;

        String out = ConfigValueStripper.strip("application.yml", yml);

        assertThat(out)
                .doesNotContain("internal-value", "folded-secret", "c2VjcmV0", "list-secret")
                .contains("message: «값 제거»", "folded: «값 제거»", "bin: «값 제거»", "next: «값 제거»");
        assertThat(out.split("\\n", -1)).hasSize(yml.split("\\n", -1).length - 1);
    }

    @Test
    void AC7_yml_따옴표_키와_여러_줄_문자열_흐름_모음도_값을_지우고_키만_남긴다_Codex_리뷰() {
        String yml =
                """
                "endpoint": internal-endpoint
                'quoted key': single-secret
                message: "first-secret
                  second-secret"
                plain: first-plain
                  second-plain
                single: 'it''s
                  still-secret'
                flow: [one-secret,
                  two-secret]
                base: &base
                  inner: inner-secret
                merged:
                  <<: *base
                ? complex-secret
                next: v
                """;

        String out = ConfigValueStripper.strip("application.yml", yml);

        assertThat(out)
                .doesNotContain(
                        "internal-endpoint",
                        "single-secret",
                        "first-secret",
                        "second-secret",
                        "first-plain",
                        "second-plain",
                        "still-secret",
                        "one-secret",
                        "two-secret",
                        "inner-secret",
                        "complex-secret")
                .contains(
                        "\"endpoint\": «값 제거»",
                        "'quoted key': «값 제거»",
                        "message: «값 제거»",
                        "base:",
                        "inner: «값 제거»",
                        "<<: «값 제거»",
                        "next: «값 제거»");
        assertThat(out.split("\\n", -1)).hasSize(yml.split("\\n", -1).length - 1);
    }

    @Test
    void AC7_json과_js_설정은_숫자_배열_원소_비문자열_값도_지우고_키와_모듈_이름만_남긴다_Codex_리뷰() {
        String json =
                ConfigValueStripper.strip(
                        "application.json",
                        "{\"allowedAccountIds\": [123456789, 987654321], \"on\": true, \"x\": null,"
                                + " \"nested\": {\"port\": 8443}}");
        assertThat(json)
                .doesNotContain("123456789", "987654321", "true", "null", "8443")
                .contains("\"allowedAccountIds\"", "\"nested\"", "\"port\"");

        String js =
                ConfigValueStripper.strip(
                        "vite.config.js",
                        """
                        import vue from '@vitejs/plugin-vue'
                        // 개발 서버
                        export default {
                          port: 31415,
                          servers: ['internal.example', "other.internal"],
                          'quoted-key': `tmpl-secret`,
                          proxy: { '/api': { target: 'http://10.0.0.5:8080' } },
                          retries: 0x1F,
                        };
                        """);
        assertThat(js)
                .doesNotContain(
                        "31415",
                        "internal.example",
                        "other.internal",
                        "tmpl-secret",
                        "10.0.0.5",
                        "0x1F")
                .contains(
                        "'@vitejs/plugin-vue'",
                        "// 개발 서버",
                        "port: «값 제거»",
                        "'quoted-key':",
                        "'/api':");
    }

    @Test
    void AC7_js_문자열의_백슬래시_줄_이어쓰기도_한_값으로_지우고_줄_수는_그대로다_Codex_리뷰() {
        for (String nl : new String[] {"\n", "\r\n"}) {
            String src =
                    "export default {"
                            + nl
                            + "  endpoint: 'internal\\"
                            + nl
                            + ".example',"
                            + nl
                            + "  other: \"a\\"
                            + nl
                            + "secret-tail\","
                            + nl
                            + "};"
                            + nl;
            String js = ConfigValueStripper.strip("vite.config.js", src);
            assertThat(js)
                    .doesNotContain("internal", ".example", "secret-tail")
                    .contains("endpoint: '«값 제거»'", "other: '«값 제거»'");
            assertThat(js.split("\n", -1)).hasSameSizeAs(src.split("\n", -1));
        }
    }

    @Test
    void AC7_설정_파일이_아니면_그대로다() {
        String java = "String password = \"abc\";";
        assertThat(ConfigValueStripper.strip("src/A.java", java)).isEqualTo(java);
        assertThat(ConfigValueStripper.isConfig("package.json")).isFalse();
    }

    @Test
    void AS1_AC5_Dockerfile은_이미지와_포트와_명령_이름만_남긴다() {
        String out =
                ConfigValueStripper.strip(
                        "api/Dockerfile",
                        "# 빌드\n"
                                + "FROM node:22 AS build\n"
                                + "ENV A=abc123 \\\n"
                                + "  B=abc123\n"
                                + "RUN curl abc123\n"
                                + "EXPOSE 80\n");
        assertThat(out)
                .isEqualTo("# 빌드\nFROM node:22 AS build\nENV «값 제거»\n\nRUN «값 제거»\nEXPOSE 80\n");
        assertThat(ConfigValueStripper.isConfig("api/Dockerfile")).isTrue();
    }
}
