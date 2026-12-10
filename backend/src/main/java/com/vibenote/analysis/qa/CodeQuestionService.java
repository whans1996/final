package com.vibenote.analysis.qa;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.mybatis.LikeEscape;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.llm.LlmBudgetExceededException;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석에 묻는 코드 Q&A (docs/specs/WP-11-qa-search.md K2 AC18~AC29). 요청 때 동기로 답한다: 검증 → 접수(한도) → 키워드 후보 →
 * 임베딩 재정렬 → LLM 1회(형식 오류면 1회 더) → 출처 검증 → 저장. 주인은 인덱스 전체, 주인이 아닌 회원(공개·완료 또는 비밀 링크)은 선정 파일만 후보로 쓴다
 * (결정 9·26).
 *
 * <p>이 클래스의 {@link #ask}는 트랜잭션 밖에서 돈다. 짧은 트랜잭션은 {@link CodeQuestionSaveService}가 맡는다.
 */
@Service
public class CodeQuestionService {

    private static final Logger log = LoggerFactory.getLogger(CodeQuestionService.class);

    static final int QUESTION_MAX = 500;
    static final Set<String> PRESET_KEYS = Set.of("entry", "storage", "errors");

    private final AnalysisService analysisService;
    private final CodeQuestionMapper mapper;
    private final CodeQuestionSaveService saveService;
    private final EmbeddingReranker reranker;
    private final LlmClient llm;
    private final PromptTemplates templates;
    private final int candidateFiles;

    public CodeQuestionService(
            AnalysisService analysisService,
            CodeQuestionMapper mapper,
            CodeQuestionSaveService saveService,
            EmbeddingReranker reranker,
            LlmClient llm,
            PromptTemplates templates,
            @Value("${qa.candidate-files:200}") int candidateFiles) {
        this.analysisService = analysisService;
        this.mapper = mapper;
        this.saveService = saveService;
        this.reranker = reranker;
        this.llm = llm;
        this.templates = templates;
        this.candidateFiles = candidateFiles;
    }

    /**
     * @throws BusinessException COMMON_400 질문·줄 범위·presetKey, ANALYSIS_404 볼 수 없는 분석·파일,
     *     ANALYSIS_031 진행 중, LLM_001 비상 스위치·하루 상한, QA_429 하루 한도, QA_502 LLM 실패
     */
    public CodeQuestionResponse ask(
            AnalysisViewer viewer, long analysisId, AskQuestionRequest request) {
        long userId = viewer.userId();
        String question = validQuestion(request.question());
        String presetKey = validPreset(request.presetKey());
        validLines(request);

        Analysis analysis = analysisService.checkViewable(viewer, analysisId);
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_031);
        }
        boolean selectedOnly = !viewer.isOwnerOf(analysis.getUserId());
        CodeChunk pinned = null;
        if (request.fileId() != null) {
            QaFile file =
                    mapper.findFile(analysisId, request.fileId(), selectedOnly)
                            .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
            if (request.endLine() != null && request.endLine() > ChunkRetriever.lineCount(file)) {
                throw new BusinessException(
                        ErrorCode.COMMON_400, Map.of("endLine", "파일 줄 수를 넘었습니다."));
            }
            pinned = ChunkRetriever.pin(file, request.startLine(), request.endLine());
        }

        CodeQuestion q =
                saveService.begin(
                        userId,
                        analysisId,
                        question,
                        presetKey,
                        request.fileId(),
                        request.startLine(),
                        request.endLine());

        try {
            List<CodeChunk> candidates =
                    candidates(userId, analysisId, selectedOnly, question, presetKey, pinned);
            if (candidates.isEmpty()) {
                // AC22: 후보가 없으면 LLM을 부르지 않는다
                return done(q, QaAnswer.notFound());
            }
            List<CodeChunk> prompted = ChunkRetriever.forPrompt(candidates);
            QaAnswer answer =
                    call(analysis, question, prompted, q)
                            .orElseThrow(() -> new BusinessException(ErrorCode.QA_502));
            return done(q, answer.resolve(prompted));
        } catch (RuntimeException e) {
            // LLM 실패(QA_502·LLM_001)도, 답을 받은 뒤 검증·저장 실패도 접수한 횟수를 돌려준다 (AC25·AC28)
            saveService.fail(q.getId());
            throw e;
        }
    }

    /**
     * LLM 1회(형식 오류면 1회 더). 호출 실패(LLM_503 등)와 두 번의 형식 오류는 empty. 접수 뒤 임베딩 등으로 비상 스위치·하루 상한에 걸려 공급자를
     * 부르지 않았으면 접수 때와 같은 503 {@code LLM_001} (AC25).
     */
    private Optional<QaAnswer> call(
            Analysis analysis, String question, List<CodeChunk> prompted, CodeQuestion q) {
        try {
            return LlmJsonCall.call(
                    llm,
                    new LlmRequest(
                            LlmStage.QA,
                            level(analysis),
                            prompt(analysis, question, prompted),
                            q.getUserId(),
                            analysis.getId()),
                    QaAnswer::parse);
        } catch (LlmBudgetExceededException e) {
            throw new BusinessException(ErrorCode.LLM_001);
        } catch (BusinessException e) {
            log.warn("코드 질문 {}: LLM 실패 {}", q.getId(), e.getErrorCode().name());
            return Optional.empty();
        }
    }

    /** 그 분석에 내가 한 질문 (DONE만, 최신순, AC29). 분석을 볼 수 없으면 404. */
    @Transactional(readOnly = true)
    public PageResponse<CodeQuestionResponse> list(
            AnalysisViewer viewer, long analysisId, PageQuery query) {
        analysisService.checkViewable(viewer, analysisId);
        long userId = viewer.userId();
        List<CodeQuestionResponse> items =
                mapper.findDone(analysisId, userId, query.size(), query.offset()).stream()
                        .map(CodeQuestionResponse::from)
                        .toList();
        return PageResponse.of(items, query, mapper.countDone(analysisId, userId));
    }

    /** 분석 삭제·회원 탈퇴(분석을 모두 지움) 때 그 분석의 질문을 지운다 (AC29). 사용 기록은 남는다. 삭제 트랜잭션 안에서 처리된다. */
    @EventListener
    public void onAnalysisDeleted(AnalysisDeletedEvent event) {
        mapper.deleteByAnalysis(event.analysisId());
    }

    /** 회원 탈퇴: 남의 분석에 한 질문까지 그 회원의 질문·사용 기록을 모두 지운다. 탈퇴 트랜잭션에 참여한다. */
    @Transactional
    public void removeAllOf(long userId) {
        mapper.deleteUsagesOf(userId);
        mapper.deleteQuestionsOf(userId);
    }

    /** 붙인 조각(AC27)을 맨 앞에, 나머지는 키워드 상위 40조각을 임베딩으로 다시 줄 세운 순서. */
    private List<CodeChunk> candidates(
            long userId,
            long analysisId,
            boolean selectedOnly,
            String question,
            String presetKey,
            CodeChunk pinned) {
        Set<String> terms = ChunkRetriever.terms(question, presetKey);
        List<CodeChunk> ranked = List.of();
        if (!terms.isEmpty()) {
            List<QaFile> files =
                    mapper.findFiles(
                            analysisId,
                            selectedOnly,
                            terms.stream().map(LikeEscape::escape).toList(),
                            candidateFiles);
            ranked =
                    reranker.rerank(
                            question,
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

    private String prompt(Analysis analysis, String question, List<CodeChunk> chunks) {
        String title =
                analysis.getTitle() != null && !analysis.getTitle().isBlank()
                        ? analysis.getTitle()
                        : analysis.getProjectName() == null ? "분석" : analysis.getProjectName();
        return templates.render(
                LlmStage.QA,
                level(analysis),
                Map.of(
                        "title", QaPrompts.text(title.replace('\n', ' ')),
                        "question", QaPrompts.text(question),
                        "chunks", QaPrompts.chunks(chunks)));
    }

    /**
     * 멈춘 질문 정리(O-1a AC7·AC8)가 먼저 FAILED로 바꿨으면 {@code complete}는 0행이고 로그만 남긴다. 그래도 받은 답은 이번 응답으로
     * 돌려준다 (저장되지 않아 목록에는 없고 하루 횟수는 이미 돌려받았다). 드문 경합이라 일부러 예외로 바꾸지 않는다.
     */
    private CodeQuestionResponse done(CodeQuestion q, QaAnswer.Resolved resolved) {
        saveService.complete(q, resolved.found(), resolved.answer(), resolved.citations());
        return CodeQuestionResponse.from(q);
    }

    private static Level level(Analysis analysis) {
        return analysis.getLevel() == null ? Level.BEGINNER : analysis.getLevel();
    }

    private static String validQuestion(String raw) {
        String text = raw == null ? "" : raw.strip();
        int length = text.codePointCount(0, text.length());
        if (length == 0 || length > QUESTION_MAX) {
            throw new BusinessException(
                    ErrorCode.COMMON_400,
                    Map.of("question", "질문은 1자 이상 " + QUESTION_MAX + "자 이하로 입력하세요."));
        }
        return text;
    }

    private static String validPreset(String presetKey) {
        if (presetKey == null || presetKey.isBlank()) return null;
        if (!PRESET_KEYS.contains(presetKey)) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("presetKey", "entry·storage·errors 중 하나여야 합니다."));
        }
        return presetKey;
    }

    /** 줄 범위는 fileId와 함께, 1 이상, 시작 ≤ 끝 (AC27). 파일 끝을 넘는지는 파일을 읽은 뒤 본다. */
    private static void validLines(AskQuestionRequest request) {
        Integer start = request.startLine();
        Integer end = request.endLine();
        if (start == null && end == null) return;
        if (request.fileId() == null || start == null || end == null || start < 1 || end < start) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("startLine", "줄 범위가 올바르지 않습니다."));
        }
    }
}
