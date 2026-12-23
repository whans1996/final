package com.vibenote.seedsource;

import com.vibenote.llm.LlmClient;
import com.vibenote.seedsource.PageExtractor.Page;
import com.vibenote.seedsource.PageFetcher.Fetch;
import com.vibenote.seedsource.PassageSelector.Passage;
import com.vibenote.seedsource.SentenceSplitter.Sentence;
import com.vibenote.seedsource.SourceCheckStore.Entry;
import com.vibenote.seedsource.SourceCheckStore.Open;
import com.vibenote.seedsource.SourceCheckStore.StoredSentence;
import com.vibenote.seedsource.SourceJudge.Judgement;
import com.vibenote.seedsource.SourceJudge.Verdict;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * 카드마다 페이지를 받고(AC2) 본문을 뽑아(AC3) 단락을 고른 뒤(AC4) 필요한 카드만 판정해(AC5·AC6) 결과를 저장한다(AC7·AC8). 먼저 모든 페이지를 받아
 * "판정할 카드 / 그대로 둘 카드 / 예상 호출"을 알리고 나서 LLM을 부른다.
 */
final class SourceCheckJob {

    /**
     * @param judge false면 LLM 없이 열림만 갱신한다 ({@code -Pjudge=none})
     * @param force 같아도 다시 판정한다
     * @param limit 판정할 최대 카드 수
     * @param pauseMs 판정 호출 사이 대기
     * @param model 요청할 모델 (설정값)
     * @param today 판정일 (KST, YYYY-MM-DD)
     * @param prune 전체 실행이면 true: 없어진 카드의 결과를 지운다
     */
    record Options(
            boolean judge,
            boolean force,
            int limit,
            long pauseMs,
            String model,
            String today,
            boolean prune) {}

    record Summary(
            int judged,
            int kept,
            int skippedByLimit,
            int openFailed,
            int failed,
            int flagged,
            int calls,
            int inputTokens,
            int outputTokens) {}

    /** 판정 실패 플래그 이유의 머리말 (SourceJudge.flagReasons) */
    private static final String FAILED = "판정 실패";

    private enum Action {
        JUDGE,
        KEEP,
        SKIP_LIMIT,
        OPEN_FAILED,
        OPEN_ONLY
    }

    private record Prepared(
            SeedCard card,
            Fetch fetch,
            String openNote,
            String cardHash,
            String pageHash,
            Integer chars,
            List<Sentence> sentences,
            List<Passage> passages) {}

    private final Function<String, Fetch> fetch;
    private final SourceJudge judge;
    private final Path store;
    private final Path pages;
    private final Consumer<String> log;

    SourceCheckJob(
            Function<String, Fetch> fetch,
            LlmClient llm,
            Path store,
            Path pages,
            Consumer<String> log) {
        this.fetch = fetch;
        this.judge = llm == null ? null : new SourceJudge(llm);
        this.store = store;
        this.pages = pages;
        this.log = log;
    }

