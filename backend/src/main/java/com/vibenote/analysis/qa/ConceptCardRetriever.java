package com.vibenote.analysis.qa;

import com.vibenote.common.Level;
import com.vibenote.user.UserService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * 코드 조각 밖의 RAG 근거 (FR-1c AC29·AC30, 결정 10): 이 분석에 연결된 개념 카드(최대 {@value #MAX_CARDS}장)와 그 NCS 능력단위,
 * 질문한 회원 본인의 학습 기록(틀린 문항·설명 통과 흐름·수준). 카드는 질문 낱말이 이름·요약에 걸린 수로 고르고, 서랍에 연 카드는 맨 앞에 둔다. LLM을 부르지
 * 않는다.
 */
@Component
public class ConceptCardRetriever {

    static final int MAX_CARDS = 2;
    static final int MAX_NCS = 2;
    static final int SUMMARY_MAX = 200;

    private final CodeQuestionMapper mapper;
    private final UserService userService;

    public ConceptCardRetriever(CodeQuestionMapper mapper, UserService userService) {
        this.mapper = mapper;
        this.userService = userService;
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
        List<QaCard> cards = pick(mapper.findCards(analysisId, conceptId), question, conceptId);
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
        Set<String> terms = ChunkRetriever.terms(question, null);
        String raw = question == null ? "" : question.toLowerCase(Locale.ROOT);
        record Scored(QaCard card, int score) {}
        List<Scored> scored = new ArrayList<>();
        for (QaCard card : candidates) {
            if (card.id() != null && card.id().equals(conceptId)) {
                scored.add(new Scored(card, Integer.MAX_VALUE));
                continue;
            }
            String name = card.name() == null ? "" : card.name().toLowerCase(Locale.ROOT);
            String summary = card.summary() == null ? "" : card.summary().toLowerCase(Locale.ROOT);
            int score = !name.isBlank() && raw.contains(name) ? 3 : 0;
            for (String term : terms) {
                if (name.contains(term)) score += 3;
                else if (summary.contains(term)) score += 1;
            }
            if (score > 0) scored.add(new Scored(card, score));
        }
        return scored.stream()
                .sorted(Comparator.comparingInt(Scored::score).reversed())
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
