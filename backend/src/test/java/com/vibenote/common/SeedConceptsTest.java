package com.vibenote.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.concept.ConceptCategories;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 시드 개념 카드(DS-05, {@code R__seed_concepts.sql})가 데이터셋 규칙대로 들어갔는지 확인한다.
 *
 * <p>출처는 DS-01(split {@code content}) 도메인만 허용한다. 카테고리는 15종({@code ConceptCategories.ALL}, K-1·WP-7b
 * AC37) 안에 있다.
 */
class SeedConceptsTest extends IntegrationTestBase {

    /**
     * DS-01 출처 호스트. 목록을 여기 따로 두지 않고 {@code data/datasets.json}을 읽는다 (K-3c AC6: 새 출처는 그 파일에 먼저 등록한다.
     * Node 형식 검사 {@code scripts/lib/seed/format.mjs}도 같은 파일을 읽는다)
     */
    private static Set<String> ds01Hosts() throws IOException {
        // Gradle 테스트의 작업 폴더는 backend다
        JsonNode root =
                JsonMapper.builder()
                        .build()
                        .readTree(
                                Files.readString(
                                        Path.of("../data/datasets.json"), StandardCharsets.UTF_8));
        Set<String> hosts = new HashSet<>();
        for (JsonNode ds : root.path("datasets")) {
            if (!"DS-01".equals(ds.path("id").asString(""))) continue;
            ds.path("sources")
                    .forEach(src -> hosts.add(URI.create(src.path("url").asString()).getHost()));
        }
        assertThat(hosts).as("datasets.json DS-01 sources").isNotEmpty().contains("docs.spring.io");
        return hosts;
    }

    @Autowired JdbcTemplate jdbc;

    @Test
    void 시드_카드가_80개_이상이고_파일의_행이_모두_들어갔다() throws IOException {
        String sql =
                new ClassPathResource("db/migration/R__seed_concepts.sql")
                        .getContentAsString(StandardCharsets.UTF_8);
        int rowsInFile = sql.split(Pattern.quote("'PUBLISHED', 'SEED', 'https"), -1).length - 1;
        Integer count =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM concepts WHERE source = 'SEED'", Integer.class);

        // 이름이 겹치면(콜레이션상 대소문자·악센트만 달라도) 한 INSERT 안에서 앞 행이 조용히 덮어써진다
        assertThat(count).isGreaterThanOrEqualTo(80).isEqualTo(rowsInFile);
    }

    @Test
    void 시드_카드는_모두_PUBLISHED이고_출처가_DS01_도메인이다() throws IOException {
        Set<String> ds01Hosts = ds01Hosts();
        List<String> statuses =
                jdbc.queryForList(
                        "SELECT DISTINCT status FROM concepts WHERE source = 'SEED'", String.class);
        List<String> urls =
                jdbc.queryForList(
                        "SELECT reference_url FROM concepts WHERE source = 'SEED'", String.class);

        assertThat(statuses).containsExactly("PUBLISHED");
        assertThat(urls)
                .isNotEmpty()
                .allSatisfy(
                        url -> {
                            assertThat(url).startsWith("https://");
                            assertThat(ds01Hosts).contains(URI.create(url).getHost());
                        });
    }

    @Test
    void K1_AC1_카테고리는_15종_안에_있고_난이도는_3단계가_모두_있다() {
        List<String> categories =
                jdbc.queryForList(
                        "SELECT DISTINCT category FROM concepts WHERE source = 'SEED'",
                        String.class);
        List<String> difficulties =
                jdbc.queryForList(
                        "SELECT DISTINCT difficulty FROM concepts WHERE source = 'SEED'",
                        String.class);

        assertThat(categories).isNotEmpty().allMatch(ConceptCategories.ALL::contains);
        assertThat(difficulties).containsExactlyInAnyOrder("BEGINNER", "JUNIOR", "SENIOR");
    }

    @Test
    void summary와_body와_예제_코드가_비어있지_않다() {
        Integer blank =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM concepts WHERE source = 'SEED' AND (TRIM(summary) ="
                            + " '' OR body IS NULL OR TRIM(body) = '' OR example_code IS NULL OR"
                            + " TRIM(example_code) = '')",
                        Integer.class);

        assertThat(blank).isZero();
    }

