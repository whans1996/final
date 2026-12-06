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
 * 카드 확인 문항 (WP-13a G6). "다음 중 ○○을 설명한 것은?"에 그 카드 요약과 같은 분류 공개 카드 요약 3개를 보기로 낸다. 보기 고르기·순서는 (카드 id,
 * 오늘 날짜 KST)를 씨앗으로 한 결정적 섞기다 (AC11). LLM을 부르지 않고 아무것도 저장하지 않는다 (AC13).
 */
@Service
@Transactional(readOnly = true)
public class ConceptCheckService {

    static final int DISTRACTORS = 3;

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
        List<ConceptSummaryResponse> picked =
                new ArrayList<>(
                        sameCategory.subList(0, Math.min(DISTRACTORS, sameCategory.size())));
        if (picked.size() < DISTRACTORS) {
            Collections.shuffle(others, random);
            picked.addAll(others.subList(0, Math.min(DISTRACTORS - picked.size(), others.size())));
        }

        List<ConceptCheckChoiceResponse> choices = new ArrayList<>();
        choices.add(
                choice(target.getId(), target.getName(), target.getSummary(), target.getName()));
        for (ConceptSummaryResponse c : picked) {
            choices.add(choice(c.id(), c.name(), c.summary(), target.getName()));
        }
        Collections.shuffle(choices, random);
        return new ConceptCheckResponse(
                conceptId, "다음 중 '" + target.getName() + "'을 설명한 것은?", choices);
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
