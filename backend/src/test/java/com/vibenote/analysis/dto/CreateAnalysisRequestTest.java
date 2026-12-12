package com.vibenote.analysis.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.fetch.SourceScope;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** WP-4 AC22 분석 범위(브랜치·하위 폴더) 파트 검증 (docs/specs/WP-4-analysis-request.md). */
class CreateAnalysisRequestTest {

    private static final String REPO = "https://github.com/octo/todo-app";

    private static MockMultipartFile zip() {
        return new MockMultipartFile(
                "file", "todo.zip", "application/zip", new byte[] {0x50, 0x4B, 0x03, 0x04, 0});
    }

    private static Map<String, String> details(Runnable call) {
        try {
            call.run();
        } catch (BusinessException e) {
            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.COMMON_400);
            return e.getDetails();
        }
        throw new AssertionError("BusinessException이 나야 한다");
    }

    @Test
    void AC22_브랜치와_폴더를_정리해_담는다() {
        CreateAnalysisRequest request =
                CreateAnalysisRequest.of(
                        null, REPO, "JUNIOR", "true", null, " feature/login ", "/apps/api/");

        assertThat(request.scope()).isEqualTo(new SourceScope("feature/login", "apps/api"));
    }

    @Test
    void AC22_없거나_비면_빈_범위다() {
        assertThat(CreateAnalysisRequest.of(null, REPO, null, "true", null, null, null).scope())
                .isEqualTo(SourceScope.EMPTY);
        assertThat(CreateAnalysisRequest.of(null, REPO, null, "true", null, " ", "/").scope())
                .isEqualTo(SourceScope.EMPTY);
    }

    /** BE·FE 공용 예시 (#420). FE {@code sourceScope.spec.js}가 같은 파일을 읽는다. */
    private static final JsonNode CASES = cases();

    private static JsonNode cases() {
        try (InputStream in =
                CreateAnalysisRequestTest.class.getResourceAsStream("/scope/cases.json")) {
            return JsonMapper.builder()
                    .build()
                    .readTree(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.asString()));
        return out;
    }

    @Test
    void AC22_이슈420_공용_예시의_맞는_브랜치는_앞뒤_공백만_떼고_담는다() {
        for (String ok : strings(CASES.get("branch").get("ok"))) {
            assertThat(CreateAnalysisRequest.of(null, REPO, null, "true", null, ok, null).scope())
                    .as(ok)
                    .isEqualTo(new SourceScope(ok.strip(), ""));
        }
    }

    @Test
    void AC22_브랜치_형식이_틀리면_details_branch다() {
        for (String bad : strings(CASES.get("branch").get("bad"))) {
            assertThat(
                            details(
                                    () ->
                                            CreateAnalysisRequest.of(
                                                    null, REPO, null, "true", null, bad, null)))
                    .as(bad)
                    .containsEntry("branch", SourceScope.BRANCH_INVALID);
        }
    }

    @Test
    void AC22_이슈420_공용_예시의_맞는_폴더는_앞뒤_공백과_슬래시를_떼고_담는다() {
        for (JsonNode pair : CASES.get("subdir").get("ok")) {
            String input = pair.get(0).asString();
            assertThat(
                            CreateAnalysisRequest.of(null, REPO, null, "true", null, null, input)
                                    .scope())
                    .as(input)
                    .isEqualTo(new SourceScope("", pair.get(1).asString()));
        }
    }

    @Test
    void AC22_폴더_형식이_틀리면_details_subdir다() {
        for (String bad : strings(CASES.get("subdir").get("bad"))) {
            assertThat(
                            details(
                                    () ->
                                            CreateAnalysisRequest.of(
                                                    null, REPO, null, "true", null, null, bad)))
                    .as(bad)
                    .containsEntry("subdir", SourceScope.SUBDIR_INVALID);
        }
    }

    @Test
    void AC22_ZIP에_브랜치를_보내면_400이고_폴더는_쓴다() {
        assertThat(
                        details(
                                () ->
                                        CreateAnalysisRequest.of(
                                                zip(), null, null, "true", null, "dev", null)))
                .containsEntry("branch", CreateAnalysisRequest.BRANCH_WITH_ZIP);

        CreateAnalysisRequest request =
                CreateAnalysisRequest.of(zip(), null, null, "true", null, null, "backend");
        assertThat(request.scope()).isEqualTo(new SourceScope("", "backend"));
    }

    @Test
    void AC23_이름에_조합을_보인다() {
        assertThat(SourceScope.EMPTY.label("todo-app")).isEqualTo("todo-app");
        assertThat(new SourceScope("dev", "").label("todo-app")).isEqualTo("todo-app (dev)");
        assertThat(new SourceScope("", "backend").label("todo-app"))
                .isEqualTo("todo-app / backend");
        assertThat(new SourceScope("dev", "backend").label("todo-app"))
                .isEqualTo("todo-app (dev) / backend");
        assertThat(new SourceScope("", "a".repeat(150)).label("todo-app")).hasSize(100);
    }
}
