package com.vibenote.seedsource;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.seedsource.PageExtractor.Page;
import com.vibenote.seedsource.PassageSelector.Passage;
import com.vibenote.seedsource.SentenceSplitter.Sentence;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PassageSelectorTest {

    private static final List<Sentence> SENTENCES =
            List.of(
                    new Sentence("summary", 1, "@Transactional은 rollbackFor 속성으로 롤백할 예외를 정한다."),
                    new Sentence("body", 2, "propagation 속성은 전파 방식을 정한다."));

    private static String filler(int n, char c) {
        return String.valueOf(c).repeat(n);
    }

    @Test
    void AC4_단락_합계가_상한_이하면_전부_원래_순서로_번호를_붙인다() {
        Page page = new Page(List.of("첫 단락", "둘째 단락", "셋째 단락"), List.of(), false);

        List<Passage> passages = PassageSelector.select(page, SENTENCES, 12_000);

        assertThat(passages)
                .extracting(Passage::no, Passage::index, Passage::text)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(1, 0, "첫 단락"),
                        org.assertj.core.groups.Tuple.tuple(2, 1, "둘째 단락"),
                        org.assertj.core.groups.Tuple.tuple(3, 2, "셋째 단락"));
    }

    @Test
    void AC4_넘으면_첫_단락과_조각_절을_먼저_넣고_겹치는_단어가_많은_순으로_채운다() {
        List<String> paragraphs = new ArrayList<>();
        paragraphs.add("Declarative transaction management " + filler(3_000, 'x')); // 0 첫 단락
        paragraphs.add("unrelated text about logging " + filler(3_000, 'y')); // 1 겹침 없음 → 넣지 않음
        paragraphs.add(
                "The rollbackFor attribute of @Transactional " + filler(3_000, 'z')); // 2 겹침 2
        paragraphs.add("propagation settings " + filler(4_000, 'w')); // 3 겹침 1, 2 뒤에는 자리가 없음
        paragraphs.add("fragment section " + filler(2_000, 'v')); // 4 조각 절
        paragraphs.add("more unrelated words " + filler(3_000, 'u')); // 5 겹침 없음
        Page page = new Page(paragraphs, List.of(4), false);

        List<Passage> passages = PassageSelector.select(page, SENTENCES, 12_000);

        assertThat(passages).extracting(Passage::index).containsExactly(0, 2, 4);
        assertThat(passages).extracting(Passage::no).containsExactly(1, 2, 3);
        assertThat(passages.stream().mapToInt(p -> p.text().length()).sum())
                .isLessThanOrEqualTo(12_000);
    }

    @Test
    void AC4_자리가_남으면_더_작은_단락으로_계속_채운다() {
        List<String> paragraphs =
                List.of(
                        "intro " + filler(5_000, 'a'), // 0
                        "rollbackFor propagation " + filler(8_000, 'b'), // 1 겹침 2, 너무 큼
                        "propagation " + filler(1_000, 'c')); // 2 겹침 1
        Page page = new Page(paragraphs, List.of(), false);

        assertThat(PassageSelector.select(page, SENTENCES, 12_000))
                .extracting(Passage::index)
                .containsExactly(0, 2);
    }

    @Test
    void AC4_한글은_2글자_조각으로_겹침을_센다() {
        List<String> paragraphs =
                List.of(
                        "머리 " + filler(6_000, 'a'),
                        "전파 방식은 이렇게 정한다 " + filler(3_000, 'b'),
                        "무관한 내용 " + filler(3_000, 'c'));
        Page page = new Page(paragraphs, List.of(), false);

        assertThat(PassageSelector.select(page, SENTENCES, 12_000))
                .extracting(Passage::index)
                .containsExactly(0, 1);
    }

    @Test
    void AC4_같은_입력이면_같은_결과다() {
        List<String> paragraphs = new ArrayList<>();
        for (int i = 0; i < 30; i++)
            paragraphs.add("propagation 단락 " + i + " " + filler(1_000, 'q'));
        Page page = new Page(paragraphs, List.of(), false);

        assertThat(PassageSelector.select(page, SENTENCES, 12_000))
                .isEqualTo(PassageSelector.select(page, SENTENCES, 12_000));
    }
}
