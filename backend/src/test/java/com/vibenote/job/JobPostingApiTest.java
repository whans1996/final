package com.vibenote.job;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * WP-8 AC17~AC19 {@code GET /api/jobs/{code}/postings}. 테스트는 고용24 키를 비워(IntegrationTestBase) 고용24를
 * 부르지 않는다. 받아 온 공고의 선택·캐시는 JobPostingServiceTest, HTTP는 Work24ClientTest가 본다.
 */
class JobPostingApiTest extends JobTestSupport {

    @Test
    void AC19_키가_없으면_200_available_false와_검색_링크() throws Exception {
        long u = createUser("wp8post");
        mockMvc.perform(get("/api/jobs/DB/postings").header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.source").value("고용24 공채속보"))
                .andExpect(jsonPath("$.fetchedAt").isNotEmpty())
                .andExpect(jsonPath("$.searchUrl").value(startsWith("https://www.work24.go.kr/")))
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void AC19_code가_6종_밖이면_400_비로그인은_401() throws Exception {
        long u = createUser("wp8postbad");
        mockMvc.perform(
                        get("/api/jobs/BACKEND/postings")
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.code").isNotEmpty());
        mockMvc.perform(get("/api/jobs/DB/postings"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }
}
