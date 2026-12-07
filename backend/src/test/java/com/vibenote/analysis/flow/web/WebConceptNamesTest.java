package com.vibenote.analysis.flow.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** W-1 AC8: 웹 단계 카드 표의 이름이 시드 카드에 있다 (이름이 어긋나면 카드가 조용히 빠지므로). */
class WebConceptNamesTest {

    @Test
    void AC8_표의_모든_카드_이름이_시드_SQL에_있다() throws IOException {
        String seed =
                Files.readString(
                        Path.of("src/main/resources/db/migration/R__seed_concepts.sql"),
                        StandardCharsets.UTF_8);

        assertThat(WebConceptNames.all()).hasSize(17);
        for (String name : WebConceptNames.all()) {
            assertThat(seed).as(name).contains("('" + name.replace("'", "''") + "', '");
        }
    }
}
