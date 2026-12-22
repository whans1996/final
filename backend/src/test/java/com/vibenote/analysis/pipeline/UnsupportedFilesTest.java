package com.vibenote.analysis.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.pipeline.UnsupportedFiles.Extension;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * WP-4 AC19 지원 밖 파일 요약 (docs/specs/WP-4-analysis-request.md). 확장자별 목록은 {@code
 * analyses.unsupported_extensions VARCHAR(300)}에 JSON으로 들어가므로 길이가 정해져 있어야 한다 (PR #423 Codex P2).
 */
class UnsupportedFilesTest {

    @Test
    void AC19_길거나_특수_문자가_든_확장자는_전체_개수에만_넣고_목록에는_보이지_않는다() {
        Map<String, Integer> byExtension = new LinkedHashMap<>();
        byExtension.put("py", 2);
        byExtension.put("x".repeat(200), 9);
        byExtension.put("we\"ird", 8);
        byExtension.put("한글", 7);
        byExtension.put("go", 1);

        UnsupportedFiles files = UnsupportedFiles.of(byExtension);

        assertThat(files.count()).isEqualTo(27);
        assertThat(files.extensions())
                .containsExactly(new Extension("py", 2), new Extension("go", 1));
    }

    @Test
    void AS1_AC1_많은_순_5개_뒤에_밀려난_언어를_이어_남긴다() {
        Map<String, Integer> byExtension = new LinkedHashMap<>();
        byExtension.put("json", 60);
        byExtension.put("txt", 50);
        byExtension.put("css", 40);
        byExtension.put("html", 30);
        byExtension.put("csv", 20);
        byExtension.put("log", 10);
        byExtension.put("py", 3);
        byExtension.put("kt", 4);

        UnsupportedFiles files = UnsupportedFiles.of(byExtension);

        assertThat(files.extensions())
                .extracting(Extension::ext)
                .containsExactly("json", "txt", "css", "html", "csv", "kt", "py");
        assertThat(UnsupportedFiles.shown(files.extensions()))
                .extracting(Extension::ext)
                .containsExactly("json", "txt", "css", "html", "csv");
    }

    @Test
    void AC19_목록_JSON은_어떤_확장자가_와도_저장_열_300자_안이다() {
        Map<String, Integer> byExtension = new LinkedHashMap<>();
        for (int i = 0; i < 10; i++) {
            byExtension.put(("abcdefghijklmnop" + i).substring(1), Integer.MAX_VALUE / 40);
        }
        UnsupportedFiles.LANGUAGES
                .keySet()
                .forEach(ext -> byExtension.put(ext, Integer.MAX_VALUE / 80));

        String json =
                JsonMapper.builder()
                        .build()
                        .writeValueAsString(UnsupportedFiles.of(byExtension).extensions());

        assertThat(UnsupportedFiles.of(byExtension).extensions()).hasSizeGreaterThanOrEqualTo(5);
        assertThat(json.length()).isLessThanOrEqualTo(300);
    }
}
