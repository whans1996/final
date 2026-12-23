package com.vibenote.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * null일 수 있는 객체 응답 필드(#259)는 {@code anyOf: [{$ref}, {type: null}]}로 나와야 객체와 null을 모두 허용한다.
 * springdoc 그대로면 {@code @Schema(nullable = true)}가 {@code $ref} 옆에 {@code "type": "null"}만 남겨 객체를
 * 거부한다.
 */
class OpenApiNullableRefTest extends IntegrationTestBase {

    @ParameterizedTest(name = "{0}.{1} → anyOf [{2}, null]")
    @CsvSource({
        "PostDetailResponse, analysis, PostAnalysisAttachment",
        "PostDetailResponse, concept, PostConceptAttachment",
        "NotificationResponse, actor, NotificationActorResponse",
        "ChallengeDetailResponse, participation, ChallengeProgressResponse",
        "ParticipationResponse, participation, ChallengeProgressResponse",
        "AnalysisChangesResponse, base, Base",
        "AnalysisDetailResponse, overview, AnalysisOverview",
        "AnalysisDetailResponse, version, AnalysisVersionRefResponse",
        "LatestCommitResponse, latest, LatestCommit",
        "MemberUnderstandingResponse, lastAttempt, LastAttemptResponse",
        "ProjectSummaryResponse, latestVersion, ProjectVersionResponse",
        "QuizResponse, lastAttempt, LastAttemptResponse",
        "QuizResultItem, concept, ConceptSummaryResponse",
        "QuizResultItem, review, ReviewOutcome",
        "TeamAnalysisResponse, myLastAttempt, LastAttemptResponse",
        "TeamChallengeMemberResponse, attempt, LastAttemptResponse",
        "WrongNoteGroupResponse, concept, ConceptSummaryResponse",
    })
    @SuppressWarnings("unchecked")
    void null일_수_있는_객체_필드는_anyOf_ref_null로_나온다(String schema, String field, String ref)
            throws Exception {
        Map<String, Object> property = property(schema, field);

        assertThat(property).doesNotContainKeys("$ref", "type");
        assertThat((List<Object>) property.get("anyOf"))
                .containsExactly(
                        Map.of("$ref", "#/components/schemas/" + ref), Map.of("type", "null"));
        assertThat(property.get("description")).asString().isNotBlank();
    }

    @ParameterizedTest(name = "{0}.{1}은 $ref 그대로")
    @CsvSource({
        "LoginResponse, user",
        "AnalysisDetailResponse, owner",
        "FeedItemResponse, actor",
    })
    void null이_아닌_객체_필드는_ref_그대로다(String schema, String field) throws Exception {
        Map<String, Object> property = property(schema, field);

        assertThat(property).containsKey("$ref").doesNotContainKeys("anyOf", "type");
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