    Summary run(List<SeedCard> cards, Options o) throws IOException {
        Map<String, Entry> stored = SourceCheckStore.read(store);
        Map<String, Entry> next = new TreeMap<>(stored);
        if (o.prune()) {
            next.clear();
            for (SeedCard c : cards) {
                if (stored.containsKey(c.path())) next.put(c.path(), stored.get(c.path()));
            }
        }

        List<Prepared> prepared = new ArrayList<>();
        Map<Prepared, Action> actions = new LinkedHashMap<>();
        int toJudge = 0;
        for (SeedCard c : cards) {
            Prepared p = prepare(c);
            prepared.add(p);
            Entry old = stored.get(c.path());
            Action a;
            if (!p.fetch().ok()) a = Action.OPEN_FAILED;
            else if (!o.judge()) a = Action.OPEN_ONLY;
            else if (!o.force() && upToDate(old, p, o)) a = Action.KEEP;
            else if (toJudge >= o.limit()) a = Action.SKIP_LIMIT;
            else {
                a = Action.JUDGE;
                toJudge++;
            }
            actions.put(p, a);
        }
        long openFailed = actions.values().stream().filter(a -> a == Action.OPEN_FAILED).count();
        // 판정할 문장이나 고른 단락이 0개인 카드는 부르지 않는다 (결과가 비거나 늘 근거 없음이라 크레딧만 쓴다)
        // 예상 호출 = 카드마다 30문장 조각 수의 합 (K-3c 2회차 나눠 판정. 재시도 제외)
        int expectedCalls =
                actions.entrySet().stream()
                        .filter(e -> e.getValue() == Action.JUDGE && noInput(e.getKey()) == null)
                        .mapToInt(e -> SourceJudge.chunkCount(e.getKey().sentences().size()))
                        .sum();
        log.accept(
                "판정할 카드 %d장 / 그대로 둘 카드 %d장 / 예상 호출 %d회 (열리지 않음 %d장)"
                        .formatted(toJudge, cards.size() - toJudge, expectedCalls, openFailed));

        int judged = 0;
        int kept = 0;
        int skipped = 0;
        int failed = 0;
        int calls = 0;
        int in = 0;
        int out = 0;
        int index = 0;
        for (Prepared p : prepared) {
            index++;
            String key = p.card().path();
            Entry old = stored.get(key);
            Action a = actions.get(p);
            switch (a) {
                case JUDGE -> {
                    Judgement j;
                    if (noInput(p) != null) {
                        j = Judgement.failed(noInput(p), 0);
                    } else {
                        if (calls > 0 && o.pauseMs() > 0) pause(o.pauseMs());
                        j =
                                judge.judge(
                                        p.card(),
                                        p.sentences(),
                                        p.passages(),
                                        () -> {
                                            if (o.pauseMs() > 0) pause(o.pauseMs());
                                        });
                    }
                    judged++;
                    calls += j.calls();
                    in += j.inputTokens();
                    out += j.outputTokens();
                    if (j.failure() != null) failed++;
                    Entry e = judged(p, j, o);
                    next.put(key, e);
                    log.accept(
                            "[%d/%d] %s 판정%s"
                                    .formatted(
                                            index,
                                            cards.size(),
                                            key,
                                            e.flag()
                                                    ? " 🚩 " + String.join(", ", e.flagReasons())
                                                    : ""));
                }
                case KEEP -> {
                    kept++;
                    next.put(key, reopened(old, p));
                }
                case SKIP_LIMIT -> skipped++;
                case OPEN_FAILED -> {
                    Entry e =
                            old != null
                                    ? reopened(old, p)
                                    : empty(p, List.of("열리지 않음: " + p.fetch().note()));
                    next.put(key, e);
                    log.accept(
                            "[%d/%d] %s 열리지 않음: %s"
                                    .formatted(index, cards.size(), key, p.fetch().note()));
                }
                case OPEN_ONLY ->
                        next.put(key, old != null ? reopened(old, p) : empty(p, List.of()));
            }
        }
        SourceCheckStore.write(store, next);
        int flagged = 0;
        for (SeedCard c : cards) {
            Entry e = next.get(c.path());
            if (e != null && e.flag()) flagged++;
        }
        return new Summary(
                judged, kept, skipped, (int) openFailed, failed, flagged, calls, in, out);
    }

    private Prepared prepare(SeedCard card) throws IOException {
        Fetch f = fetch.apply(card.reference());
        List<Sentence> sentences = SentenceSplitter.split(card);
        String cardHash = SourceCheckStore.cardHash(card);
        if (!f.ok())
            return new Prepared(card, f, f.note(), cardHash, null, null, sentences, List.of());
        Page page = PageExtractor.extract(f.html(), PageFetcher.fragment(card.reference()));
        String pageHash = SourceCheckStore.hash(page.text());
        List<Passage> passages =
                PassageSelector.select(page, sentences, PassageSelector.DEFAULT_LIMIT);
        // 추출 단락 글자 수 합계 (K-3c AC4). seed-check가 3,000자 미만을 "개요 페이지일 수 있음"으로 알린다
        int chars = page.paragraphs().stream().mapToInt(String::length).sum();
        String note = page.shortText() ? "본문이 짧음 (스크립트 렌더 페이지일 수 있음)" : null;
        writePassages(card, f, pageHash, note, passages);
        return new Prepared(card, f, note, cardHash, pageHash, chars, sentences, passages);
    }

