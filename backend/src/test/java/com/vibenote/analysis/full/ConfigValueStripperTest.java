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
    void AC7_설정_파일이_아니면_그대로다() {
        String java = "String password = \"abc\";";
        assertThat(ConfigValueStripper.strip("src/A.java", java)).isEqualTo(java);
        assertThat(ConfigValueStripper.isConfig("package.json")).isFalse();
    }
}
