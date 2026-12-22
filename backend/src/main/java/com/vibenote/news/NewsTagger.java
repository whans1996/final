package com.vibenote.news;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * 뉴스 제목에 시드 개념 카드를 붙인다 (FR-1f AC74, {@code NEWS_TAG}). 한 번에 제목 {@code tagBatch}개(기본 20)를 호출 1회로
 * 보내고, 외부 AI에는 제목만 보낸다 (DS-13 라이선스 칸). 개념 키는 공개 카드 이름이고 목록 밖 키는 버린다.
 *
 * <p>LLM이 실패하면(비상 스위치·하루 상한·형식 오류) 그대로 두고 다음 수집 때 다시 붙인다. {@code @Transactional} 안에서 부르지 않는다.
 */
@Component
public class NewsTagger {

    private static final Logger log = LoggerFactory.getLogger(NewsTagger.class);

    /** 글 하나에 붙일 개념 수 상한. */
    static final int MAX_KEYS = 3;

    private final LlmClient llm;
    private final PromptTemplates templates;
    private final ConceptQueryService conceptQueryService;
    private final NewsMapper newsMapper;
    private final NewsProperties props;

    public NewsTagger(
            LlmClient llm,
            PromptTemplates templates,
            ConceptQueryService conceptQueryService,
            NewsMapper newsMapper,
            NewsProperties props) {
        this.llm = llm;
        this.templates = templates;
        this.conceptQueryService = conceptQueryService;
        this.newsMapper = newsMapper;
        this.props = props;
    }

    /**
     * @return 개념을 붙인(맞는 카드 없음 포함) 글 수
     */
    public int tagUntagged() {
        List<NewsItem> items = newsMapper.findUntagged(props.tagBatch());
        if (items.isEmpty()) {
            return 0;
        }
        Set<String> keys = new LinkedHashSet<>();
        for (ConceptSummaryResponse card : conceptQueryService.findAllPublishedSummaries()) {
            keys.add(card.name());
        }
        if (keys.isEmpty()) {
            return 0;
        }
        LlmRequest request =
                new LlmRequest(
                        LlmStage.NEWS_TAG,
                        null,
                        templates.render(
                                LlmStage.NEWS_TAG,
                                Map.of(
                                        "titles", titlesBlock(items),
                                        "conceptKeys", keysBlock(keys))));
        Optional<Map<Integer, List<String>>> tags;
        try {
            tags = LlmJsonCall.call(llm, request, root -> parse(root, items.size(), keys));
        } catch (RuntimeException e) {
            log.warn("뉴스 개념 붙이기 실패, 다음 수집 때 다시 한다 ({})", e.toString());
            return 0;
        }
        if (tags.isEmpty()) {
            log.warn("뉴스 개념 붙이기 형식 오류가 두 번 나 다음 수집 때 다시 한다");
            return 0;
        }
        for (int i = 0; i < items.size(); i++) {
            newsMapper.updateConceptKeys(
                    items.get(i).id(), tags.get().getOrDefault(i + 1, List.of()));
        }
        return items.size();
    }

    /** {@code 1. 제목} 줄 목록. 제목 안의 구분자 흉내는 바꾸고 줄바꿈은 공백으로 편다. */
    static String titlesBlock(List<NewsItem> items) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            out.append(i + 1)
                    .append(". ")
                    // 줄바꿈으로 번호 줄을 흉내 내지 못하게 한 줄로 편다
                    .append(
                            ExplainPrompts.escapeDelimiters(
                                    items.get(i).title().replaceAll("\\s+", " ").strip()))
                    .append('\n');
        }
        return out.toString().strip();
    }

    static String keysBlock(Set<String> keys) {
        StringBuilder out = new StringBuilder();
        for (String key : keys) {
            out.append("- ").append(ExplainPrompts.escapeDelimiters(key)).append('\n');
        }
        return out.toString().strip();
    }

    /** 번호(1부터)마다 목록에 있는 키만, 중복 없이 {@value #MAX_KEYS}개까지. 범위 밖 번호·모르는 키는 버린다. */
    static Map<Integer, List<String>> parse(JsonNode root, int count, Set<String> allowed) {
        JsonNode tags = root.get("tags");
        if (tags == null || !tags.isArray()) {
            throw new InvalidResponseException("tags가 배열이 아님");
        }
        Map<Integer, List<String>> out = new HashMap<>();
        for (JsonNode tag : tags) {
            JsonNode index = tag.get("index");
            JsonNode conceptKeys = tag.get("conceptKeys");
            if (index == null || !index.isInt() || conceptKeys == null || !conceptKeys.isArray()) {
                throw new InvalidResponseException("tags 항목 형식이 아님");
            }
            int no = index.asInt();
            if (no < 1 || no > count || out.containsKey(no)) {
                continue;
            }
            List<String> picked = new ArrayList<>();
            for (JsonNode key : conceptKeys) {
                if (picked.size() == MAX_KEYS) {
                    break;
                }
                if (key.isString()
                        && allowed.contains(key.asString())
                        && !picked.contains(key.asString())) {
                    picked.add(key.asString());
                }
            }
            out.put(no, List.copyOf(picked));
        }
        return out;
    }
}
