package com.vibenote.concept.ncs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** K-2a AC5·AC6 능력단위 목록·상세 (공개). 능력단위는 시드(R__seed_ncs_units.sql)를 읽고, 카드 연결은 직접 넣고 롤백한다. */
@Transactional
class NcsUnitControllerTest extends IntegrationTestBase {

    private static final String SERVER = "2001020211_23v6"; // 서버프로그램 구현 (응용SW엔지니어링)

    @Autowired JdbcTemplate jdbc;

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private long insertLinkedConcept(String name, String status, String ncsCode) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'java', 'JUNIOR', '요약', ?, 'AI')",
                name,
                status);
        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, ?)", id, ncsCode);
        return id;
    }

    private JsonNode json(String body) {
        return objectMapper.readTree(body);
    }

    @Test
    void AC5_비로그인도_능력단위_목록을_코드_순으로_받고_항목마다_공개_카드_수가_있다() throws Exception {
        int seeded = count("SELECT COUNT(*) FROM ncs_units");
        int before =
                count(
                        "SELECT COUNT(*) FROM concept_ncs_units l JOIN concepts c ON c.id ="
                                + " l.concept_id WHERE l.ncs_code = ? AND c.status = 'PUBLISHED'",
                        SERVER);
        insertLinkedConcept("k2a-ac5-공개", "PUBLISHED", SERVER);
        insertLinkedConcept("k2a-ac5-숨김", "HIDDEN", SERVER);
        insertLinkedConcept("k2a-ac5-초안", "DRAFT", SERVER);

        String body =
                mockMvc.perform(get("/api/ncs-units"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$", hasSize(seeded)))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        JsonNode list = json(body);
        List<String> codes = list.valueStream().map(n -> n.path("code").asString()).toList();
        assertThat(codes).isSorted();
        JsonNode server =
                list.valueStream()
                        .filter(n -> SERVER.equals(n.path("code").asString()))
                        .findFirst()
                        .orElseThrow();
        assertThat(server.path("name").asString()).isEqualTo("서버프로그램 구현");
        assertThat(server.path("level").asInt()).isEqualTo(5);
        assertThat(server.path("subClass").asString()).isEqualTo("응용SW엔지니어링");
        // 숨김·초안 카드는 세지 않는다
        assertThat(server.path("conceptCount").asInt()).isEqualTo(before + 1);
        assertThat(list.valueStream().allMatch(n -> n.has("conceptCount"))).isTrue();
    }

    @Test
    void AC5_subClass로_세분류를_거른다() throws Exception {
        int it = count("SELECT COUNT(*) FROM ncs_units WHERE sub_class = 'IT테스트'");
        assertThat(it).isPositive();

        mockMvc.perform(get("/api/ncs-units").param("subClass", "IT테스트"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(it)))
                .andExpect(jsonPath("$[*].subClass", everyItem(is("IT테스트"))));
        mockMvc.perform(get("/api/ncs-units").param("subClass", "없는세분류"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void AC6_비로그인도_능력단위_상세를_정의_분류_4단계_출처와_함께_받는다() throws Exception {
        String syncedAt =
                jdbc.queryForObject(
                        "SELECT DATE_FORMAT(synced_at, '%Y-%m-%dT%H:%i:%s') FROM ncs_units WHERE"
                                + " code = ?",
                        String.class, SERVER);
        int published =
                count(
                        "SELECT COUNT(*) FROM concept_ncs_units l JOIN concepts c ON c.id ="
                                + " l.concept_id WHERE l.ncs_code = ? AND c.status = 'PUBLISHED'",
                        SERVER);

        mockMvc.perform(get("/api/ncs-units/{code}", SERVER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(SERVER))
                .andExpect(jsonPath("$.name").value("서버프로그램 구현"))
                .andExpect(jsonPath("$.level").value(5))
                .andExpect(
                        jsonPath("$.definition")
                                .value(org.hamcrest.Matchers.startsWith("서버프로그램 구현이란")))
                .andExpect(jsonPath("$.largeClass").value("정보통신"))
                .andExpect(jsonPath("$.middleClass").value("정보기술"))
                .andExpect(jsonPath("$.smallClass").value("정보기술개발"))
                .andExpect(jsonPath("$.subClass").value("응용SW엔지니어링"))
                .andExpect(jsonPath("$.conceptCount").value(published))
                .andExpect(jsonPath("$.source.provider").value("한국산업인력공단"))
                .andExpect(
                        jsonPath("$.source.dataset").value("국가기술자격시험_공통 NCS 정보 (공공데이터포털 15150267)"))
                .andExpect(
                        jsonPath("$.source.url")
                                .value("https://www.data.go.kr/data/15150267/openapi.do"))
                .andExpect(jsonPath("$.source.license").value("이용허락범위 제한 없음"))
                .andExpect(jsonPath("$.source.syncedAt").value(syncedAt + "+09:00"));
    }

    @Test
    void AC6_없는_코드면_404_NCS_404() throws Exception {
        mockMvc.perform(get("/api/ncs-units/{code}", "0000000000_00v0"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NCS_404"));
    }

    @Autowired NcsNonCodeUnits nonCodeUnits;

    @Test
    void UC6_AC4_목록_항목마다_코드로_다루는_단위인지_알린다() throws Exception {
        String body =
                mockMvc.perform(get("/api/ncs-units"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        int nonCode = 0;
        for (JsonNode unit : json(body)) {
            boolean covered = unit.get("codeCovered").asBoolean();
            assertThat(covered)
                    .isEqualTo(!nonCodeUnits.codes().contains(unit.get("code").asString()));
            if (!covered) nonCode++;
        }
        assertThat(nonCode).isEqualTo(23);
        assertThat(nonCodeUnits.codeCovered(SERVER)).isTrue();
        assertThat(nonCodeUnits.codeCovered("2001020601_25v6")).isFalse(); // 보안 구축 계획 수립
    }

    @Test
    void UC6_AC5_코드_밖_단위는_모두_NCS_스냅샷에_있다() {
        for (String code : nonCodeUnits.codes()) {
            assertThat(count("SELECT COUNT(*) FROM ncs_units WHERE code = ?", code))
                    .as(code)
                    .isEqualTo(1);
        }
    }
}
