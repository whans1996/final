package com.vibenote.analysis.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.fetch.SourceScope;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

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

    @Test
    void AC22_브랜치_형식이_틀리면_details_branch다() {
        for (String bad :
                new String[] {
                    "dev branch",
                    "a..b",
                    "/dev",
                    "-dev",
                    "dev.lock",
                    "a//b",
                    "dev/",
                    ".",
                    "./x",
                    "a/./b",
                    "a/.",
                    ".hidden",
                    "dev.",
                    "한글",
                    "a".repeat(101)
                }) {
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
    void AC22_폴더_형식이_틀리면_details_subdir다() {
        for (String bad :
                new String[] {"../etc", "a/../b", "a//b", "my app", "폴더", "a".repeat(201)}) {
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
