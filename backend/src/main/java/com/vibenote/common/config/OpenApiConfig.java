package com.vibenote.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger(OpenAPI) 설정. 모든 API에 JWT Bearer 보안을 기본 적용하고, 공개 API는 {@code @SecurityRequirements()}로
 * 해제한다.
 *
 * <p>null일 수 있는 객체 필드는 DTO에 {@code @Schema(nullable = true)}를 붙인다. springdoc(OAS 3.1)은 이를 {@code
 * $ref} 옆 {@code "type": "null"}로만 써서 객체를 거부하므로 {@link #nullableRefs()}가 {@code anyOf: [{$ref},
 * {type: null}]}로 바꾼다 (#259).
 *
 * <p>정수 필드의 {@code @Schema(allowableValues)}는 springdoc 그대로면 문자열 enum이 되어 {@code type: integer}와 맞지
 * 않으므로 {@link #integerEnums()}가 숫자 enum으로 바꾼다 (WP-1 PR② Codex 리뷰).
 */
@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI vibeNoteOpenApi() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("VibeNote API")
                                .version("v1")
                                .description(
                                        "AI가 쓴 코드를 수준별 설명 → 개념 카드 → 퀴즈·복습으로 이해하게 돕는 학습 플랫폼 바이브노트의"
                                                + " REST API"))
                .components(
                        new Components()
                                .addSecuritySchemes(
                                        SECURITY_SCHEME,
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT")
                                                .description("로그인으로 받은 Access 토큰")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME));
    }

    @Bean
    public OpenApiCustomizer nullableRefs() {
        return openApi -> {
            if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
                return;
            }
            openApi.getComponents().getSchemas().values().forEach(OpenApiConfig::wrapNullableRefs);
        };
    }

    @Bean
    public OpenApiCustomizer integerEnums() {
        return openApi -> {
            if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
                return;
            }
            openApi.getComponents().getSchemas().values().forEach(OpenApiConfig::numericEnums);
        };
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static void numericEnums(Schema<?> schema) {
        Map<String, Schema> properties = schema.getProperties();
        if (properties == null) {
            return;
        }
        for (Schema property : properties.values()) {
            List<?> values = property.getEnum();
            if (values == null || !isInteger(property)) {
                continue;
            }
            property.setEnum(
                    values.stream()
                            .map(v -> v instanceof String text ? Long.valueOf(text) : v)
                            .map(v -> v instanceof Long n && n == n.intValue() ? n.intValue() : v)
                            .toList());
        }
    }

    private static boolean isInteger(Schema<?> property) {
        Set<String> types = property.getTypes();
        return "integer".equals(property.getType()) || (types != null && types.contains("integer"));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static void wrapNullableRefs(Schema<?> schema) {
        Map<String, Schema> properties = schema.getProperties();
        if (properties == null) {
            return;
        }
        properties.replaceAll(
                (name, property) -> isNullableRef(property) ? nullableRef(property) : property);
    }

    private static boolean isNullableRef(Schema<?> property) {
        if (property.get$ref() == null) {
            return false;
        }
        Set<String> types = property.getTypes();
        return Boolean.TRUE.equals(property.getNullable())
                || (types != null && types.contains("null"));
    }

    private static Schema<?> nullableRef(Schema<?> property) {
        Schema<Object> wrapped = new JsonSchema();
        wrapped.setDescription(property.getDescription());
        wrapped.setAnyOf(
                List.of(
                        new JsonSchema().$ref(property.get$ref()),
                        new JsonSchema().types(Set.of("null"))));
        return wrapped;
    }
}
