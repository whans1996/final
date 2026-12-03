package com.vibenote.seedsource;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import com.vibenote.seedsource.PageFetcher.Fetch;
import com.vibenote.seedsource.SourceCheckJob.Options;
import com.vibenote.seedsource.SourceCheckJob.Summary;
import com.vibenote.seedsource.SourceCheckStore.Entry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SourceCheckJobTest {

    private static final String REF_A = "https://docs.spring.io/a.html";
    private static final String REF_B = "https://docs.spring.io/b.html";
    private static final String SECRET_PAGE_TEXT = "Page body text that must not be committed";

    @TempDir Path dir;
    private Path store;
    private Path pages;
    private final AtomicInteger llmCalls = new AtomicInteger();
    private final Map<String, String> html = new HashMap<>();
    private final List<String> log = new ArrayList<>();

    private final LlmClient llm =
            request -> {
                llmCalls.incrementAndGet();
                return new LlmResponse(
                        """
                        {"sentences":[
                          {"no":1,"verdict":"SUPPORTED","passages":[1],"reason":"단락 1"},
                          {"no":2,"verdict":"SUPPORTED","passages":[1],"reason":"단락 1"}]}
                        """,
                        "gpt-4.1-mini-2025-04-14",
                        1000,
                        50);
            };

    private final Function<String, Fetch> fetch =
            url -> {
                String key = PageFetcher.withoutFragment(url);
                String body = html.get(key);
                return body == null
                        ? new Fetch(false, 404, key, null, "HTTP 404")
                        : new Fetch(true, 200, key, body, null);
            };

    @BeforeEach
    void setUp() {
        store = dir.resolve("data/seed/source-check.json");
        pages = dir.resolve(".harness/seed-source/pages");
        html.put(REF_A, "<main><p>" + SECRET_PAGE_TEXT + " A</p></main>");
        html.put(REF_B, "<main><p>" + SECRET_PAGE_TEXT + " B</p></main>");
    }

    private static SeedCard card(String path, String reference, String summary) {
        return SeedCard.parse(
                path,
                """
                ---
                name: %s
                category: spring
                difficulty: JUNIOR
                reference: %s
                ---

                ## summary

                %s

                ## body

                - 본문 문장은 이렇게 하나 있다.

                ## example

                ```text
                x
                ```
                """
                        .formatted(path, reference, summary));
    }

    private final List<SeedCard> cards =
            List.of(
                    card("spring/a", REF_A, "카드 A의 요약 문장이다."),
                    card("spring/b", REF_B, "카드 B의 요약 문장이다."));

    private Options options() {
        return new Options(true, false, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-11-30", true);
    }

    private Summary run(List<SeedCard> cs, Options o) throws IOException {
        return new SourceCheckJob(fetch, llm, store, pages, log::add).run(cs, o);
    }

    @Test
    void AC7_판정_결과를_카드_경로별로_저장하고_페이지_본문은_넣지_않는다() throws IOException {
        Summary s = run(cards, options());

        Map<String, Entry> saved = SourceCheckStore.read(store);
        assertThat(saved).containsOnlyKeys("spring/a", "spring/b");
        Entry a = saved.get("spring/a");
        assertThat(a.reference()).isEqualTo(REF_A);
        assertThat(a.open().ok()).isTrue();
        assertThat(a.model()).isEqualTo("gpt-4.1-mini");
        assertThat(a.respondedModel()).isEqualTo("gpt-4.1-mini-2025-04-14");
        assertThat(a.promptVersion()).isEqualTo(SourceJudge.PROMPT_VERSION);
        assertThat(a.judgedAt()).isEqualTo("2026-11-30");
        assertThat(a.sentences())
                .extracting(SourceCheckStore.StoredSentence::text)
                .containsExactly("카드 A의 요약 문장이다.", "본문 문장은 이렇게 하나 있다.");
        assertThat(a.flag()).isFalse();
        assertThat(Files.readString(store, StandardCharsets.UTF_8))
                .doesNotContain(SECRET_PAGE_TEXT);
        assertThat(Files.readString(pages.resolve("spring/a.json"), StandardCharsets.UTF_8))
                .contains(SECRET_PAGE_TEXT);
        assertThat(s.judged()).isEqualTo(2);
        assertThat(s.calls()).isEqualTo(2);
        assertThat(s.inputTokens()).isEqualTo(2000);
    }

    @Test
    void AC7_같은_결과면_바이트까지_같다() throws IOException {
        run(cards, options());
        byte[] first = Files.readAllBytes(store);
        run(
                cards,
                new Options(true, true, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-11-30", true));

        assertThat(Files.readAllBytes(store)).isEqualTo(first);
        assertThat(new String(first, StandardCharsets.UTF_8)).endsWith("}\n");
    }

    @Test
    void AC7_열리지_않은_카드는_판정하지_않고_이유와_플래그를_남긴다() throws IOException {
        html.remove(REF_B);

        Summary s = run(cards, options());

        Entry b = SourceCheckStore.read(store).get("spring/b");
        assertThat(b.open().ok()).isFalse();
        assertThat(b.open().note()).isEqualTo("HTTP 404");
        assertThat(b.sentences()).isEmpty();
        assertThat(b.flag()).isTrue();
        assertThat(b.flagReasons()).containsExactly("열리지 않음: HTTP 404");
        assertThat(llmCalls.get()).isEqualTo(1);
        assertThat(s.openFailed()).isEqualTo(1);
    }

    @Test
    void AC8_카드_reference_페이지_모델_프롬프트_버전이_모두_같으면_부르지_않는다() throws IOException {
        run(cards, options());
        llmCalls.set(0);

        Summary s = run(cards, options());

        assertThat(llmCalls.get()).isZero();
        assertThat(s.kept()).isEqualTo(2);
        assertThat(log).anyMatch(l -> l.contains("판정할 카드 0장 / 그대로 둘 카드 2장 / 예상 호출 0회"));
    }

    @Test
    void AC8_카드가_바뀌면_그_카드만_다시_판정한다() throws IOException {
        run(cards, options());
        llmCalls.set(0);

        run(List.of(cards.get(0), card("spring/b", REF_B, "카드 B의 요약을 고쳤다.")), options());

        assertThat(llmCalls.get()).isEqualTo(1);
        assertThat(SourceCheckStore.read(store).get("spring/b").sentences().get(0).text())
                .isEqualTo("카드 B의 요약을 고쳤다.");
    }

    @Test
    void AC8_페이지가_바뀌면_다시_판정한다() throws IOException {
        run(cards, options());
        llmCalls.set(0);
        html.put(REF_A, "<main><p>바뀐 본문</p></main>");

        run(cards, options());

        assertThat(llmCalls.get()).isEqualTo(1);
    }

    @Test
    void AC8_모델이나_프롬프트_버전이_다르면_다시_판정한다() throws IOException {
        run(cards, options());
        llmCalls.set(0);
        run(cards, new Options(true, false, Integer.MAX_VALUE, 0, "gpt-4.1", "2026-11-30", true));
        assertThat(llmCalls.get()).isEqualTo(2);

        Map<String, Entry> saved = SourceCheckStore.read(store);
        saved.put("spring/a", saved.get("spring/a").withPromptVersion("seed-source-v0"));
        SourceCheckStore.write(store, saved);
        llmCalls.set(0);
        run(cards, new Options(true, false, Integer.MAX_VALUE, 0, "gpt-4.1", "2026-11-30", true));
        assertThat(llmCalls.get()).isEqualTo(1);
    }

    @Test
    void AC8_force면_같아도_다시_판정한다() throws IOException {
        run(cards, options());
        llmCalls.set(0);

        run(
                cards,
                new Options(true, true, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-11-30", true));

        assertThat(llmCalls.get()).isEqualTo(2);
    }

    @Test
    void AC8_limit이면_앞_N장만_판정하고_나머지는_그대로_둔다() throws IOException {
        Summary s = run(cards, new Options(true, false, 1, 0, "gpt-4.1-mini", "2026-11-30", true));

        assertThat(llmCalls.get()).isEqualTo(1);
        assertThat(SourceCheckStore.read(store)).containsOnlyKeys("spring/a");
        assertThat(s.skippedByLimit()).isEqualTo(1);
        assertThat(log).anyMatch(l -> l.contains("판정할 카드 1장") && l.contains("예상 호출 1회"));
    }

    @Test
    void AC8_judge_none이면_LLM_없이_열림만_갱신하고_페이지_해시는_그대로_둔다() throws IOException {
        run(cards, options());
        String hashBefore = SourceCheckStore.read(store).get("spring/a").pageHash();
        llmCalls.set(0);
        html.put(REF_A, "<main><p>바뀐 본문</p></main>");
        html.remove(REF_B);

        run(
                cards,
                new Options(
                        false, false, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-12-01", true));

        Map<String, Entry> saved = SourceCheckStore.read(store);
        assertThat(llmCalls.get()).isZero();
        assertThat(saved.get("spring/a").pageHash()).isEqualTo(hashBefore);
        assertThat(saved.get("spring/a").judgedAt()).isEqualTo("2026-11-30");
        assertThat(saved.get("spring/b").open().ok()).isFalse();
        assertThat(saved.get("spring/b").flagReasons()).containsExactly("열리지 않음: HTTP 404");
        assertThat(saved.get("spring/b").sentences()).hasSize(2);
    }

    @Test
    void AC8_전체_실행이면_없어진_카드의_결과를_지우고_일부_실행이면_남긴다() throws IOException {
        run(cards, options());

        run(
                List.of(cards.get(0)),
                new Options(
                        true, false, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-11-30", false));
        assertThat(SourceCheckStore.read(store)).containsOnlyKeys("spring/a", "spring/b");

        run(List.of(cards.get(0)), options());
        assertThat(SourceCheckStore.read(store)).containsOnlyKeys("spring/a");
    }

    @Test
    void AC8_judge_none은_저장된_reference와_최종_URL을_바꾸지_않는다() throws IOException {
        run(cards, options());
        html.put("https://docs.spring.io/c.html", "<main><p>새 문서</p></main>");

        run(
                List.of(
                        cards.get(0),
                        card("spring/b", "https://docs.spring.io/c.html", "카드 B의 요약 문장이다.")),
                new Options(
                        false, false, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-12-01", true));

        Entry b = SourceCheckStore.read(store).get("spring/b");
        assertThat(b.reference()).isEqualTo(REF_B);
        assertThat(b.finalUrl()).isEqualTo(REF_B);
    }

    @Test
    void AC8_reference를_바꿨는데_새_주소가_열리지_않으면_새_주소의_열림_실패로_남긴다() throws IOException {
        run(cards, options());

        run(
                List.of(
                        cards.get(0),
                        card("spring/b", "https://docs.spring.io/gone.html", "카드 B의 요약 문장이다.")),
                new Options(
                        false, false, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-12-01", true));

        Entry b = SourceCheckStore.read(store).get("spring/b");
        assertThat(b.reference()).isEqualTo("https://docs.spring.io/gone.html");
        assertThat(b.open().ok()).isFalse();
        assertThat(b.sentences()).isEmpty();
        assertThat(b.flagReasons()).containsExactly("열리지 않음: HTTP 404");
    }

    @Test
    void AC8_판정에_실패한_카드는_다음_실행에서_다시_판정한다() throws IOException {
        LlmClient failing =
                request -> {
                    llmCalls.incrementAndGet();
                    throw new IllegalStateException("GMS 429");
                };
        new SourceCheckJob(fetch, failing, store, pages, log::add).run(cards, options());
        assertThat(SourceCheckStore.read(store).get("spring/a").flagReasons().get(0))
                .startsWith("판정 실패");
        llmCalls.set(0);

        run(cards, options());

        assertThat(llmCalls.get()).isEqualTo(2);
        assertThat(SourceCheckStore.read(store).get("spring/a").flag()).isFalse();
    }

    @Test
    void AC5_고른_단락이_없으면_부르지_않고_판정_실패로_남긴다() throws IOException {
        html.put(REF_A, "<main></main>");

        Summary s = run(cards, options());

        assertThat(llmCalls.get()).isEqualTo(1);
        assertThat(SourceCheckStore.read(store).get("spring/a").flagReasons())
                .containsExactly("판정 실패: 본문 없음 (고른 단락 0개)");
        assertThat(s.failed()).isEqualTo(1);
        assertThat(log).anyMatch(l -> l.contains("예상 호출 1회"));
    }

    @Test
    void AC7_판정_단락_캐시에_판정_방식_버전과_카드_해시와_reference가_남는다() throws IOException {
        run(cards, options());

        assertThat(Files.readString(pages.resolve("spring/a.json"), StandardCharsets.UTF_8))
                .contains(SourceJudge.PROMPT_VERSION)
                .contains(SourceCheckStore.cardHash(cards.get(0)))
                .contains("\"reference\" : \"" + REF_A + "\"");
    }

    @Test
    void AC5_판정할_문장이_없는_카드는_부르지_않고_다시_돌려도_부르지_않는다() throws IOException {
        SeedCard codeOnly =
                SeedCard.parse(
                        "spring/code-only",
                        "---\nname: 코드만\ncategory: spring\ndifficulty: JUNIOR\nreference: "
                                + REF_A
                                + "\n"
                                + "---\n\n"
                                + "## summary\n\n"
                                + "```java\n"
                                + "int a;\n"
                                + "```\n\n"
                                + "## body\n\n"
                                + "## 제목만\n\n"
                                + "## example\n\n"
                                + "```text\n"
                                + "x\n"
                                + "```\n");

        run(List.of(codeOnly), options());
        run(List.of(codeOnly), options());

        assertThat(llmCalls.get()).isZero();
        assertThat(SourceCheckStore.read(store).get("spring/code-only").flagReasons())
                .containsExactly("판정 실패: 판정할 문장 없음");
    }

    @Test
    void AC8_판정한_적_없는_결과는_judge_none에서도_새_reference로_바꾼다() throws IOException {
        html.remove(REF_B);
        run(
                cards,
                new Options(
                        false, false, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-11-30", true));
        html.put("https://docs.spring.io/c.html", "<main><p>새 문서</p></main>");

        run(
                List.of(
                        cards.get(0),
                        card("spring/b", "https://docs.spring.io/c.html", "카드 B의 요약 문장이다.")),
                new Options(
                        false, false, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-12-01", true));

        Entry b = SourceCheckStore.read(store).get("spring/b");
        assertThat(b.reference()).isEqualTo("https://docs.spring.io/c.html");
        assertThat(b.open().ok()).isTrue();
        assertThat(b.flag()).isFalse();
    }

    @Test
    void AC8_판정_실패_뒤_페이지가_안_열렸다가_복구돼도_다시_판정한다() throws IOException {
        LlmClient failing =
                request -> {
                    llmCalls.incrementAndGet();
                    throw new IllegalStateException("GMS 429");
                };
        new SourceCheckJob(fetch, failing, store, pages, log::add).run(cards, options());
        String pageA = html.remove(REF_A);
        run(cards, options());
        assertThat(SourceCheckStore.read(store).get("spring/a").flagReasons())
                .contains("열리지 않음: HTTP 404")
                .anyMatch(r -> r.startsWith("판정 실패"));
        html.put(REF_A, pageA);
        llmCalls.set(0);

        run(cards, options());

        assertThat(llmCalls.get()).isEqualTo(1);
        Entry a = SourceCheckStore.read(store).get("spring/a");
        assertThat(a.sentences()).isNotEmpty();
        assertThat(a.flag()).isFalse();
    }

    // ── K-3c ──

    @Test
    void AC10_판정_방식은_seed_source_v3이고_v2_결과는_다시_판정한다() throws IOException {
        // AC3에서 v1 → v2, 2회차 나눠 판정(spec 9절)에서 v2 → v3으로 올렸다
        assertThat(SourceJudge.PROMPT_VERSION).isEqualTo("seed-source-v3");
        run(cards, options());
        Map<String, Entry> saved = SourceCheckStore.read(store);
        saved.put("spring/b", saved.get("spring/b").withPromptVersion("seed-source-v2"));
        SourceCheckStore.write(store, saved);
        llmCalls.set(0);

        run(cards, options());

        assertThat(llmCalls.get()).isEqualTo(1);
        assertThat(SourceCheckStore.read(store).get("spring/b").promptVersion())
                .isEqualTo("seed-source-v3");
    }

    @Test
    void AC10_예상_호출은_카드마다_30문장_조각_수를_더한다() throws IOException {
        StringBuilder many = new StringBuilder();
        for (int i = 1; i <= 31; i++) many.append("- 본문 문장 ").append(i).append("번은 이렇다.\n");
        SeedCard big =
                SeedCard.parse(
                        "spring/big",
                        """
                        ---
                        name: spring/big
                        category: spring
                        difficulty: JUNIOR
                        reference: %s
                        ---

                        ## summary

                        요약 문장이다.

                        ## body

                        %s
                        ## example

                        ```text
                        x
                        ```
                        """
                                .formatted(REF_A, many));
        assertThat(SentenceSplitter.split(big)).hasSizeGreaterThan(30);

        run(List.of(big, cards.get(1)), options());

        assertThat(log).anyMatch(l -> l.contains("판정할 카드 2장") && l.contains("예상 호출 3회"));
    }

    @Test
    void AC4_페이지를_받으면_추출_단락_글자_수_합계를_open에_남긴다() throws IOException {
        html.put(REF_A, "<main><p>12345</p><p>678</p></main>");

        run(cards, options());

        Map<String, Entry> saved = SourceCheckStore.read(store);
        assertThat(saved.get("spring/a").open().chars()).isEqualTo(8);
        // REF_B 본문은 SECRET_PAGE_TEXT(41자) + " B"
        assertThat(saved.get("spring/b").open().chars()).isEqualTo(43);
    }

    @Test
    void AC4_judge_none에서도_chars를_남기고_열림_실패면_null이다() throws IOException {
        html.put(REF_A, "<main><p>12345</p></main>");
        html.remove(REF_B);

        run(
                cards,
                new Options(
                        false, false, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-12-01", true));

        Map<String, Entry> saved = SourceCheckStore.read(store);
        assertThat(llmCalls.get()).isZero();
        assertThat(saved.get("spring/a").open().chars()).isEqualTo(5);
        assertThat(saved.get("spring/b").open().chars()).isNull();
        assertThat(Files.readString(store)).contains("\"chars\" : 5").contains("\"chars\" : null");
    }

    @Test
    void AC4_판정한_결과를_judge_none으로_다시_열면_chars를_새_페이지_값으로_바꾼다() throws IOException {
        run(cards, options());
        html.put(REF_A, "<main><p>123</p></main>");

        run(
                cards,
                new Options(
                        false, false, Integer.MAX_VALUE, 0, "gpt-4.1-mini", "2026-12-01", true));

        assertThat(SourceCheckStore.read(store).get("spring/a").open().chars()).isEqualTo(3);
    }

    @Test
    void AC4_chars가_없는_옛_결과도_읽고_null로_둔다() throws IOException {
        Files.createDirectories(store.getParent());
        Files.writeString(
                store,
                """
                {"version":1,"cards":{"spring/a":{"reference":"%s","finalUrl":"%s",
                  "open":{"ok":true,"status":200,"note":null},"sentences":[],"flag":false,"flagReasons":[]}}}
                """
                        .formatted(REF_A, REF_A));

        assertThat(SourceCheckStore.read(store).get("spring/a").open().chars()).isNull();
    }

    @Test
    void K3d_AC5_저장본으로_열면_open_via가_saved로_남고_직접_받으면_없다() throws IOException {
        Function<String, Fetch> savedForA =
                url -> {
                    Fetch f = fetch.apply(url);
                    return PageFetcher.withoutFragment(url).equals(REF_A)
                            ? new Fetch(true, 403, f.finalUrl(), f.html(), null, "saved")
                            : f;
                };

        new SourceCheckJob(savedForA, llm, store, pages, log::add)
                .run(
                        cards,
                        new Options(
                                false,
                                false,
                                Integer.MAX_VALUE,
                                0,
                                "gpt-4.1-mini",
                                "2026-12-03",
                                true));

        Map<String, Entry> saved = SourceCheckStore.read(store);
        assertThat(saved.get("spring/a").open().via()).isEqualTo("saved");
        assertThat(saved.get("spring/a").open().ok()).isTrue();
        assertThat(saved.get("spring/b").open().via()).isNull();
        assertThat(Files.readString(store)).contains("\"via\" : \"saved\"");
    }

    @Test
    void K3d_AC6_카드를_준_순서대로_limit장만_판정하고_모델_이름과_토큰_합계를_남긴다() throws IOException {
        Summary r =
                run(
                        List.of(cards.get(1), cards.get(0)),
                        new Options(
                                true, false, 1, 0, "gemini-3.5-flash-lite", "2026-12-03", false));

        Map<String, Entry> saved = SourceCheckStore.read(store);
        assertThat(saved).containsOnlyKeys("spring/b");
        assertThat(saved.get("spring/b").model()).isEqualTo("gemini-3.5-flash-lite");
        assertThat(r.judged()).isEqualTo(1);
        assertThat(r.skippedByLimit()).isEqualTo(1);
        assertThat(r.calls()).isEqualTo(llmCalls.get());
        assertThat(r.inputTokens()).isEqualTo(1000L * llmCalls.get());
        assertThat(r.outputTokens()).isEqualTo(50L * llmCalls.get());
    }

    @Test
    void K3d_AC5_via가_없는_옛_결과도_읽는다() throws IOException {
        run(cards, options());

        assertThat(SourceCheckStore.read(store).get("spring/a").open().via()).isNull();
        assertThat(Files.readString(store)).doesNotContain("\"via\"");
    }

    @Test
    void AC11_카드_해시가_Node와_같다() throws IOException {
        Path file = Path.of("src/test/resources/seedsource/hash-card.md");
        SeedCard c =
                SeedCard.parse("spring/hash-card", Files.readString(file, StandardCharsets.UTF_8));

        // scripts/test/seed-check.test.mjs AC11과 같은 상수
        assertThat(SourceCheckStore.cardHash(c)).isEqualTo("9866526a3a32bdd9");
    }
}
