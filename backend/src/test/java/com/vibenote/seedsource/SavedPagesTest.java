package com.vibenote.seedsource;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.seedsource.PageFetcher.Fetch;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** K-3d AC5: reference가 403이면 사람이 브라우저로 저장한 페이지를 읽는다 (#280). UA는 바꾸지 않는다. */
class SavedPagesTest {

    private static final String MYSQL = "https://dev.mysql.com/doc/refman/8.4/en/join.html";

    @TempDir Path dir;
    private final Map<String, Fetch> responses = new HashMap<>();
    private final Function<String, Fetch> direct =
            url ->
                    responses.getOrDefault(
                            PageFetcher.withoutFragment(url),
                            new Fetch(false, 0, url, null, "연결 실패: ConnectException"));

    private void save(String relative, String html) throws IOException {
        Path p = dir.resolve(relative);
        Files.createDirectories(p.getParent());
        Files.writeString(p, html, StandardCharsets.UTF_8);
    }

    @Test
    void K3d_AC5_403이고_저장본이_있으면_저장본을_열림으로_읽는다() throws IOException {
        responses.put(MYSQL, new Fetch(false, 403, MYSQL, null, "HTTP 403"));
        save("dev.mysql.com/doc/refman/8.4/en/join.html", "<main><p>저장한 본문 ✓</p></main>");

        Fetch f = new SavedPages(dir, direct).fetch(MYSQL + "#join-left");

        assertThat(f.ok()).isTrue();
        assertThat(f.via()).isEqualTo("saved");
        assertThat(f.status()).isEqualTo(403);
        assertThat(f.finalUrl()).isEqualTo(MYSQL);
        assertThat(f.html()).contains("저장한 본문 ✓");
        assertThat(f.note()).isNull();
    }

    @Test
    void K3d_AC5_403이어도_저장본이_없으면_열림_실패_그대로다() {
        Fetch failed = new Fetch(false, 403, MYSQL, null, "HTTP 403");
        responses.put(MYSQL, failed);

        assertThat(new SavedPages(dir, direct).fetch(MYSQL)).isEqualTo(failed);
    }

    @Test
    void K3d_AC5_403이_아닌_실패는_저장본이_있어도_쓰지_않는다() throws IOException {
        save("dev.mysql.com/doc/refman/8.4/en/join.html", "<main><p>옛 저장본</p></main>");
        Fetch notFound = new Fetch(false, 404, MYSQL, null, "HTTP 404");
        responses.put(MYSQL, notFound);
        SavedPages pages = new SavedPages(dir, direct);

        assertThat(pages.fetch(MYSQL)).isEqualTo(notFound);
        responses.clear();
        assertThat(pages.fetch(MYSQL).ok()).isFalse();
    }

    @Test
    void K3d_AC5_열리면_저장본을_보지_않고_via가_없다() throws IOException {
        save("dev.mysql.com/doc/refman/8.4/en/join.html", "<main><p>옛 저장본</p></main>");
        responses.put(MYSQL, new Fetch(true, 200, MYSQL, "<main><p>새 본문</p></main>", null));

        Fetch f = new SavedPages(dir, direct).fetch(MYSQL);

        assertThat(f.html()).contains("새 본문");
        assertThat(f.via()).isNull();
    }

    @Test
    void K3d_AC5_저장본_경로는_호스트와_URL_경로이고_폴더_밖으로_나가지_않는다() {
        assertThat(SavedPages.pathFor(dir, MYSQL))
                .isEqualTo(dir.resolve("dev.mysql.com/doc/refman/8.4/en/join.html"));
        assertThat(SavedPages.pathFor(dir, "https://Dev.MySQL.com/doc/"))
                .isEqualTo(dir.resolve("dev.mysql.com/doc/index.html"));
        assertThat(SavedPages.pathFor(dir, "https://dev.mysql.com/doc/../../../etc/passwd"))
                .isNull();
        assertThat(SavedPages.pathFor(dir, "not a url")).isNull();
    }
}
