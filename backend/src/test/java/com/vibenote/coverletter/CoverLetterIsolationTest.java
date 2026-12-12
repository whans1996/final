package com.vibenote.coverletter;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * WP-9 AC17 (R5): cover_letter_checks는 coverletter 패키지의 CoverLetterMapper만 읽고 쓴다. 테스트 작업 폴더는
 * backend다.
 */
class CoverLetterIsolationTest {

    static final Path ALLOWED =
            Path.of("src/main/resources/mapper/coverletter/CoverLetterMapper.xml");

    /** SQL에서 테이블을 쓰는 곳 (주석·문서의 이름 언급은 세지 않는다). */
    static final Pattern SQL =
            Pattern.compile("(?i)\\b(FROM|INTO|UPDATE|JOIN|TABLE)\\s+`?cover_letter_checks\\b");

    @Test
    void AC17_테이블은_CoverLetterMapper만_쓴다() throws IOException {
        List<Path> users;
        try (Stream<Path> files = Files.walk(Path.of("src/main"))) {
            users =
                    files.filter(Files::isRegularFile)
                            .filter(
                                    p ->
                                            p.toString().endsWith(".java")
                                                    || p.toString().endsWith(".xml"))
                            .filter(CoverLetterIsolationTest::mentions)
                            .toList();
        }
        assertThat(users).containsExactly(ALLOWED);
    }

    private static boolean mentions(Path p) {
        try {
            return SQL.matcher(Files.readString(p, StandardCharsets.UTF_8)).find();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
