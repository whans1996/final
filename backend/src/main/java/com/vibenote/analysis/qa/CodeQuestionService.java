package com.vibenote.analysis.qa;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.sample.SampleFlowFiles;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.llm.LlmBudgetExceededException;
import com.vibenote.llm.LlmChatModel;
import com.vibenote.llm.LlmStage;
import com.vibenote.quiz.EvidenceLocator;
import com.vibenote.quiz.QuizService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석에 묻는 코드 Q&A 챗봇 (docs/specs/WP-11-qa-search.md K2 AC18~AC29, docs/specs/WP-15-spring-ai-chat.md
 * AC5~AC14). 요청 때 동기로 답한다: 검증 → 접수(대화·한도) → Spring AI {@code ChatClient}(기억 → RAG 검색·프롬프트 → LLM 1회,
 * 형식 오류면 1회 더) → 출처 검증 → 저장. 주인은 인덱스 전체, 주인이 아닌 회원(공개·완료 또는 비밀 링크)은 선정 파일만 후보로 쓴다 (결정 9·26). 조립은
 * {@link QaChatConfig}.
 *
 * <p>이 클래스의 {@link #ask}는 트랜잭션 밖에서 돈다. 짧은 트랜잭션은 {@link CodeQuestionSaveService}가 맡는다.
 */
@Service
public class CodeQuestionService {

    private static final Logger log = LoggerFactory.getLogger(CodeQuestionService.class);

    /** 문항 근거 인용 앞뒤로 함께 붙일 줄 수 (FR-1c AC33) */
    private static final int QUIZ_AROUND = 5;

    static final int QUESTION_MAX = 500;
    static final Set<String> PRESET_KEYS = Set.of("entry", "storage", "errors");

    private final AnalysisService analysisService;
    private final CodeQuestionMapper mapper;
    private final CodeQuestionSaveService saveService;
    private final ChatClient chatClient;
    private final ConceptCardRetriever cardRetriever;
    private final QuizService quizService;
    private final SampleFlowFiles sampleFlowFiles;

    public CodeQuestionService(
            AnalysisService analysisService,
            CodeQuestionMapper mapper,
            CodeQuestionSaveService saveService,
            @Qualifier("qaChatClient") ChatClient chatClient,
            ConceptCardRetriever cardRetriever,
            QuizService quizService,
            SampleFlowFiles sampleFlowFiles) {
        this.analysisService = analysisService;
        this.mapper = mapper;
        this.saveService = saveService;
        this.chatClient = chatClient;
        this.cardRetriever = cardRetriever;
        this.quizService = quizService;
        this.sampleFlowFiles = sampleFlowFiles;
    }

    /**
     * @throws BusinessException COMMON_400 질문·줄 범위·presetKey·대화 길이, ANALYSIS_404 볼 수 없는 분석·파일·대화,
     *     ANALYSIS_031 진행 중, QA_409 같은 대화에 답을 기다리는 질문, LLM_001 비상 스위치·하루 상한, QA_429 하루 한도, QA_502
     *     LLM 실패
     */
    public CodeQuestionResponse ask(
            AnalysisViewer viewer, long analysisId, AskQuestionRequest request) {
        long userId = viewer.userId();
        String question = validQuestion(request.question());
        String presetKey = validPreset(request.presetKey());
        QaContext context = request.context() == null ? null : request.context().normalized();
        QaRoom room =
                request.room() != null ? request.room() : context == null ? null : context.room();
        // FR-1c AC28: 요청에 붙인 파일이 없으면 서랍 맥락의 파일·줄을 붙인 파일로 다룬다
        boolean fromContext =
                request.fileId() == null && context != null && context.fileId() != null;
        Long fileId = fromContext ? context.fileId() : request.fileId();
        Integer startLine = fromContext ? context.startLine() : request.startLine();
        Integer endLine = fromContext ? context.endLine() : request.endLine();
        validLines(fileId, startLine, endLine);

        Analysis analysis = analysisService.checkViewable(viewer, analysisId);
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_031);
        }
        boolean selectedOnly = !viewer.isOwnerOf(analysis.getUserId());
        List<CodeChunk> pinned = new ArrayList<>();
        if (fileId != null) {
            QaFile file =
                    pinnable(analysisId, fileId, selectedOnly)
                            .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
            if (endLine != null && endLine > ChunkRetriever.lineCount(file)) {
                throw new BusinessException(
                        ErrorCode.COMMON_400, Map.of("endLine", "파일 줄 수를 넘었습니다."));
            }
            addPin(pinned, ChunkRetriever.pin(file, startLine, endLine));
        }
        addPin(pinned, stepChunk(analysisId, context, selectedOnly));
        // FR-1c AC33: 배우기 방에서 이 분석의 문항을 풀고 있으면 정답 대신 힌트·되묻기. 퀴즈를 풀 수 없는 회원(남의 공개 분석)은
        // 문항을 프롬프트에 넣지 않고 일반 답으로 (리뷰: 퀴즈 접근 규칙 우회 방지). 코치로 답하지 않으면 저장하는 맥락에서 문항을 뺀다
        QaQuiz quiz =
                room == QaRoom.LEARN
                                && context != null
                                && context.quizQuestionId() != null
                                && quizService.canSolve(userId, analysisId)
                        ? mapper.findQuiz(analysisId, context.quizQuestionId()).orElse(null)
                        : null;
        QaContext saved =
                quiz == null && context != null && context.quizQuestionId() != null
                        ? context.withoutQuiz()
                        : context;
        // 질문이 코드와 안 맞아도("힌트 주세요") 코치가 문항을 기준으로 답하게 문항 근거 줄을 고정 후보로 (Codex 리뷰)
        if (quiz != null) addPin(pinned, quizChunk(analysisId, quiz, selectedOnly));

        CodeQuestion q =
                saveService.begin(
                        userId,
                        analysisId,
                        question,
                        presetKey,
                        fileId,
                        startLine,
                        endLine,
                        room,
                        saved,
                        request.conversationId());

        try {
            // FR-1c AC29·AC30: 카드·NCS·본인 학습 기록 (LLM 없음)
            ConceptCardRetriever.Knowledge knowledge =
                    cardRetriever.find(
                            analysisId,
                            userId,
                            question,
                            context == null ? null : context.conceptId());
            ChatClientResponse response =
                    call(analysis, q, selectedOnly, presetKey, pinned, knowledge, quiz);
            List<CodeChunk> prompted = QaChat.prompted(response.context());
            if (prompted.isEmpty()) {
                // AC22·AC7: 후보가 없으면 advisor가 LLM을 부르지 않았다
                return done(q, QaAnswer.notFound());
            }
            if (!(response.context().get(QaChat.ANSWER) instanceof QaAnswer answer)) {
                throw new BusinessException(ErrorCode.QA_502);
            }
            // 출처는 이번 턴에 넣은 조각 기준 (AC10), 근거를 찾았으면 카드·NCS·기록 출처를 뒤에 붙인다 (FR-1c AC29)
            return done(q, withKnowledge(answer.resolve(prompted), knowledge));
        } catch (RuntimeException e) {
            // LLM 실패(QA_502·LLM_001)도, 답을 받은 뒤 검증·저장 실패도 접수한 횟수를 돌려준다 (AC25·AC28)
            saveService.fail(q.getId());
            throw e;
        }
    }

    /**
     * {@code ChatClient} 1회 (형식 오류 재시도는 {@link QaAnswerAdvisor}). 공급자 호출 실패(LLM_503 등)는 {@code
     * QA_502}. 접수 뒤 임베딩 등으로 비상 스위치·하루 상한에 걸려 공급자를 부르지 않았으면 접수 때와 같은 503 {@code LLM_001} (AC25).
     */
    private ChatClientResponse call(
            Analysis analysis,
            CodeQuestion q,
            boolean selectedOnly,
            String presetKey,
            List<CodeChunk> pinned,
            ConceptCardRetriever.Knowledge knowledge,
            QaQuiz quiz) {
        Map<String, Object> params = new HashMap<>();
        params.put(ChatMemory.CONVERSATION_ID, String.valueOf(q.getThreadId()));
        params.put(QaChat.ANALYSIS_ID, analysis.getId());
        params.put(QaChat.USER_ID, q.getUserId());
        params.put(QaChat.SELECTED_ONLY, selectedOnly);
        params.put(QaChat.TITLE, title(analysis));
        params.put(QaChat.LEVEL, level(analysis));
        if (presetKey != null) params.put(QaChat.PRESET_KEY, presetKey);
        params.put(QaChat.CARDS, ConceptCardRetriever.cardsPrompt(knowledge));
        params.put(QaChat.RECORD, ConceptCardRetriever.recordPrompt(knowledge));
        if (quiz != null) params.put(QaChat.COACH, quiz);
        else if (q.getContext() != null && Boolean.TRUE.equals(q.getContext().hint()))
            params.put(QaChat.HINT, true);
        if (!pinned.isEmpty()) params.put(QaChat.PINNED, List.copyOf(pinned));
        try {
            return chatClient
                    .prompt()
                    .user(
                            u ->
                                    u.text(q.getQuestion())
                                            .metadata(
                                                    LlmChatModel.metadata(
                                                            quiz == null
                                                                    ? LlmStage.QA
                                                                    : LlmStage.QA_COACH,
                                                            level(analysis),
                                                            q.getUserId(),
                                                            analysis.getId())))
                    .advisors(a -> a.params(params))
                    .call()
                    .chatClientResponse();
        } catch (LlmBudgetExceededException e) {
            throw new BusinessException(ErrorCode.LLM_001);
        } catch (BusinessException e) {
            log.warn("코드 질문 {}: LLM 실패 {}", q.getId(), e.getErrorCode().name());
            throw new BusinessException(ErrorCode.QA_502);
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

    /** 그 분석의 내 대화 (DONE 턴이 있는 것만, 마지막 질문 최신순, WP-15 AC13). 분석을 볼 수 없으면 404. */
    @Transactional(readOnly = true)
    public PageResponse<CodeConversationSummary> conversations(
            AnalysisViewer viewer, long analysisId, PageQuery query) {
        analysisService.checkViewable(viewer, analysisId);
        long userId = viewer.userId();
        return PageResponse.of(
                mapper.findConversations(analysisId, userId, query.size(), query.offset()),
                query,
                mapper.countConversations(analysisId, userId));
    }

    /** 내 대화의 DONE 턴 전부, 오래된 순 (WP-15 AC14). 없는·남의 대화는 404. */
    @Transactional(readOnly = true)
    public List<CodeQuestionResponse> conversation(
            AnalysisViewer viewer, long analysisId, long conversationId) {
        analysisService.checkViewable(viewer, analysisId);
        List<CodeQuestionResponse> turns =
                mapper.findTurns(analysisId, viewer.userId(), conversationId).stream()
                        .map(CodeQuestionResponse::from)
                        .toList();
        if (turns.isEmpty()) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
        return turns;
    }

    /** 내 대화를 지운다 (WP-15 AC14). 잠금·검사·삭제는 {@link CodeQuestionSaveService#deleteThread}. */
    public void deleteConversation(AnalysisViewer viewer, long analysisId, long conversationId) {
        analysisService.checkViewable(viewer, analysisId);
        saveService.deleteThread(viewer.userId(), analysisId, conversationId);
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

    private static String title(Analysis analysis) {
        String title =
                analysis.getTitle() != null && !analysis.getTitle().isBlank()
                        ? analysis.getTitle()
                        : analysis.getProjectName() == null ? "분석" : analysis.getProjectName();
        return title.replace('\n', ' ');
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

    /**
     * 서랍 맥락의 흐름 단계 근거 조각 (FR-1c AC28). 단원·단계·파일이 없거나 볼 수 없거나 줄이 파일 밖이면 건너뛴다 (단원은 다시 만들어질 수 있고 맥락은
     * 참고용이다).
     */
    private CodeChunk stepChunk(long analysisId, QaContext context, boolean selectedOnly) {
        if (context == null || context.flowUnitId() == null) return null;
        return stepChunk(analysisId, context.flowUnitId(), context.stepOrder(), selectedOnly);
    }

    /**
     * 풀고 있는 문항의 근거 조각 (FR-1c AC33, Codex 리뷰). 흐름 확인 문항은 그 단계 줄, 아니면 근거 인용이 있는 줄 앞뒤. 근거가 없거나 파일을 볼 수
     * 없으면 null.
     */
    private CodeChunk quizChunk(long analysisId, QaQuiz quiz, boolean selectedOnly) {
        if (quiz.flowUnitId() != null) {
            return stepChunk(analysisId, quiz.flowUnitId(), quiz.stepOrder(), selectedOnly);
        }
        if (quiz.evidencePath() == null) return null;
        return mapper.findFileByPath(analysisId, quiz.evidencePath(), selectedOnly)
                .map(
                        f -> {
                            EvidenceLocator.LineRange range =
                                    EvidenceLocator.find(f.content(), quiz.evidenceQuote());
                            return range == null
                                    ? ChunkRetriever.pin(f, null, null)
                                    : ChunkRetriever.pin(
                                            f,
                                            Math.max(1, range.start() - QUIZ_AROUND),
                                            range.end() + QUIZ_AROUND);
                        })
                .orElse(null);
    }

    /** 질문에 붙일 파일. 비주인은 선별 파일과 공식 샘플의 흐름이 연 파일만 (UX-17 AC42, 파일 하나 조회와 같은 범위). */
    private Optional<QaFile> pinnable(long analysisId, long fileId, boolean selectedOnly) {
        boolean opened = selectedOnly && sampleFlowFiles.openFileIds(analysisId).contains(fileId);
        return mapper.findFile(analysisId, fileId, selectedOnly && !opened);
    }

    private CodeChunk stepChunk(
            long analysisId, long flowUnitId, Integer stepOrder, boolean selectedOnly) {
        int order = stepOrder == null ? 1 : stepOrder;
        return mapper.findStepRange(analysisId, flowUnitId, order)
                .flatMap(
                        step ->
                                pinnable(analysisId, step.fileId(), selectedOnly)
                                        .filter(
                                                f ->
                                                        step.startLine() == null
                                                                || step.startLine() >= 1
                                                                        && step.startLine()
                                                                                <= ChunkRetriever
                                                                                        .lineCount(
                                                                                                f))
                                        .map(
                                                f ->
                                                        ChunkRetriever.pin(
                                                                f,
                                                                step.startLine(),
                                                                step.endLine())))
                .orElse(null);
    }

    private static QaAnswer.Resolved withKnowledge(
            QaAnswer.Resolved resolved, ConceptCardRetriever.Knowledge knowledge) {
        if (!resolved.found()) return resolved;
        List<Citation> citations = new ArrayList<>(resolved.citations());
        citations.addAll(knowledge.citations());
        return new QaAnswer.Resolved(true, resolved.answer(), citations);
    }

    /** 같은 범위 조각은 한 번만 (맥락 파일·줄과 흐름 단계가 같은 곳을 가리킬 때). */
    private static void addPin(List<CodeChunk> pinned, CodeChunk chunk) {
        if (chunk != null && pinned.stream().noneMatch(chunk::sameRange)) pinned.add(chunk);
    }

    /** 줄 범위는 fileId와 함께, 1 이상, 시작 ≤ 끝 (AC27). 파일 끝을 넘는지는 파일을 읽은 뒤 본다. */
    private static void validLines(Long fileId, Integer start, Integer end) {
        if (start == null && end == null) return;
        if (fileId == null || start == null || end == null || start < 1 || end < start) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("startLine", "줄 범위가 올바르지 않습니다."));
        }
    }
}
