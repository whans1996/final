package com.vibenote.analysis.qa;

import com.vibenote.llm.EmbeddingClient;
import com.vibenote.llm.LlmBudget;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 키워드 후보를 임베딩 코사인 유사도로 다시 줄 세운다 (docs/specs/WP-11-qa-search.md AC23·AC24, 결정 2 지연 임베딩). 질문과 아직 벡터가
 * 없는 후보 조각만 한 번의 일괄 요청으로 임베딩하고 {@code code_chunk_embeddings}(조각 해시 + 모델)에 저장해 다른 분석에서도 다시 쓴다. 임베딩을
 * 쓸 수 없거나(키 없음·mock·비상 스위치·하루 상한) 실패하면 키워드 순서를 그대로 돌려주고 경고 한 줄만 남긴다 (키·질문 원문 없이).
 *
 * <p>트랜잭션 밖에서 부른다 (임베딩 호출 동안 DB 커넥션을 잡지 않게).
 */
@Component
public class EmbeddingReranker {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingReranker.class);

    private final EmbeddingClient client;
    private final ChunkEmbeddingMapper mapper;
    private final LlmBudget budget;

    public EmbeddingReranker(
            EmbeddingClient client, ChunkEmbeddingMapper mapper, LlmBudget budget) {
        this.client = client;
        this.mapper = mapper;
        this.budget = budget;
    }

    /**
     * @return 유사도 높은 순 (같으면 키워드 순서). 임베딩을 쓸 수 없으면 candidates 그대로
     */
    public List<CodeChunk> rerank(
            String question, List<CodeChunk> candidates, Long userId, Long analysisId) {
        if (candidates.size() < 2 || !client.enabled() || !budget.available()) {
            return candidates;
        }
        try {
            String model = client.model();
            Map<String, float[]> vectors = new HashMap<>();
            for (ChunkEmbeddingMapper.StoredVector stored :
                    mapper.findVectors(
                            candidates.stream().map(CodeChunk::hash).distinct().toList(), model)) {
                vectors.put(stored.chunkHash(), decode(stored.vector()));
            }
            Map<String, String> missing = new LinkedHashMap<>();
            for (CodeChunk chunk : candidates) {
                String hash = chunk.hash();
                if (!vectors.containsKey(hash)) missing.putIfAbsent(hash, chunk.text());
            }
            List<float[]> embedded =
                    client.embed(question, List.copyOf(missing.values()), userId, analysisId);
            float[] query = embedded.get(0);
            int i = 1;
            for (String hash : missing.keySet()) {
                float[] v = embedded.get(i++);
                vectors.put(hash, v);
                mapper.insertIgnore(hash, model, v.length, encode(v));
            }
            List<Ranked> ranked = new ArrayList<>();
            for (int k = 0; k < candidates.size(); k++) {
                CodeChunk chunk = candidates.get(k);
                ranked.add(new Ranked(chunk, cosine(query, vectors.get(chunk.hash())), k));
            }
            return ranked.stream()
                    .sorted(
                            Comparator.comparingDouble(Ranked::similarity)
                                    .reversed()
                                    .thenComparingInt(Ranked::order))
                    .map(Ranked::chunk)
                    .toList();
        } catch (RuntimeException e) {
            log.warn(
                    "코드 질문 임베딩 재정렬 실패, 키워드 순서로 답합니다 (analysis={}): {}",
                    analysisId,
                    e.getClass().getSimpleName());
            return candidates;
        }
    }

    /** 벡터 검색 상위 조각 수 (AX-1 AC31). */
    static final int VECTOR_TOP = 20;

    /** 요약 문장이 가까운 파일 수와 그 파일에서 더할 조각 수 (AX-1 AC31). */
    static final int SUMMARY_FILES = 5;

    static final int SUMMARY_CHUNKS = 2;

    /**
     * AX-1 AC31: 미리 임베딩한 분석이면 키워드 후보에 <b>전체 조각 벡터 검색</b> 상위 조각과 <b>요약 문장이 가까운 파일</b>의 조각을 더해 유사도로 줄
     * 세운다. 임베딩을 쓸 수 없거나 실패하면 {@link #rerank}와 같다.
     *
     * @param files 검색할 수 있는 파일 전체 (주인이 아니면 선정 파일만)
     * @param summaries 파일 요약 문장 (files에 없는 파일 것은 무시한다)
     * @return 유사도 높은 순, {@link ChunkRetriever#CANDIDATES}개까지
     */
    public List<CodeChunk> hybrid(
            String question,
            List<CodeChunk> keyword,
            List<QaFile> files,
            List<ChunkEmbeddingMapper.FileSummary> summaries,
            Long userId,
            Long analysisId) {
        if (!client.enabled() || !budget.available()) {
            return keyword;
        }
        try {
            String model = client.model();
            List<CodeChunk> all = new ArrayList<>();
            java.util.Set<Long> fileIds = new java.util.HashSet<>();
            for (QaFile f : files) {
                fileIds.add(f.id());
                all.addAll(ChunkRetriever.split(f));
            }
            Map<Long, String> summaryHashes = new HashMap<>();
            for (ChunkEmbeddingMapper.FileSummary s : summaries) {
                if (fileIds.contains(s.fileId())) {
                    summaryHashes.put(s.fileId(), FullEmbedder.summaryHash(s.summary()));
                }
            }
            List<String> hashes = new ArrayList<>();
            all.forEach(c -> hashes.add(c.hash()));
            keyword.forEach(c -> hashes.add(c.hash()));
            hashes.addAll(summaryHashes.values());
            Map<String, float[]> vectors = new HashMap<>();
            List<String> distinct = hashes.stream().distinct().toList();
            for (int i = 0; i < distinct.size(); i += 500) {
                for (ChunkEmbeddingMapper.StoredVector stored :
                        mapper.findVectors(
                                distinct.subList(i, Math.min(distinct.size(), i + 500)), model)) {
                    vectors.put(stored.chunkHash(), decode(stored.vector()));
                }
            }
            Map<String, String> missing = new LinkedHashMap<>();
            for (CodeChunk chunk : keyword) {
                if (!vectors.containsKey(chunk.hash()))
                    missing.putIfAbsent(chunk.hash(), chunk.text());
            }
            List<float[]> embedded =
                    client.embed(question, List.copyOf(missing.values()), userId, analysisId);
            float[] query = embedded.get(0);
            int i = 1;
            for (String hash : missing.keySet()) {
                float[] v = embedded.get(i++);
                vectors.put(hash, v);
                mapper.insertIgnore(hash, model, v.length, encode(v));
            }
            Map<Long, Double> summaryScore = new HashMap<>();
            summaryHashes.forEach(
                    (fileId, hash) -> {
                        if (vectors.containsKey(hash)) {
                            summaryScore.put(fileId, cosine(query, vectors.get(hash)));
                        }
                    });
            Comparator<CodeChunk> closest =
                    Comparator.comparingDouble(
                                    (CodeChunk c) -> cosine(query, vectors.get(c.hash())))
                            .reversed();
            Map<String, CodeChunk> merged = new LinkedHashMap<>();
            keyword.forEach(c -> merged.putIfAbsent(key(c), c));
            all.stream()
                    .filter(c -> vectors.containsKey(c.hash()))
                    .sorted(closest)
                    .limit(VECTOR_TOP)
                    .forEach(c -> merged.putIfAbsent(key(c), c));
            summaryScore.entrySet().stream()
                    .filter(e -> e.getValue() > 0)
                    .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                    .limit(SUMMARY_FILES)
                    .forEach(
                            e ->
                                    all.stream()
                                            .filter(c -> c.fileId() == e.getKey())
                                            .sorted(closest)
                                            .limit(SUMMARY_CHUNKS)
                                            .forEach(c -> merged.putIfAbsent(key(c), c)));
            List<Ranked> ranked = new ArrayList<>();
            int k = 0;
            for (CodeChunk chunk : merged.values()) {
                // 조각 자체 유사도와 그 파일 요약 문장의 유사도 중 큰 값 (요약이 걸린 파일의 조각이 앞으로 온다)
                double score =
                        Math.max(
                                cosine(query, vectors.get(chunk.hash())),
                                summaryScore.getOrDefault(chunk.fileId(), 0.0));
                ranked.add(new Ranked(chunk, score, k++));
            }
            return ranked.stream()
                    .sorted(
                            Comparator.comparingDouble(Ranked::similarity)
                                    .reversed()
                                    .thenComparingInt(Ranked::order))
                    .limit(ChunkRetriever.CANDIDATES)
                    .map(Ranked::chunk)
                    .toList();
        } catch (RuntimeException e) {
            log.warn(
                    "코드 질문 벡터 후보 실패, 키워드 순서로 답합니다 (analysis={}): {}",
                    analysisId,
                    e.getClass().getSimpleName());
            return keyword;
        }
    }

    private static String key(CodeChunk c) {
        return c.fileId() + ":" + c.startLine() + "-" + c.endLine();
    }

    static double cosine(float[] a, float[] b) {
        if (a == null || b == null || a.length != b.length) return 0;
        double dot = 0;
        double na = 0;
        double nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        return na == 0 || nb == 0 ? 0 : dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    /** float32 little-endian (V58 주석). */
    static byte[] encode(float[] v) {
        ByteBuffer buffer = ByteBuffer.allocate(v.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float f : v) buffer.putFloat(f);
        return buffer.array();
    }

    static float[] decode(byte[] bytes) {
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        float[] v = new float[bytes.length / 4];
        for (int i = 0; i < v.length; i++) v[i] = buffer.getFloat();
        return v;
    }

    private record Ranked(CodeChunk chunk, double similarity, int order) {}
}
