package com.vibenote.concept.ncs;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.IntegrationTestBase;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;
import java.util.Set;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * NCS 능력단위 시드(DS-10, {@code R__seed_ncs_units.sql}, K-2a AC1·AC2). 생성본은 스냅샷 {@code
 * data/ncs/ncs-units.json}과 카드 frontmatter {@code ncs:}로 {@code scripts/seed-build.mjs}가 만든다.
 */
@Transactional
class NcsUnitSeedTest extends IntegrationTestBase {

    private static final Set<String> SUB_CLASSES =
            Set.of("응용SW엔지니어링", "DB엔지니어링", "보안엔지니어링", "UI/UX엔지니어링", "SW아키텍처", "IT테스트");

    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;

    /** Gradle 테스트의 작업 폴더는 backend다 */
    private static JsonNode snapshot() throws IOException {
        return JsonMapper.builder()
                .build()
                .readTree(
                        Files.readString(
                                Path.of("../data/ncs/ncs-units.json"), StandardCharsets.UTF_8));
    }

    private int count(String sql) {
        Integer n = jdbc.queryForObject(sql, Integer.class);
        return n == null ? 0 : n;
    }

    /** 반복 마이그레이션을 이 테스트 트랜잭션 안에서 한 번 더 실행한다 (Flyway가 내용이 바뀌면 다시 돌리는 것과 같다) */
    private void rerunSeed() {
        Connection con = DataSourceUtils.getConnection(dataSource);
        try {
            ScriptUtils.executeSqlScript(
                    con, new ClassPathResource("db/migration/R__seed_ncs_units.sql"));
        } finally {
            DataSourceUtils.releaseConnection(con, dataSource);
        }
    }

    @Test
    void AC1_스냅샷의_능력단위가_6종_세분류로_같은_건수만큼_들어_있고_구버전은_없다() throws IOException {
        JsonNode units = snapshot().path("units");
        assertThat(units.size()).isGreaterThanOrEqualTo(80);

        assertThat(count("SELECT COUNT(*) FROM ncs_units")).isEqualTo(units.size());
        assertThat(jdbc.queryForList("SELECT DISTINCT sub_class FROM ncs_units", String.class))
                .containsExactlyInAnyOrderElementsOf(SUB_CLASSES);
        assertThat(count("SELECT COUNT(*) FROM ncs_units WHERE name LIKE '%구버전%'")).isZero();

        JsonNode first = units.get(0);
        var row =
                jdbc.queryForMap(
                        "SELECT name, level, definition, sub_class FROM ncs_units WHERE code = ?",
                        first.path("code").asString());
        assertThat(row.get("name")).isEqualTo(first.path("name").asString());
        assertThat(((Number) row.get("level")).intValue()).isEqualTo(first.path("level").asInt());
        assertThat(row.get("definition")).isEqualTo(first.path("definition").asString());
    }

    @Test
    void AC1_다시_실행해도_능력단위와_연결이_중복되지_않는다() {
        int units = count("SELECT COUNT(*) FROM ncs_units");
        int links = count("SELECT COUNT(*) FROM concept_ncs_units");

        rerunSeed();

        assertThat(count("SELECT COUNT(*) FROM ncs_units")).isEqualTo(units);
        assertThat(count("SELECT COUNT(*) FROM concept_ncs_units")).isEqualTo(links);
    }

    @Test
    void AC1_관리자_동기화가_더_최근에_받은_값은_시드가_덮어쓰지_않는다() {
        String code = jdbc.queryForObject("SELECT MIN(code) FROM ncs_units", String.class);
        jdbc.update(
                "UPDATE ncs_units SET name = '동기화로 바뀐 이름', synced_at = '2099-01-01 00:00:00' WHERE"
                        + " code = ?",
                code);

        rerunSeed();

        assertThat(
                        jdbc.queryForObject(
                                "SELECT name FROM ncs_units WHERE code = ?", String.class, code))
                .isEqualTo("동기화로 바뀐 이름");
    }

    @Test
    void AC2_공개된_시드_카드는_모두_능력단위가_1개_이상_연결된다() {
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM concepts WHERE status = 'PUBLISHED' AND"
                                        + " source = 'SEED'"))
                .isGreaterThanOrEqualTo(80);
        List<String> unlinked =
                jdbc.queryForList(
                        """
                        SELECT c.name FROM concepts c
                        WHERE c.status = 'PUBLISHED' AND c.source = 'SEED'
                          AND NOT EXISTS (SELECT 1 FROM concept_ncs_units l WHERE l.concept_id = c.id)
                        """,
                        String.class);
        assertThat(unlinked).isEmpty();
    }

    @Test
    void AC2_frontmatter_ncs가_있으면_그것을_없으면_카테고리_기본_연결을_쓴다() {
        // cs/tls-https.md: ncs: 응용SW 기초 기술 활용, SW개발 보안 구축, 네트워크 보안 구현(UC-6 C1) (기본 연결의 자료구조 활용은
        // 빠진다)
        assertThat(codesOf("HTTPS와 TLS 핸드셰이크"))
                .containsExactlyInAnyOrder("2001020232_23v5", "2001020611_25v6", "2001020614_25v6");
        // java/record.md: frontmatter ncs 없음 → java 기본 연결 (프로그래밍 언어 활용, 서버프로그램 구현)
        assertThat(codesOf("record"))
                .containsExactlyInAnyOrder("2001020231_23v5", "2001020211_23v6");
    }

    private List<String> codesOf(String conceptName) {
        return jdbc.queryForList(
                """
                SELECT l.ncs_code FROM concept_ncs_units l JOIN concepts c ON c.id = l.concept_id
                WHERE c.name = ?
                """,
                String.class,
                conceptName);
    }
}
