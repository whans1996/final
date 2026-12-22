package com.vibenote.analysis.qa;

import com.vibenote.common.Level;
import com.vibenote.user.UserService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 코드 조각 밖의 RAG 근거 (FR-1c AC29·AC30, 결정 10): 이 분석에 연결된 개념 카드(최대 {@value #MAX_CARDS}장)와 그 NCS 능력단위,
 * 질문한 회원 본인의 학습 기록(틀린 문항·설명 통과 흐름·수준). 카드는 질문 낱말이 이름·요약에 걸린 수로 고르고, 서랍에 연 카드는 맨 앞에 둔다. LLM을 부르지
 * 않는다.
 *
 * <p>AC40 (이슈 586): 임베딩을 쓸 수 있으면 질문과 카드 글의 유사도({@link CardEmbeddingRanker})로 다시 줄 세워, 낱말이 안 겹쳐도 뜻이
 * 가까운 카드를 고른다. mock·키 없음·실패면 낱말 점수만 쓴다 (결정적). 임베딩을 부르므로 트랜잭션 밖에서 부른다.
 */
@Component
public class ConceptCardRetriever {

    static final int MAX_CARDS = 2;
    static final int MAX_NCS = 2;
    static final int SUMMARY_MAX = 200;

    private final CodeQuestionMapper mapper;
    private final UserService userService;
    private final CardEmbeddingRanker ranker;
    private final double minSimilarity;

    public ConceptCardRetriever(
            CodeQuestionMapper mapper,
            UserService userService,
            CardEmbeddingRanker ranker,
            @Value("${qa.card-min-similarity:0.65}") double minSimilarity) {
        this.mapper = mapper;
        this.userService = userService;
        this.ranker = ranker;
        this.minSimilarity = minSimilarity;
    }

    /** 프롬프트와 출처에 쓸 지식. 카드·기록이 없으면 빈 목록과 null 요약. */
    record Knowledge(
            List<QaCard> cards, List<String> ncsNames, List<QaRecordRow> record, Level level) {

        /** 출처에 붙일 카드·NCS·기록 (코드 출처 뒤에 붙는다). */
        List<Citation> citations() {
            List<Citation> out = new ArrayList<>();
            cards.forEach(c -> out.add(Citation.card(c.id(), c.name())));
            ncsNames.forEach(n -> out.add(Citation.ncs(n)));
            if (!record.isEmpty()) out.add(Citation.record(recordSummary(record)));
            return out;
        }
    }

    Knowledge find(long analysisId, long userId, String question, Long conceptId) {
        List<QaCard> candidates = mapper.findCards(analysisId, conceptId);
        // 서랍에 연 카드는 유사도와 상관없이 맨 앞이라 임베딩하지 않는다 (AC40)
        List<QaCard> rankable =
                candidates.stream()
                        .filter(c -> c.id() != null && !c.id().equals(conceptId))
                        .toList();
        Map<Long, Double> similarity = ranker.similarities(question, rankable, userId, analysisId);
        List<QaCard> cards = pick(candidates, question, conceptId, similarity, minSimilarity);
        Set<String> ncs = new LinkedHashSet<>();
        for (QaCard card : cards) {
            if (card.ncsNames() == null) continue;
            for (String name : card.ncsNames().split("\n")) {
                if (!name.isBlank() && ncs.size() < MAX_NCS) ncs.add(name.strip());
            }
        }
        return new Knowledge(
                cards,
                List.copyOf(ncs),
                mapper.findRecord(analysisId, userId),
                userService.findActiveLevel(userId));
    }

    /** 서랍에 연 카드 먼저, 나머지는 질문 낱말이 이름(3점)·요약(1점)에 걸린 점수 순. 0점은 버린다. */
    static List<QaCard> pick(List<QaCard> candidates, String question, Long conceptId) {
        return pick(candidates, question, conceptId, Map.of(), 1);
    }

    /**
     * AC40: 유사도가 있으면 서랍에 연 카드 먼저, 나머지는 유사도 높은 순(같거나 없으면 낱말 점수 순). 낱말 점수가 0이어도 유사도가 {@code
     * minSimilarity} 이상이면 고르고, 낱말이 걸린 카드는 유사도가 낮아도 남긴다. 유사도가 비어 있으면 낱말 점수만 본다.
     *
     * @param similarity 카드 id → 질문과의 유사도 ({@link CardEmbeddingRanker#similarities}, 없는 카드는 낱말 점수만)
     */
    static List<QaCard> pick(
            List<QaCard> candidates,
            String question,
            Long conceptId,
            Map<Long, Double> similarity,
            double minSimilarity) {
        Set<String> terms = ChunkRetriever.terms(question, null);
        String raw = question == null ? "" : question.toLowerCase(Locale.ROOT);
        record Scored(QaCard card, boolean opened, double similarity, int score) {}
        List<Scored> scored = new ArrayList<>();
        for (QaCard card : candidates) {
            if (card.id() != null && card.id().equals(conceptId)) {
                scored.add(new Scored(card, true, 0, 0));
                continue;
            }
            String name = card.name() == null ? "" : card.name().toLowerCase(Locale.ROOT);
            String summary = card.summary() == null ? "" : card.summary().toLowerCase(Locale.ROOT);
            int score = !name.isBlank() && raw.contains(name) ? 3 : 0;
            for (String term : terms) {
                if (name.contains(term)) score += 3;
                else if (summary.contains(term)) score += 1;
            }
            Double close = card.id() == null ? null : similarity.get(card.id());
            if (score > 0 || (close != null && close >= minSimilarity)) {
                // 유사도를 모르는 카드(이번에 임베딩하지 못함)는 유사도를 아는 카드 뒤에 낱말 점수 순으로
                scored.add(new Scored(card, false, close == null ? -1 : close, score));
            }
        }
        return scored.stream()
                .sorted(
                        Comparator.comparing(Scored::opened)
                                .reversed()
                                .thenComparing(
                                        Comparator.comparingDouble(Scored::similarity).reversed())
                                .thenComparing(Comparator.comparingInt(Scored::score).reversed()))
                .limit(MAX_CARDS)
                .map(Scored::card)
                .toList();
    }

    /** 프롬프트 {@code {{cards}}}: 카드 이름·요약·NCS. 없으면 {@code (없음)}. */
    static String cardsPrompt(Knowledge k) {
        if (k.cards().isEmpty()) return "(없음)";
        StringBuilder out = new StringBuilder();
        for (QaCard c : k.cards()) {
            String summary = c.summary() == null ? "" : c.summary().replace('\n', ' ').strip();
            if (summary.length() > SUMMARY_MAX) summary = summary.substring(0, SUMMARY_MAX);
            out.append("- ")
                    .append(QaPrompts.text(c.name()))
                    .append(": ")
                    .append(QaPrompts.text(summary));
            if (c.ncsNames() != null && !c.ncsNames().isBlank()) {
                out.append(" (NCS: ")
                        .append(QaPrompts.text(String.join(", ", c.ncsNames().split("\n"))))
                        .append(')');
            }
            out.append('\n');
        }
        return out.toString().strip();
    }

    /** 프롬프트 {@code {{record}}}: 질문한 회원 본인의 수준·틀린 문항·설명 통과 흐름. */
    static String recordPrompt(Knowledge k) {
        StringBuilder out = new StringBuilder("- 내 수준: ").append(label(k.level())).append('\n');
        for (QaRecordRow r : k.record()) {
            out.append("WRONG".equals(r.kind()) ? "- 틀린 문항: " : "- 설명 통과 흐름: ")
                    .append(QaPrompts.text(oneLine(r.text())))
                    .append('\n');
        }
        return out.toString().strip();
    }

    static String recordSummary(List<QaRecordRow> record) {
        long wrong = record.stream().filter(r -> "WRONG".equals(r.kind())).count();
        long passed = record.size() - wrong;
        List<String> parts = new ArrayList<>();
        if (wrong > 0) parts.add("틀린 문항 " + wrong + "개");
        if (passed > 0) parts.add("설명 통과 흐름 " + passed + "개");
        return "내 학습 기록: " + String.join(" · ", parts);
    }

    private static String oneLine(String text) {
        String line = text == null ? "" : text.replace('\n', ' ').strip();
        return line.length() > SUMMARY_MAX ? line.substring(0, SUMMARY_MAX) : line;
    }

    private static String label(Level level) {
        if (level == null) return "입문";
        return switch (level) {
            case BEGINNER -> "입문";
            case JUNIOR -> "주니어";
            case SENIOR -> "숙련";
        };
    }
}
