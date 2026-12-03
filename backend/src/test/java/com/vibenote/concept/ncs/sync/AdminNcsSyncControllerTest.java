package com.vibenote.concept.ncs.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * K-2a AC10~AC12 관리자 NCS 동기화. 공공데이터 API는 부르지 않는다 ({@link NcsClient} 스텁). 키 없음(503)은 {@link
 * AdminNcsSyncNoKeyTest}.
 */
@Transactional
@TestPropertySource(properties = "ncs.service-key=" + AdminNcsSyncControllerTest.KEY)
class AdminNcsSyncControllerTest extends IntegrationTestBase {

    static final String KEY = "sync-test-key+/==";
    private static final String SAME = "2001020211_23v6"; // 서버프로그램 구현: 시드와 같은 값으로 받는다
    private static final String CHANGED = "2001020225_23v6"; // 화면 구현: 이름이 바뀐 값으로 받는다
    private static final String NEW = "2001029999_26v1"; // 스냅샷에 없던 능력단위

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired Clock clock;
    @MockitoBean NcsClient ncsClient;

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private String token(String role) {
        jdbc.update(
                "INSERT INTO users (email, password_hash, nickname, role) VALUES (?, 'hash', ?, ?)",
                "ncs-" + role + "@k2a.test",
                "ncs" + role,
                role);
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return "Bearer " + tokenProvider.createAccessToken(id, role);
    }

    /** DB에 있는 능력단위를 API 항목으로 (같은 값) */
    private NcsApiItem fromDb(String code) {
        Map<String, Object> r = jdbc.queryForMap("SELECT * FROM ncs_units WHERE code = ?", code);
        Object linked = r.get("source_linked_on");
        return new NcsApiItem(
                code,
                (String) r.get("name"),
                ((Number) r.get("level")).intValue(),
                (String) r.get("definition"),
                (String) r.get("large_class"),
                (String) r.get("middle_class"),
                (String) r.get("small_class"),
                (String) r.get("sub_class"),
                linked == null ? null : LocalDate.parse(linked.toString()));
    }

    private static NcsApiItem item(String code, String name, String subClass) {
        return new NcsApiItem(
                code,
                name,
                4,
                name + "이란 테스트용 능력단위다.",
                "정보통신",
                "정보기술",
                "정보기술개발",
                subClass,
                LocalDate.of(2026, 1, 2));
    }

    /** 쪽 1: 같음·바뀜·새것, 쪽 2: 구버전·다른 세분류 (거르면 빠진다) */
    private void stubTwoPages() {
        NcsApiItem changed = fromDb(CHANGED);
        changed =
                new NcsApiItem(
                        CHANGED,
                        "화면 구현 (개정)",
                        changed.level(),
                        changed.definition(),
                        changed.largeClass(),
                        changed.middleClass(),
                        changed.smallClass(),
                        changed.subClass(),
                        changed.sourceLinkedOn());
        when(ncsClient.fetchPage(eq(1), anyInt()))
                .thenReturn(
                        new NcsPage(
                                5,
                                List.of(fromDb(SAME), changed, item(NEW, "새 능력단위", "응용SW엔지니어링"))));
        when(ncsClient.fetchPage(eq(2), anyInt()))
                .thenReturn(
                        new NcsPage(
                                5,
                                List.of(
                                        item("2001029998_20v1", "옛 능력단위(구버전)", "응용SW엔지니어링"),
                                        item("0101010101_17v2", "공적개발원조사업 개발전략수립", "공적개발원조사업관리"))));
    }

    @Test
    void AC10_ADMIN이_동기화하면_6종_구버전_제외로_거른_능력단위를_upsert하고_건수를_돌려준다() throws Exception {
        stubTwoPages();
        int before = count("SELECT COUNT(*) FROM ncs_units");
        LocalDateTime started = LocalDateTime.now(clock).minusSeconds(5);

        mockMvc.perform(post("/api/admin/ncs-units/sync").header("Authorization", token("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fetched").value(3))
                .andExpect(jsonPath("$.created").value(1))
                .andExpect(jsonPath("$.updated").value(1))
                .andExpect(jsonPath("$.unchanged").value(1));

        // 받지 않은 기존 능력단위는 지우지 않는다 (카드 연결 보존)
        assertThat(count("SELECT COUNT(*) FROM ncs_units")).isEqualTo(before + 1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT name FROM ncs_units WHERE code = ?", String.class, CHANGED))
                .isEqualTo("화면 구현 (개정)");
        Map<String, Object> created =
                jdbc.queryForMap("SELECT * FROM ncs_units WHERE code = ?", NEW);
        assertThat(created.get("name")).isEqualTo("새 능력단위");
        assertThat(created.get("sub_class")).isEqualTo("응용SW엔지니어링");
        assertThat(created.get("source_linked_on").toString()).isEqualTo("2026-01-02");
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM ncs_units WHERE code IN ('2001029998_20v1',"
                                        + " '0101010101_17v2')"))
                .isZero();
        // 받은 능력단위는 받은 시각을 남긴다 (시드가 더 오래된 스냅샷으로 덮어쓰지 않게)
        LocalDateTime synced =
                jdbc.queryForObject(
                        "SELECT synced_at FROM ncs_units WHERE code = ?",
                        LocalDateTime.class,
                        SAME);
        assertThat(synced).isAfter(started);
    }

    @Test
    void AC11_공공데이터_API가_실패하면_502_NCS_002이고_DB는_바뀌지_않으며_키가_응답에_없다() throws Exception {
        when(ncsClient.fetchPage(eq(1), anyInt()))
                .thenThrow(new NcsApiException("NCS API 응답을 받지 못했습니다 (시간 초과)"));

        String body =
                mockMvc.perform(
                                post("/api/admin/ncs-units/sync")
                                        .header("Authorization", token("ADMIN")))
                        .andExpect(status().isBadGateway())
                        .andExpect(jsonPath("$.code").value("NCS_002"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(body).doesNotContain(KEY);
    }

    @Test
    void AC11_두번째_쪽에서_실패해도_첫_쪽_변경을_쓰지_않는다() throws Exception {
        stubTwoPages();
        when(ncsClient.fetchPage(eq(2), anyInt()))
                .thenThrow(new NcsApiException("NCS API HTTP 500"));
        String before =
                jdbc.queryForObject(
                        "SELECT name FROM ncs_units WHERE code = ?", String.class, CHANGED);
        int units = count("SELECT COUNT(*) FROM ncs_units");

        mockMvc.perform(post("/api/admin/ncs-units/sync").header("Authorization", token("ADMIN")))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("NCS_002"));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT name FROM ncs_units WHERE code = ?", String.class, CHANGED))
                .isEqualTo(before);
        assertThat(count("SELECT COUNT(*) FROM ncs_units")).isEqualTo(units);
    }

    @Test
    void AC12_일반_회원은_403_비로그인은_401이고_API를_부르지_않는다() throws Exception {
        mockMvc.perform(post("/api/admin/ncs-units/sync").header("Authorization", token("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/ncs-units/sync")).andExpect(status().isUnauthorized());
        verify(ncsClient, never()).fetchPage(anyInt(), anyInt());
    }
}
