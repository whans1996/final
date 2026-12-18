package com.vibenote.analysis.qa;

import com.vibenote.analysis.full.ConfigValueStripper;
import com.vibenote.llm.EmbeddingClient;
import com.vibenote.llm.LlmBudget;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 저장소 전체 미리 임베딩 (AX-1 AC30). 분석의 모든 파일을 묻기 탭과 같은 60줄 조각으로 나누고, 파일 간단 해설 요약 문장과 함께 {@code
 * code_chunk_embeddings(조각 해시, 모델)}에 넣는다. 이미 있는 (해시, 모델)은 다시 부르지 않는다. 임베딩을 쓸 수 없으면(mock·키 없음·비상
 * 스위치·하루 상한) 건너뛴다.
 *
 * <p>트랜잭션 밖에서 부른다.
 */
@Component
public class FullEmbedder {

    /** 한 번에 보내는 문서 수. */
    static final int BATCH = 50;

    private static final Logger log = LoggerFactory.getLogger(FullEmbedder.class);

    private final EmbeddingClient client;
    private final ChunkEmbeddingMapper mapper;
    private final CodeQuestionMapper questions;
    private final LlmBudget budget;

    public FullEmbedder(
            EmbeddingClient client,
            ChunkEmbeddingMapper mapper,
            CodeQuestionMapper questions,
            LlmBudget budget) {
        this.client = client;
        this.mapper = mapper;
        this.questions = questions;
        this.budget = budget;
    }

    /** 진행 알림 (넣거나 이미 있던 글 수, 실패한 글 수). */
    public interface Progress {
        void report(int done, int total, int failed);
    }

    /**
     * @param skipped 임베딩을 쓸 수 없어 아무것도 하지 않았다
     */
    /**
     * @param skipped 임베딩 공급자가 없어(mock·키 없음) 건너뜀
     * @param budgetOut 하루 토큰 예산이 다되어 멈춤 (AX-1 AC17: 실행은 PARTIAL·LLM_BUDGET)
     */
    public record Result(int done, int total, int failed, boolean skipped, boolean budgetOut) {}

    /** 임베딩 공급자가 있는가. 예산은 {@link #embed}가 보고 {@code budgetOut}으로 알린다 (Codex 리뷰). */
    public boolean enabled() {
        return client.enabled();
    }

    public Result embed(long userId, long analysisId, Progress progress) {
        if (!client.enabled()) {
            return new Result(0, 0, 0, true, false);
        }
        if (!budget.available()) {
            return new Result(0, 0, 0, false, true);
        }
        Map<String, String> texts = new LinkedHashMap<>();
        for (QaFile file : questions.findAllFiles(analysisId, false)) {
            // AC7: 설정 파일은 값을 지운 본문만 보낸다는 약속이라 미리 임베딩하지 않는다 (PR 리뷰. 묻기 질문 때의 후보는 키워드 검색으로 남는다)
            if (ConfigValueStripper.isConfig(file.path())) {
                continue;
            }
            for (CodeChunk chunk : ChunkRetriever.split(file)) {
                texts.putIfAbsent(chunk.hash(), chunk.text());
            }
        }
        for (ChunkEmbeddingMapper.FileSummary s : mapper.findDigestSummaries(analysisId)) {
            texts.putIfAbsent(summaryHash(s.summary()), s.summary());
        }
        String model = client.model();
        Set<String> stored = new HashSet<>();
        List<String> hashes = new ArrayList<>(texts.keySet());
        for (int i = 0; i < hashes.size(); i += 500) {
            mapper.findVectors(hashes.subList(i, Math.min(hashes.size(), i + 500)), model)
                    .forEach(v -> stored.add(v.chunkHash()));
        }
        int total = texts.size();
        int done = stored.size();
        int failed = 0;
        boolean budgetOut = false;
        progress.report(done, total, failed);
        List<String> missing = hashes.stream().filter(h -> !stored.contains(h)).toList();
        for (int i = 0; i < missing.size(); i += BATCH) {
            List<String> batch = missing.subList(i, Math.min(missing.size(), i + BATCH));
            if (!budget.available()) {
                failed += missing.size() - i;
                budgetOut = true;
                break;
            }
            try {
                List<float[]> vectors =
                        client.embedDocuments(
                                batch.stream().map(texts::get).toList(), userId, analysisId);
                for (int k = 0; k < batch.size(); k++) {
                    float[] v = vectors.get(k);
                    mapper.insertIgnore(batch.get(k), model, v.length, EmbeddingReranker.encode(v));
                }
                done += batch.size();
            } catch (RuntimeException e) {
                log.warn("분석 {} 전체 임베딩 묶음 실패 ({})", analysisId, e.getClass().getSimpleName());
                if (!budget.available()) {
                    failed += missing.size() - i;
                    budgetOut = true;
                    progress.report(done, total, failed);
                    break;
                }
                failed += batch.size();
            }
            progress.report(done, total, failed);
        }
        return new Result(done, total, failed, false, budgetOut);
    }

    /** 요약 문장의 저장 키. 조각 해시와 겹치지 않게 앞에 표시를 붙여 해시한다. */
    public static String summaryHash(String summary) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of()
                    .formatHex(
                            digest.digest(
                                    ("digest-summary\n" + summary)
                                            .getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
