package com.vibenote.analysis.fetch;

import static com.vibenote.analysis.fetch.FakeRepositoryServer.body;
import static com.vibenote.analysis.fetch.FakeRepositoryServer.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.fetch.FakeRepositoryServer.Handler;
import com.vibenote.analysis.fetch.FakeRepositoryServer.Recorded;
import com.vibenote.analysis.pipeline.AnalysisFailedException;
import com.vibenote.common.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

/**
 * WP-4 AC22 브랜치 지정 (docs/specs/WP-4-analysis-request.md). 최신 커밋은 브랜치의 커밋 목록으로 묻고, 커밋을 모르면 브랜치 이름으로
 * 아카이브를 받는다. 브랜치가 없으면(저장소는 있음) ANALYSIS_022다. 가짜 GitHub·GitLab 서버를 쓴다.
 */
class RepositoryBranchFetchTest {

    private static final String GITHUB_REPO = "/repos/octo/todo-app";
    private static final String GITHUB_COMMITS = GITHUB_REPO + "/commits";
    private static final String GITLAB_PROJECT = "/api/v4/projects/group%2Fsub%2Fmy-app";
    private static final String GITLAB_COMMITS = GITLAB_PROJECT + "/repository/commits";
    private static final String GITLAB_ARCHIVE = GITLAB_PROJECT + "/repository/archive.zip";
    private static final String SHA = "9f2c4e1a7b3d5f60812c9e4a1b2c3d4e5f607182";

    @TempDir Path dir;

    private FakeRepositoryServer server;
    private Path target;

    @BeforeEach
    void setUp() {
        server = new FakeRepositoryServer();
        target = dir.resolve("analysis-tmp").resolve("1.zip");
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private RepositoryArchiveFetcher fetcher() {
        return new RepositoryArchiveFetcher(
                new FetchProperties(
                        server.base(),
                        server.base() + "/api/v4",
                        List.of("localhost"),
                        null,
                        DataSize.ofKilobytes(64),
                        Duration.ofSeconds(2),
                        Duration.ofSeconds(5),
                        3,
                        Duration.ofSeconds(5)));
    }

    private static RepositoryUrl github() {
        return RepositoryUrl.parse("https://github.com/octo/todo-app");
    }

    private static RepositoryUrl gitlab() {
        return RepositoryUrl.parse("https://gitlab.com/group/sub/my-app");
    }

    private static Handler json(String json) {
        return body(200, json.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] archive() {
        byte[] bytes = new byte[100];
        Arrays.fill(bytes, (byte) 'a');
        bytes[0] = 'P';
        bytes[1] = 'K';
        bytes[2] = 3;
        bytes[3] = 4;
        return bytes;
    }

    private List<String> paths() {
        return server.requests().stream().map(Recorded::rawPath).toList();
    }

    private void assertFails(Runnable call, ErrorCode code) {
        assertThatThrownBy(call::run)
                .isInstanceOf(AnalysisFailedException.class)
                .satisfies(e -> assertThat(((AnalysisFailedException) e).code()).isEqualTo(code));
        assertThat(target).doesNotExist();
    }

    @Test
    void AC22_GitHub_브랜치의_최신_커밋은_sha_쿼리로_묻는다() {
        server.on(
                GITHUB_COMMITS,
                json(
                        "[{\"sha\":\"%s\",\"commit\":{\"message\":\"m\",\"committer\":{\"date\":\"2026-12-01T00:00:00Z\"}}}]"
                                .formatted(SHA)));

        assertThat(fetcher().latestCommit(github(), "feature/login"))
                .hasValueSatisfying(c -> assertThat(c.sha()).isEqualTo(SHA));
        assertThat(server.requests().get(0).rawQuery()).isEqualTo("per_page=1&sha=feature%2Flogin");
    }

    @Test
    void AC22_GitLab_브랜치의_최신_커밋은_ref_name_쿼리로_묻는다() {
        server.on(
                GITLAB_COMMITS,
                json(
                        "[{\"id\":\"%s\",\"title\":\"m\",\"committed_date\":\"2026-12-01T00:00:00Z\"}]"
                                .formatted(SHA)));

        assertThat(fetcher().latestCommit(gitlab(), "dev")).isPresent();
        assertThat(server.requests().get(0).rawQuery()).isEqualTo("per_page=1&ref_name=dev");
    }

    @Test
    void AC22_브랜치가_비면_기본_브랜치로_묻는다() {
        fetcher().latestCommit(github(), "");

        assertThat(server.requests().get(0).rawQuery()).isEqualTo("per_page=1");
    }

    @Test
    void AC22_커밋을_모르면_GitHub은_zipball_브랜치_경로로_받는다() {
        String path = GITHUB_REPO + "/zipball/feature/login";
        server.on(path, zip(archive()));

        fetcher().download(github(), null, "feature/login", target);

        assertThat(target).exists();
        assertThat(paths()).containsExactly(path);
    }

    @Test
    void AC22_커밋을_모르면_GitLab은_sha_쿼리에_브랜치를_넣는다() {
        server.on(GITLAB_ARCHIVE, zip(archive()));

        fetcher().download(gitlab(), null, "feature/login", target);

        assertThat(server.requests().get(0).rawQuery()).isEqualTo("sha=feature%2Flogin");
    }

    @Test
    void AC22_커밋이_있으면_브랜치보다_커밋으로_받는다() {
        String path = GITHUB_REPO + "/zipball/" + SHA;
        server.on(path, zip(archive()));

        fetcher().download(github(), SHA, "dev", target);

        assertThat(paths()).containsExactly(path);
    }

    @Test
    void AC22_저장소는_있는데_브랜치가_없으면_ANALYSIS_022다() {
        server.on(GITHUB_REPO, json("{\"private\":false,\"visibility\":\"public\"}"));

        assertFails(
                () -> fetcher().download(github(), null, "nope", target), ErrorCode.ANALYSIS_022);
        assertThat(paths()).containsExactly(GITHUB_REPO + "/zipball/nope", GITHUB_REPO);
    }

    @Test
    void AC22_GitLab도_브랜치가_없으면_ANALYSIS_022다() {
        server.on(GITLAB_PROJECT, json("{\"id\":1,\"visibility\":\"public\"}"));

        assertFails(
                () -> fetcher().download(gitlab(), null, "nope", target), ErrorCode.ANALYSIS_022);
    }

    @Test
    void AC22_저장소도_없으면_지금처럼_ANALYSIS_004다() {
        assertFails(
                () -> fetcher().download(github(), null, "dev", target), ErrorCode.ANALYSIS_004);
    }

    @Test
    void AC22_브랜치_없이_없는_저장소는_저장소를_다시_묻지_않는다() {
        assertFails(() -> fetcher().download(github(), target), ErrorCode.ANALYSIS_004);
        assertThat(paths()).containsExactly(GITHUB_REPO + "/zipball");
    }
}