    /**
     * K-3a AC1: 생성기(seed-build.mjs)가 작은따옴표와 역슬래시를 이스케이프해서 DB 값이 카드 원본과 같다. 픽스처 SQL은 {@code
     * seed/cards}의 카드로 만든 생성본이고, 하네스 테스트(seed-build.test.mjs)가 생성기 출력과 같은지 확인한다.
     */
    @Test
    @Transactional
    void AC1_역슬래시와_작은따옴표가_원본_그대로_들어간다() throws IOException {
        String sql =
                new ClassPathResource("seed/escape-seed.sql")
                        .getContentAsString(StandardCharsets.UTF_8)
                        .strip();
        jdbc.execute(sql.endsWith(";") ? sql.substring(0, sql.length() - 1) : sql);

        assertThat(
                        jdbc.queryForMap(
                                "SELECT summary, body, example_code FROM concepts WHERE name = ?",
                                "이스케이프 검사 카드 (테스트 전용)"))
                .containsEntry("summary", "It's 테스트 전용 카드다. 정규식 '\\d+'와 경로 C:\\temp가 그대로 들어가야 한다.")
                .containsEntry("body", "- 작은따옴표: It's, 'quoted'\n- 역슬래시: \\d+ \\\\ \\n \\' 끝\\")
                .containsEntry(
                        "example_code",
                        "Pattern digits = Pattern.compile(\"\\\\d+\");\n"
                                + "String path = \"C:\\\\temp\\\\It's\";");
    }

    /**
     * F-13 AC12: 관리자가 숨긴 시드 카드는 시드 파일이 다시 적용돼도 HIDDEN 그대로이고, 내용은 파일 기준으로 덮어써진다. Flyway처럼 파일 전체를 한
     * 문장으로 실행한다 (끝의 세미콜론만 뗀다).
     */
    @Test
    @Transactional
    void AC12_시드_재적용해도_숨긴_카드는_HIDDEN() throws IOException {
        String name = "예외 처리와 커스텀 예외";
        String fileSummary =
                jdbc.queryForObject(
                        "SELECT summary FROM concepts WHERE name = ?", String.class, name);
        jdbc.update(
                "UPDATE concepts SET status = 'HIDDEN', summary = '관리자가 고친 요약' WHERE name = ?",
                name);

        String sql =
                new ClassPathResource("db/migration/R__seed_concepts.sql")
                        .getContentAsString(StandardCharsets.UTF_8)
                        .strip();
        jdbc.execute(sql.endsWith(";") ? sql.substring(0, sql.length() - 1) : sql);

        assertThat(jdbc.queryForMap("SELECT status, summary FROM concepts WHERE name = ?", name))
                .containsEntry("status", "HIDDEN")
                .containsEntry("summary", fileSummary);
    }

    /**
     * F-13 AC12: AI가 먼저 DRAFT 초안으로 만든 이름이 나중에 시드 파일에 들어오면, 시드 카드로서 파일의 PUBLISHED가 된다. 관리자가 정한
     * PUBLISHED·HIDDEN만 유지하고 검수 전 초안은 승격한다 (리뷰 권장 반영).
     */
    @Test
    @Transactional
    void AC12_시드에_새로_들어온_AI_초안_이름은_PUBLISHED_SEED가_된다() throws IOException {
        String name = "예외 처리와 커스텀 예외";
        jdbc.update("UPDATE concepts SET status = 'DRAFT', source = 'AI' WHERE name = ?", name);

        String sql =
                new ClassPathResource("db/migration/R__seed_concepts.sql")
                        .getContentAsString(StandardCharsets.UTF_8)
                        .strip();
        jdbc.execute(sql.endsWith(";") ? sql.substring(0, sql.length() - 1) : sql);

        assertThat(jdbc.queryForMap("SELECT status, source FROM concepts WHERE name = ?", name))
                .containsEntry("status", "PUBLISHED")
                .containsEntry("source", "SEED");
    }

