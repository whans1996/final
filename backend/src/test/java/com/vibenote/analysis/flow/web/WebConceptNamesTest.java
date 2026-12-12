package com.vibenote.analysis.flow.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** W-1 AC7·AC8: 웹 단계 카드 표의 이름이 시드 카드에 있다 (이름이 어긋나면 카드가 조용히 빠지므로). */
class WebConceptNamesTest {

    @Test
    void AC8_표의_모든_카드_이름이_시드_SQL에_있다() throws IOException {
        String seed =
                Files.readString(
                        Path.of("src/main/resources/db/migration/R__seed_concepts.sql"),
                        StandardCharsets.UTF_8);

        assertThat(WebConceptNames.all()).hasSize(20);
        for (String name : WebConceptNames.all()) {
            assertThat(seed).as(name).contains("('" + name.replace("'", "''") + "', '");
        }
    }

    @Test
    void AC7_FE_호출_파일_확장자로_화면_종류를_가른다() {
        assertThat(WebConceptNames.Frontend.of("web/src/views/TodoList.vue"))
                .isEqualTo(WebConceptNames.Frontend.VUE);
        assertThat(WebConceptNames.Frontend.of("web/src/TodoList.jsx"))
                .isEqualTo(WebConceptNames.Frontend.REACT);
        assertThat(WebConceptNames.Frontend.of("web/src/TodoList.tsx"))
                .isEqualTo(WebConceptNames.Frontend.REACT);
        assertThat(WebConceptNames.Frontend.of("web/src/api.ts"))
                .isEqualTo(WebConceptNames.Frontend.OTHER);
    }
}
