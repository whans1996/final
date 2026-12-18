package com.vibenote.analysis.qa;

import com.vibenote.common.mybatis.LikeEscape;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * WP-11 검색을 Spring AI {@link DocumentRetriever}로 감싼 것 (WP-15 AC6·AC10). 순서는 WP-11 그대로다: 붙인 줄(AC27)
 * 맨 앞 → 키워드 상위 40조각 → 임베딩 재정렬 → 프롬프트 상한(조각 6개·12,000자). 주인이 아니면 선정 파일만 (AC20). 전체 실행이 미리 임베딩한
 * 분석(AX-1 AC31)은 전체 조각 벡터 후보와 요약 문장 후보를 더해 줄 세운다.
 *
 * <p>이어지는 질문은 검색어를 <b>이번 질문 + 같은 대화 직전 질문</b>으로 잡는다 (spec 1.2절 3). 직전 질문은 기억 advisor가 앞에 붙인 대화
 * 기록({@link Query#history()})에서 읽으므로 LLM을 더 부르지 않는다.
 */
@Component
public class CodeChunkDocumentRetriever implements DocumentRetriever {

    private final CodeQuestionMapper mapper;
    private final EmbeddingReranker reranker;
    private final ChunkEmbeddingMapper embeddings;
    private final int candidateFiles;

    public CodeChunkDocumentRetriever(
            CodeQuestionMapper mapper,
            EmbeddingReranker reranker,
            ChunkEmbeddingMapper embeddings,
            @Value("${qa.candidate-files:200}") int candidateFiles) {
        this.mapper = mapper;
        this.reranker = reranker;
        this.embeddings = embeddings;
        this.candidateFiles = candidateFiles;
    }

    @Override
    public List<Document> retrieve(Query query) {
        Map<String, Object> ctx = query.context();
        long analysisId = (Long) ctx.get(QaChat.ANALYSIS_ID);
        long userId = (Long) ctx.get(QaChat.USER_ID);
        boolean selectedOnly = Boolean.TRUE.equals(ctx.get(QaChat.SELECTED_ONLY));
        String presetKey = (String) ctx.get(QaChat.PRESET_KEY);
        CodeChunk pinned = (CodeChunk) ctx.get(QaChat.PINNED);

        String previous = QaChat.previousQuestion(query.history());
        String search = previous == null ? query.text() : query.text() + "\n" + previous;
        return ChunkRetriever.forPrompt(
                        candidates(userId, analysisId, selectedOnly, search, presetKey, pinned))
                .stream()
                .map(QaChat::document)
                .toList();
    }

    /** 붙인 조각(AC27)을 맨 앞에, 나머지는 키워드 상위 40조각을 임베딩으로 다시 줄 세운 순서. */
    private List<CodeChunk> candidates(
            long userId,
            long analysisId,
            boolean selectedOnly,
            String search,
            String presetKey,
            CodeChunk pinned) {
        Set<String> terms = ChunkRetriever.terms(search, presetKey);
        List<CodeChunk> ranked = List.of();
        if (embeddings.embedReady(analysisId)) {
            // AX-1 AC31: 미리 임베딩한 분석은 키워드 후보 + 전체 조각 벡터 후보 + 요약 문장 후보
            List<QaFile> files = mapper.findAllFiles(analysisId, selectedOnly);
            ranked =
                    reranker.hybrid(
                            search,
                            terms.isEmpty()
                                    ? List.of()
                                    : ChunkRetriever.rank(files, terms, ChunkRetriever.CANDIDATES),
                            files,
                            embeddings.findDigestSummaries(analysisId),
                            userId,
                            analysisId);
        } else if (!terms.isEmpty()) {
            List<QaFile> files =
                    mapper.findFiles(
                            analysisId,
                            selectedOnly,
                            terms.stream().map(LikeEscape::escape).toList(),
                            candidateFiles);
            ranked =
                    reranker.rerank(
                            search,
                            ChunkRetriever.rank(files, terms, ChunkRetriever.CANDIDATES),
                            userId,
                            analysisId);
        }
        List<CodeChunk> out = new ArrayList<>();
        if (pinned != null) out.add(pinned);
        for (CodeChunk c : ranked) {
            if (pinned == null || !c.sameRange(pinned)) out.add(c);
        }
        return out;
    }
}
