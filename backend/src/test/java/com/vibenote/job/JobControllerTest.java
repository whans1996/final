package com.vibenote.job;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** WP-8 AC1·AC16 {@code GET /api/jobs} (공개). 능력단위는 시드(R__seed_ncs_units.sql)를 읽는다. */
class JobControllerTest extends IntegrationTestBase {

    @Autowired JdbcTemplate jdbc;

    private int units(String subClass) {
        Integer n =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM ncs_units WHERE sub_class = ?",
                        Integer.class,
                        subClass);
        return n == null ? 0 : n;
    }

    @Test
    void AC1_비로그인도_6개_직무를_고정_순서로_받는다() throws Exception {
        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(
                        jsonPath("$[*].code")
                                .value(
                                        contains(
                                                "APP_SW",
                                                "DB",
                                                "SECURITY",
                                                "UI_UX",
                                                "ARCHITECTURE",
                                                "TEST")))
                .andExpect(jsonPath("$[1].name").value("DB 엔지니어"))
                .andExpect(jsonPath("$[1].subClass").value("DB엔지니어링"))
                .andExpect(jsonPath("$[1].description").isNotEmpty())
                .andExpect(jsonPath("$[1].unitCount").value(units("DB엔지니어링")))
                .andExpect(jsonPath("$[1].relatedCount").value(3))
                .andExpect(jsonPath("$[3].subClass").value("UI/UX엔지니어링"))
                .andExpect(jsonPath("$[3].unitCount").value(units("UI/UX엔지니어링")));
    }

    @Test
    void AC16_직무마다_고용24_검색_링크를_준다() throws Exception {
        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].jobSearch.provider").value("고용24"))
                .andExpect(
                        jsonPath("$[1].jobSearch.url")
                                .value(startsWith("https://www.work24.go.kr/")))
                // "데이터베이스 엔지니어"를 UTF-8 URL 인코딩 (공백은 %20)
                .andExpect(
                        jsonPath("$[1].jobSearch.url")
                                .value(
                                        containsString(
                                                "%EB%8D%B0%EC%9D%B4%ED%84%B0%EB%B2%A0%EC%9D%B4%EC%8A%A4%20")));
    }
}
