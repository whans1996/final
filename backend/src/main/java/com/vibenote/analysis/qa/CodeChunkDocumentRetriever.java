package com.vibenote.analysis.qa;

import com.vibenote.common.mybatis.LikeEscape;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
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
 * <p>같은 대화의 다음 질문은 <b>이번 질문만으로 찾은 조각</b>과 <b>이번 질문 + 직전 질문으로 찾은 조각</b>을 번갈아 넣는다 (spec 1.2절 3, UX-17
 * AC36). 합친 검색어만 쓰면 주제를 바꿔 물을 때 앞 주제의 코드가 자리를 다 차지해 근거를 놓친다. 직전 질문은 기억 advisor가 앞에 붙인 대화 기록({@link
 * Query#history()})에서 읽으므로 LLM을 더 부르지 않는다.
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
        @SuppressWarnings("unchecked")
        List<CodeChunk> pinned =
                ctx.get(QaChat.PINNED) instanceof List<?> list ? (List<CodeChunk>) list : List.of();

        String previous = QaChat.previousQuestion(query.history());
        List<CodeChunk> found =
                candidates(userId, analysisId, selectedOnly, query.text(), presetKey, pinned);
        if (previous != null) {
            found =
                    alternate(
                            found,
                            candidates(
                                    userId,
                                    analysisId,
                                    selectedOnly,
                                    query.text() + "\n" + previous,
                                    presetKey,
                                    pinned));
        }
        return ChunkRetriever.forPrompt(found).stream().map(QaChat::document).toList();
    }

    /** 두 목록을 앞에서부터 번갈아, 같은 조각은 한 번만. 붙인 조각은 두 목록의 맨 앞에 같은 순서로 있어 그대로 맨 앞에 남는다. */
    static List<CodeChunk> alternate(List<CodeChunk> first, List<CodeChunk> second) {
        List<CodeChunk> out = new ArrayList<>();
        for (int i = 0; i < Math.max(first.size(), second.size()); i++) {
            for (List<CodeChunk> list : List.of(first, second)) {
                if (i < list.size() && out.stream().noneMatch(list.get(i)::sameRange)) {
                    out.add(list.get(i));
                }
            }
        }
        return out;
    }

    /** 붙인 조각(AC27, FR-1c AC28 맥락 파일·흐름 단계)을 맨 앞에, 나머지는 키워드 상위 40조각을 임베딩으로 다시 줄 세운 순서. */
    private List<CodeChunk> candidates(
            long userId,
            long analysisId,
            boolean selectedOnly,
            String search,
            String presetKey,
            List<CodeChunk> pinned) {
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
        List<CodeChunk> out = new ArrayList<>(pinned);
        for (CodeChunk c : ranked) {
            if (pinned.stream().noneMatch(c::sameRange)) out.add(c);
        }
        if (out.isEmpty() && overviewType(search, presetKey)) {
            // AU-1 AC14: 개요형 질문은 검색 근거가 비어도 진입점·선별 파일 앞부분을 근거로 넣는다
            out.addAll(fallback(mapper.findAllFiles(analysisId, selectedOnly), presetKey));
        }
        return out;
    }

    /** 개요형 질문 (미리 정한 질문, 시작·구조·흐름·읽는 순서·무엇을 하는지). */
    private static final Pattern OVERVIEW_QUESTION =
            Pattern.compile(
                    "어디서\\s*시작|시작점|진입점|구조|전체\\s*흐름|흐름은|읽는\\s*순서|무엇을\\s*하는|뭐\\s*하는|어떤\\s*프로젝트");

    static boolean overviewType(String question, String presetKey) {
        return presetKey != null || question != null && OVERVIEW_QUESTION.matcher(question).find();
    }

    private static final Pattern ENTRY_FILE =
            Pattern.compile(
                    "(?i)(?:^|/)(?:\\w*Application\\.(?:java|kt)|Main\\.(?:java|kt)|main\\.[jt]s|App\\.vue"
                        + "|router(?:/index)?\\.[jt]s|(?:main|app|manage)\\.py|main\\.go)$");
    private static final Map<String, Pattern> PRESET_FILE =
            Map.of(
                    "storage",
                            Pattern.compile("(?i)(mapper|repository|dao|schema|migration|entity)"),
                    "errors", Pattern.compile("(?i)(exception|error|advice|handler)"));
    static final int FALLBACK_CHUNKS = 4;

    /**
     * 대체 근거 (AU-1 AC14): 미리 정한 질문에 맞는 파일(저장·오류) → 실행 진입점(main 클래스, FE {@code main.js}·router) → 선별
     * 파일 순으로 파일 앞부분 조각을 {@value #FALLBACK_CHUNKS}개까지.
     */
    static List<CodeChunk> fallback(List<QaFile> files, String presetKey) {
        List<QaFile> ordered = new ArrayList<>();
        Pattern preset = presetKey == null ? null : PRESET_FILE.get(presetKey);
        if (preset != null) {
            files.stream().filter(f -> preset.matcher(f.path()).find()).forEach(ordered::add);
        }
        files.stream()
                .filter(
                        f ->
                                ENTRY_FILE.matcher(f.path()).find()
                                        || f.content() != null
                                                && f.content().contains("@SpringBootApplication"))
                .forEach(ordered::add);
        files.stream().filter(QaFile::selected).forEach(ordered::add);
        List<CodeChunk> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (QaFile f : ordered) {
            if (out.size() >= FALLBACK_CHUNKS) {
                break;
            }
            CodeChunk chunk = seen.add(f.id()) ? ChunkRetriever.pin(f, null, null) : null;
            if (chunk != null) {
                out.add(chunk);
            }
        }
        return out;
    }
}
