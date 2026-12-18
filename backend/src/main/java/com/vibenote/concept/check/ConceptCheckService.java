package com.vibenote.concept.check;

import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.check.dto.ConceptCheckChoiceResponse;
import com.vibenote.concept.check.dto.ConceptCheckResponse;
import com.vibenote.concept.domain.Concept;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 카드 확인 문항 (WP-13a G6). "다음 중 ○○을 설명한 것은?"에 그 카드 요약(UX-1: 주니어 요약 먼저)과 같은 분류 공개 카드 요약 3개를 보기로 낸다. 보기
 * 고르기·순서는 (카드 id, 오늘 날짜 KST)를 씨앗으로 한 결정적 섞기다 (AC11). LLM을 부르지 않고 아무것도 저장하지 않는다 (AC13).
 */
@Service
@Transactional(readOnly = true)
public class ConceptCheckService {

    static final int DISTRACTORS = 3;

    /** 보기 하나에 허용하는 가림 글자(○○) 수 (UX-1, AU-1 AC53). 넘으면 무엇을 설명하는지 읽을 수 없다 */
    static final int MAX_MASKS = 3;

    private final ConceptQueryService conceptQueryService;
    private final Clock clock;

    public ConceptCheckService(ConceptQueryService conceptQueryService, Clock clock) {
        this.conceptQueryService = conceptQueryService;
        this.clock = clock;
    }

    public ConceptCheckResponse get(long conceptId) {
        Concept target = conceptQueryService.getPublished(conceptId);
        Random random = new Random(seed(conceptId, LocalDate.now(clock)));

        List<ConceptSummaryResponse> sameCategory = new ArrayList<>();
        List<ConceptSummaryResponse> others = new ArrayList<>();
        for (ConceptSummaryResponse c : conceptQueryService.findAllPublishedSummaries()) {
            if (c.id() == conceptId) continue;
            (c.category().equals(target.getCategory()) ? sameCategory : others).add(c);
        }
        Collections.shuffle(sameCategory, random);
        Collections.shuffle(others, random);
        List<ConceptSummaryResponse> candidates = new ArrayList<>(sameCategory);
        candidates.addAll(others);

        List<ConceptCheckChoiceResponse> choices = new ArrayList<>();
        choices.add(answerChoice(target));
        // UX-1 (AU-1 AC53): 가림 글자가 너무 많아 읽을 수 없는 보기는 빼고 다음 후보 카드로 채운다
        for (ConceptSummaryResponse c : candidates) {
            if (choices.size() > DISTRACTORS) break;
            ConceptCheckChoiceResponse choice =
                    choice(c.id(), c.name(), c.summary(), target.getName());
            if (masks(choice.text()) <= MAX_MASKS) choices.add(choice);
        }
        Collections.shuffle(choices, random);
        return new ConceptCheckResponse(
                conceptId, "다음 중 '" + target.getName() + "'을 설명한 것은?", choices);
    }

    /**
     * 정답 보기 (UX-1, AU-1 AC53). 카드 상세 맨 위에 요약(summary)이 그대로 보이므로 정답 글은 주니어·숙련 요약을 먼저 쓴다. 가림 글자가 가장
     * 적은 글을 고르고, 다른 글이 없으면 요약을 쓴다.
     */
    private static ConceptCheckChoiceResponse answerChoice(Concept target) {
        ConceptCheckChoiceResponse best = null;
        for (String text :
                new String[] {
                    target.getSummaryJunior(), target.getSummarySenior(), target.getSummary()
                }) {
            if (text == null || text.isBlank()) continue;
            ConceptCheckChoiceResponse c =
                    choice(target.getId(), target.getName(), text, target.getName());
            if (best == null || masks(c.text()) < masks(best.text())) best = c;
            if (masks(c.text()) <= MAX_MASKS) return c;
        }
        return best != null
                ? best
                : choice(target.getId(), target.getName(), target.getSummary(), target.getName());
    }

    static int masks(String text) {
        if (text == null) return 0;
        int n = 0;
        for (int i = text.indexOf(ConceptCheckMasker.MASK);
                i >= 0;
                i = text.indexOf(ConceptCheckMasker.MASK, i + ConceptCheckMasker.MASK.length())) {
            n++;
        }
        return n;
    }

    private static ConceptCheckChoiceResponse choice(
            long id, String name, String summary, String targetName) {
        return new ConceptCheckChoiceResponse(
                id, name, ConceptCheckMasker.mask(summary, name, targetName));
    }

    /** 같은 카드·같은 날이면 같은 씨앗. 날이 바뀌면 달라진다. */
    static long seed(long conceptId, LocalDate date) {
        return conceptId * 1_000_003L + date.toEpochDay();
    }
}
