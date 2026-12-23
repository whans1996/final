package com.vibenote.common.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import org.junit.jupiter.api.Test;

/** WP-2 AC11: actuator는 health만 공개하고 상세를 보이지 않는다. 다른 경로는 401·404다. */
class ActuatorExposureTest extends IntegrationTestBase {

    @Test
    void AC11_health는_로그인_없이_UP이고_상세가_없다() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void AC11_다른_actuator_경로는_노출하지_않는다() throws Exception {
        for (String path : new String[] {"/actuator/env", "/actuator/beans", "/actuator"}) {
            int status = mockMvc.perform(get(path)).andReturn().getResponse().getStatus();
            org.assertj.core.api.Assertions.assertThat(status).as(path).isIn(401, 404);
        }
    }
}
