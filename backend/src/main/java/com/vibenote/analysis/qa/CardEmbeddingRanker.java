package com.vibenote.analysis.qa;

import com.vibenote.llm.EmbeddingClient;
import com.vibenote.llm.LlmBudget;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 개념 카드를 질문과의 임베딩 유사도로 본다 (FR-1c AC40, 이슈 586). 카드 글(이름 + 요약 + NCS 이름)의 벡터를 코드 조각과 같은 {@code
 * code_chunk_embeddings}에 글 해시 + 모델로 저장해 다른 분석·다른 회원의 질문에서도 다시 쓴다. 카드 글이 바뀌면 해시가 달라져 다음 질문 때 다시
 * 임베딩한다. 질문과 아직 벡터가 없는 카드만 한 번의 일괄 요청으로 보낸다. 임베딩을 쓸 수 없거나(키 없음·mock·비상 스위치·하루 상한) 실패하면 빈 결과를 돌려주고
 * 호출부가 키워드 점수만 쓴다 (경고 한 줄, 키·질문 원문 없이).
 *
 * <p>트랜잭션 밖에서 부른다 (임베딩 호출 동안 DB 커넥션을 잡지 않게).
 */
@Component
public class CardEmbeddingRanker {

    private static final Logger log = LoggerFactory.getLogger(CardEmbeddingRanker.class);

    /** 한 질문에서 새로 임베딩하는 카드 수 상한 (일괄 요청 크기). 넘는 카드는 이번에는 키워드 점수만 보고 다음 질문 때 임베딩한다. */
    static final int MAX_NEW = 50;

    private final EmbeddingClient client;
    private final ChunkEmbeddingMapper mapper;
    private final LlmBudget budget;

    public CardEmbeddingRanker(
            EmbeddingClient client, ChunkEmbeddingMapper mapper, LlmBudget budget) {
        this.client = client;
        this.mapper = mapper;
        this.budget = budget;
    }

    /**
     * @return 카드 id → 질문과의 코사인 유사도. 벡터를 얻은 카드만 들어 있다. 임베딩을 쓸 수 없거나 실패하면 빈 Map
     */
    public Map<Long, Double> similarities(
            String question, List<QaCard> cards, Long userId, Long analysisId) {
        if (cards.isEmpty()
                || question == null
                || question.isBlank()
                || !client.enabled()
                || !budget.available()) {
            return Map.of();
        }
        try {
            String model = client.model();
            Map<Long, String> hashOf = new LinkedHashMap<>();
            Map<String, String> texts = new LinkedHashMap<>();
            for (QaCard card : cards) {
                if (card.id() == null) continue;
                String text = text(card);
                String hash = hash(text);
                hashOf.put(card.id(), hash);
                texts.putIfAbsent(hash, text);
            }
            if (texts.isEmpty()) return Map.of();
            Map<String, float[]> vectors = new HashMap<>();
            for (ChunkEmbeddingMapper.StoredVector stored :
                    mapper.findVectors(texts.keySet(), model)) {
                vectors.put(stored.chunkHash(), EmbeddingReranker.decode(stored.vector()));
            }
            Map<String, String> missing = new LinkedHashMap<>();
            for (Map.Entry<String, String> e : texts.entrySet()) {
                if (missing.size() >= MAX_NEW) break;
                if (!vectors.containsKey(e.getKey())) missing.put(e.getKey(), e.getValue());
            }
            List<float[]> embedded =
                    client.embed(question, List.copyOf(missing.values()), userId, analysisId);
            float[] query = embedded.get(0);
            int i = 1;
            for (String hash : missing.keySet()) {
                float[] v = embedded.get(i++);
                vectors.put(hash, v);
                mapper.insertIgnore(hash, model, v.length, EmbeddingReranker.encode(v));
            }
            Map<Long, Double> out = new HashMap<>();
            hashOf.forEach(
                    (id, hash) -> {
                        float[] v = vectors.get(hash);
                        if (v != null) out.put(id, EmbeddingReranker.cosine(query, v));
                    });
            return out;
        } catch (RuntimeException e) {
            log.warn(
                    "개념 카드 임베딩 재정렬 실패, 키워드 점수로 고릅니다 (analysis={}): {}",
                    analysisId,
                    e.getClass().getSimpleName());
            return Map.of();
        }
    }

    /** 임베딩할 카드 글: 이름 + 요약 + NCS 능력단위 이름. */
    static String text(QaCard card) {
        StringBuilder out = new StringBuilder(card.name() == null ? "" : card.name().strip());
        if (card.summary() != null && !card.summary().isBlank()) {
            out.append('\n').append(card.summary().strip());
        }
        if (card.ncsNames() != null && !card.ncsNames().isBlank()) {
            out.append("\nNCS: ").append(String.join(", ", card.ncsNames().split("\n")));
        }
        return out.toString();
    }

    /** 카드 글의 저장 키. 코드 조각·요약 문장 해시와 겹치지 않게 앞에 표시를 붙여 해시한다. */
    static String hash(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of()
                    .formatHex(
                            digest.digest(
                                    ("concept-card\n" + text).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
