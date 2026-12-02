package com.vibenote.concept.ncs.sync;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * K-2a AC11 서버에 공공데이터 인증키가 없으면 동기화는 503 NCS_001이고 API를 부르지 않는다. 개발 PC의 {@code ~/.vibenote/.env}에 키가
 * 있어도 빈 값으로 덮는다.
 */
@Transactional
@TestPropertySource(properties = "ncs.service-key=")
class AdminNcsSyncNoKeyTest extends IntegrationTestBase {

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;
    @MockitoBean NcsClient ncsClient;

    @Test
    void AC11_키가_없으면_503_NCS_001이고_API를_부르지_않는다() throws Exception {
        jdbc.update(
                "INSERT INTO users (email, password_hash, nickname, role) VALUES"
                        + " ('ncs-nokey@k2a.test', 'hash', 'ncsnokey', 'ADMIN')");
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        mockMvc.perform(
                        post("/api/admin/ncs-units/sync")
                                .header(
                                        "Authorization",
                                        "Bearer " + tokenProvider.createAccessToken(id, "ADMIN")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("NCS_001"));
        verify(ncsClient, never()).fetchPage(anyInt(), anyInt());
    }
}
