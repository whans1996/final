package com.vibenote.analysis.qa;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** WP-11 K2 조각 나누기·키워드 점수 (docs/specs/WP-11-qa-search.md AC19·AC27, 6절). */
class ChunkRetrieverTest {

    static String lines(int count, String prefix) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(i -> prefix + " " + i)
                .collect(Collectors.joining("\n"));
    }

    @Test
    void AC19_파일을_60줄_조각으로_10줄_겹쳐_나눈다() {
        QaFile file = new QaFile(1L, "src/A.java", true, lines(130, "line"));

        List<CodeChunk> chunks = ChunkRetriever.split(file);

        assertThat(chunks)
                .extracting(CodeChunk::startLine, CodeChunk::endLine)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(1, 60),
                        org.assertj.core.groups.Tuple.tuple(51, 110),
                        org.assertj.core.groups.Tuple.tuple(101, 130));
        assertThat(chunks.get(1).text()).startsWith("line 51\n").endsWith("line 110");
        assertThat(chunks.get(0).hash()).hasSize(64).isNotEqualTo(chunks.get(1).hash());
    }

    @Test
    void AC19_짧은_파일은_한_조각이고_빈_파일은_조각이_없다() {
        assertThat(ChunkRetriever.split(new QaFile(1L, "a.txt", true, "x\ny")))
                .singleElement()
                .satisfies(c -> assertThat(c.endLine()).isEqualTo(2));
        assertThat(ChunkRetriever.split(new QaFile(1L, "a.txt", true, ""))).isEmpty();
    }

    @Test
    void AC19_아주_긴_줄은_조각_글자_상한에서_끊는다() {
        String longLine = "x".repeat(10_000);
        List<CodeChunk> chunks =
                ChunkRetriever.split(new QaFile(1L, "min.js", true, longLine + "\nnext"));

        assertThat(chunks).allSatisfy(c -> assertThat(c.text().length()).isLessThanOrEqualTo(3000));
        assertThat(chunks.get(0).startLine()).isEqualTo(1);
        assertThat(chunks.get(chunks.size() - 1).endLine()).isEqualTo(2);
    }

    @Test
    void AC19_질문을_낱말로_나눈다_camelCase_snake_case_한글_불용어() {
        assertThat(ChunkRetriever.terms("OrderService의 save_order는 어디서 트랜잭션을 거나요?", null))
                .contains("orderservice", "order", "service", "save", "트랜잭션", "transaction")
                .doesNotContain("어디서", "거나요", "의");
    }

    @Test
    void AC19_미리_정한_질문은_찾을_낱말을_더한다() {
        assertThat(ChunkRetriever.terms("데이터는 어디에 저장되나요?", "storage"))
                .contains("repository", "mapper", "save");
    }

    @Test
    void AC19_낱말이_많이_든_조각과_경로가_맞는_조각이_앞에_온다() {
        QaFile service =
                new QaFile(
                        1L,
                        "src/order/OrderService.java",
                        true,
                        "class OrderService {\n @Transactional\n void save(Order order) {}\n}");
        QaFile util = new QaFile(2L, "src/util/Strings.java", true, "class Strings { // order }");
        QaFile none = new QaFile(3L, "README.md", true, "hello");

        List<CodeChunk> ranked =
                ChunkRetriever.rank(
                        List.of(util, none, service), ChunkRetriever.terms("order 저장", null), 40);

        assertThat(ranked)
                .extracting(CodeChunk::path)
                .containsExactly("src/order/OrderService.java", "src/util/Strings.java");
    }

    @Test
    void AC19_프롬프트에는_최대_6조각_합해_12000자까지_넣는다() {
        List<CodeChunk> many =
                IntStream.range(0, 10)
                        .mapToObj(i -> new CodeChunk(i, "f" + i, 1, 1, "y".repeat(2500)))
                        .toList();

        List<CodeChunk> picked = ChunkRetriever.forPrompt(many);

        assertThat(picked).hasSize(4);
        assertThat(
                        ChunkRetriever.forPrompt(
                                many.subList(0, 3).stream()
                                        .map(c -> new CodeChunk(c.fileId(), c.path(), 1, 1, "z"))
                                        .toList()))
                .hasSize(3);
        List<CodeChunk> small =
                IntStream.range(0, 10).mapToObj(i -> new CodeChunk(i, "f" + i, 1, 1, "z")).toList();
        assertThat(ChunkRetriever.forPrompt(small)).hasSize(6);
    }

    @Test
    void AC27_줄_범위를_담은_조각을_만든다() {
        QaFile file = new QaFile(1L, "src/A.java", true, lines(200, "line"));

        CodeChunk pinned = ChunkRetriever.pin(file, 120, 130);
        assertThat(pinned.startLine()).isEqualTo(120);
        assertThat(pinned.endLine()).isEqualTo(130);
        assertThat(pinned.text()).startsWith("line 120");

        CodeChunk wide = ChunkRetriever.pin(file, 10, 190);
        assertThat(wide.endLine()).isEqualTo(69);

        CodeChunk whole = ChunkRetriever.pin(file, null, null);
        assertThat(whole.startLine()).isEqualTo(1);
        assertThat(whole.endLine()).isEqualTo(60);
        assertThat(ChunkRetriever.lineCount(file)).isEqualTo(200);
    }

    @Test
    void AC27_빈_파일은_붙일_조각이_없다() {
        QaFile empty = new QaFile(1L, "src/Empty.java", true, "");

        assertThat(ChunkRetriever.lineCount(empty)).isZero();
        assertThat(ChunkRetriever.pin(empty, null, null)).isNull();
    }

    @Test
    void AC19_긴_질문도_낱말은_30개까지만_쓴다() {
        String question =
                IntStream.range(0, 80).mapToObj(i -> "word" + i).collect(Collectors.joining(" "));
        assertThat(ChunkRetriever.terms(question, "storage")).hasSize(ChunkRetriever.MAX_TERMS);
    }
}
