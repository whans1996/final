package com.vibenote.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * 정수 필드의 {@code @Schema(allowableValues)}는 springdoc 그대로면 문자열 enum({@code ["1","7","30"]})으로 나와
 * {@code type: integer}와 맞지 않는다 (값 7이 enum에 없는 값이 된다). 숫자 enum으로 나와야 한다 (WP-1 PR② Codex 리뷰).
 */
class OpenApiIntegerEnumTest extends IntegrationTestBase {

    @Test
    void 비밀_링크_기간_enum은_숫자다() throws Exception {
        assertThat(property("CreateShareLinkRequest", "expiresInDays").get("enum"))
                .isEqualTo(List.of(1, 7, 30));
    }

    @Test
    void 추천_신호_수준_적합도_enum은_숫자다() throws Exception {
        assertThat(property("RecommendationSignals", "levelFit").get("enum"))
                .isEqualTo(List.of(-1, 0, 1));
    }

    @Test
    void 문자열_enum은_그대로다() throws Exception {
        assertThat(property("CreateShareLinkRequest", "expiresInDays").get("type"))
                .isEqualTo("integer");
        assertThat(property("SignupRequest", "level").get("enum"))
                .isEqualTo(List.of("BEGINNER", "JUNIOR", "SENIOR"));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> property(String schema, String field) throws Exception {
        String body =
                mockMvc.perform(get("/v3/api-docs"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8);
        Map<?, ?> schemas =
                (Map<?, ?>)
                        ((Map<?, ?>) objectMapper.readValue(body, Map.class).get("components"))
                                .get("schemas");
        Map<?, ?> properties = (Map<?, ?>) ((Map<?, ?>) schemas.get(schema)).get("properties");
        return (Map<String, Object>) properties.get(field);
    }
}