    /**
     * K-3d AC1: 시드 2차 200장, 모든 카테고리 12장 이상 (K-3c AC7 145장에서 +55: 새 6종 각 +3 바닥 + 빈도·NCS 빈칸 37장, spec
     * 부록 A). WP-7b AC37: 새 카드 20장(html·css·jpa 5장씩, javascript axios 5장)으로 220장. 새 3종은 5장이다. UX-7
     * AC71: 빠진 분야 40장(cs 14·java 7·tooling 7·database 3·security 3·react 2·spring 2·javascript
     * 1·web 1)으로 280장. K-4 AC1: 1차 새 카드 70장(cs 19·tooling 18·javascript 6·database 6·web 5·java
     * 5·security 5·react 3·spring 2·css 1, spec 부록 A)으로 350장.
     */
    @Test
    void K3d_AC1_WP7_AC37_UX7_AC71_K4_AC1_시드는_350장이고_카테고리별_수가_맞다() {
        Map<String, Integer> counts = new HashMap<>();
        jdbc.queryForList(
                        "SELECT category, COUNT(*) AS n FROM concepts WHERE source = 'SEED' GROUP"
                                + " BY category")
                .forEach(
                        r ->
                                counts.put(
                                        (String) r.get("category"),
                                        ((Number) r.get("n")).intValue()));

        assertThat(counts)
                .containsExactlyInAnyOrderEntriesOf(
                        Map.ofEntries(
                                Map.entry("java", 36),
                                Map.entry("spring", 33),
                                Map.entry("web", 25),
                                Map.entry("vue", 18),
                                Map.entry("mybatis", 15),
                                Map.entry("security", 25),
                                Map.entry("database", 26),
                                Map.entry("javascript", 27),
                                Map.entry("tooling", 45),
                                Map.entry("typescript", 13),
                                Map.entry("react", 19),
                                Map.entry("cs", 48),
                                Map.entry("html", 6),
                                Map.entry("css", 9),
                                Map.entry("jpa", 5)));
        assertThat(counts.values().stream().mapToInt(Integer::intValue).sum()).isEqualTo(350);
    }

    /** K-3c AC8: 시드 카드는 모두 수준별 요약 3개·본문 3개가 비어 있지 않다 (공통 summary·body는 그대로 있다). */
    @Test
    void K3c_AC8_시드_카드는_모두_수준별_6칸이_채워져_있다() {
        Integer blank =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM concepts WHERE source = 'SEED' AND ("
                                + " COALESCE(TRIM(summary_beginner), '') = ''"
                                + " OR COALESCE(TRIM(summary_junior), '') = ''"
                                + " OR COALESCE(TRIM(summary_senior), '') = ''"
                                + " OR COALESCE(TRIM(body_beginner), '') = ''"
                                + " OR COALESCE(TRIM(body_junior), '') = ''"
                                + " OR COALESCE(TRIM(body_senior), '') = '')",
                        Integer.class);

        assertThat(blank).isZero();
    }

    /**
     * K-1 AC1: V16의 수준별 칸 6개. (K-1 때는 기존 시드가 모두 NULL인지도 봤으나 K-3c가 6칸을 채우므로 그 검사는 {@code K3c_AC8_*}로
     * 바꿨다)
     */
    @Test
    void K1_AC1_수준별_요약_본문_칸이_있다() {
        List<java.util.Map<String, Object>> columns =
                jdbc.queryForList(
                        "SELECT column_name AS name, data_type AS type, character_maximum_length AS"
                                + " len, is_nullable AS nullable FROM information_schema.columns"
                                + " WHERE table_schema = DATABASE() AND table_name = 'concepts' AND"
                                + " (column_name LIKE 'summary\\_%' OR column_name LIKE 'body\\_%')"
                                + " ORDER BY ordinal_position");

        assertThat(columns)
                .extracting(c -> c.get("name") + " " + c.get("type") + " " + c.get("nullable"))
                .containsExactly(
                        "summary_beginner varchar YES",
                        "summary_junior varchar YES",
                        "summary_senior varchar YES",
                        "body_beginner text YES",
                        "body_junior text YES",
                        "body_senior text YES");
        assertThat(columns.subList(0, 3))
                .allSatisfy(c -> assertThat(((Number) c.get("len")).intValue()).isEqualTo(300));
    }
}