    /** 보고서의 근거 발췌용 캐시 (.harness, 커밋하지 않음) */
    private void writePassages(
            SeedCard card, Fetch f, String pageHash, String note, List<Passage> passages)
            throws IOException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reference", card.reference());
        m.put("finalUrl", f.finalUrl());
        m.put("pageHash", pageHash);
        m.put("note", note);
        // 단락 번호는 추출·고르기 방식에 따른다. 보고서는 판정 때와 버전·페이지 해시가 같을 때만 발췌로 쓴다
        m.put("promptVersion", SourceJudge.PROMPT_VERSION);
        m.put("cardHash", SourceCheckStore.cardHash(card));
        List<Object> list = new ArrayList<>();
        for (Passage p : passages) {
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("no", p.no());
            pm.put("index", p.index());
            pm.put("text", p.text());
            list.add(pm);
        }
        m.put("passages", list);
        SourceCheckStore.writeJson(pages.resolve(card.path() + ".json"), m);
    }

    private static boolean upToDate(Entry old, Prepared p, Options o) {
        return old != null
                && old.cardHash() != null
                // 판정 실패(일시적인 429·타임아웃 등)는 다음 실행에서 다시 판정한다 (판정할 문장·단락이 없어 실패한 카드는 부르지 않으니 비용 없음)
                && old.flagReasons().stream().noneMatch(r -> r.startsWith(FAILED))
                // 성공한 판정만 그대로 둔다: 문장이 없으면(판정 실패 이유가 다른 이유로 덮였어도) 다시 판정한다.
                // 판정할 문장이 0개인 카드는 noInput으로 부르지 않으니 비용이 없다 (Codex P1)
                && !old.sentences().isEmpty()
                && Objects.equals(old.cardHash(), p.cardHash())
                && Objects.equals(old.reference(), p.card().reference())
                && Objects.equals(old.pageHash(), p.pageHash())
                && Objects.equals(old.model(), o.model())
                && Objects.equals(old.promptVersion(), SourceJudge.PROMPT_VERSION);
    }

    private static Open open(Prepared p) {
        Fetch f = p.fetch();
        return new Open(
                f.ok(), f.status() == 0 ? null : f.status(), p.openNote(), p.chars(), f.via());
    }

    private static Entry judged(Prepared p, Judgement j, Options o) {
        List<StoredSentence> sentences = new ArrayList<>();
        if (j.failure() == null) {
            for (Verdict v : j.verdicts()) {
                Sentence s = p.sentences().get(v.no() - 1);
                sentences.add(
                        new StoredSentence(
                                s.section(),
                                s.no(),
                                s.text(),
                                v.verdict(),
                                v.passages(),
                                v.reason()));
            }
        }
        List<String> reasons = SourceJudge.flagReasons(true, null, j);
        return new Entry(
                p.card().reference(),
                p.fetch().finalUrl(),
                open(p),
                p.cardHash(),
                p.pageHash(),
                o.model(),
                j.model(),
                SourceJudge.PROMPT_VERSION,
                o.today(),
                List.copyOf(sentences),
                !reasons.isEmpty(),
                reasons);
    }

    /** 부르지 않을 이유 (판정할 문장·고른 단락이 없음). 부를 수 있으면 null */
    private static String noInput(Prepared p) {
        if (p.sentences().isEmpty()) return "판정할 문장 없음";
        if (p.passages().isEmpty()) return "본문 없음 (고른 단락 0개)";
        return null;
    }

    /** 이전 판정은 그대로 두고 열림 결과와 그에 따른 플래그 이유만 바꾼다 */
    private static Entry reopened(Entry old, Prepared p) {
        boolean moved = !Objects.equals(old.reference(), p.card().reference());
        if (old.cardHash() == null) {
            // 판정한 적 없는 결과(열림만 확인)는 지킬 판정이 없으니 지금 reference로 새로 쓴다
            return empty(p, p.fetch().ok() ? List.of() : List.of("열리지 않음: " + p.fetch().note()));
        }
        if (moved && !p.fetch().ok()) {
            // 새 reference가 열리지 않으면 옛 reference로 한 판정은 의미가 없다 → 새 주소의 열림 실패로 남긴다
            return empty(p, List.of("열리지 않음: " + p.fetch().note()));
        }
        List<String> reasons;
        if (!p.fetch().ok()) {
            // 판정 실패 이유는 열림 실패와 별개로 남긴다 (페이지가 복구되면 다시 판정해야 한다는 표시)
            List<String> r = new ArrayList<>();
            r.add("열리지 않음: " + p.fetch().note());
            old.flagReasons().stream().filter(x -> x.startsWith(FAILED)).forEach(r::add);
            reasons = List.copyOf(r);
        } else if (!old.sentences().isEmpty()) {
            List<Verdict> verdicts = new ArrayList<>();
            for (StoredSentence s : old.sentences()) {
                verdicts.add(new Verdict(s.no(), s.verdict(), s.passages(), s.reason()));
            }
            reasons =
                    SourceJudge.flagReasons(
                            true, null, new Judgement(verdicts, null, null, 0, 0, 0));
        } else {
            reasons = old.flagReasons().stream().filter(r -> !r.startsWith("열리지 않음")).toList();
        }
        // reference·최종 URL은 판정 때 값 그대로 둔다. reference가 바뀌었으면 보고서가 "판정 낡음"으로 알린다
        return old.withOpen(open(p), reasons);
    }

    private static Entry empty(Prepared p, List<String> reasons) {
        return new Entry(
                p.card().reference(),
                p.fetch().finalUrl(),
                open(p),
                null,
                null,
                null,
                null,
                null,
                null,
                List.of(),
                !reasons.isEmpty(),
                reasons);
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
