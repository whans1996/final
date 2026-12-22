package com.vibenote.analysis.qa;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 코드 질문의 짧은 트랜잭션들 (WP-11 K2). LLM 호출은 {@link CodeQuestionService}가 이 트랜잭션들 밖에서 한다
 * (backend/CLAUDE.md "LLM"). 접수는 회원 행을 잠근 뒤 한도를 보고 PENDING 질문과 사용 기록을 함께 넣어, 같은 회원의 동시 질문이 한도를 함께
 * 넘지 못한다.
 */
@Service
public class CodeQuestionSaveService {

    private static final Logger log = LoggerFactory.getLogger(CodeQuestionSaveService.class);

    private final CodeQuestionMapper mapper;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final Clock clock;

    public CodeQuestionSaveService(
            CodeQuestionMapper mapper,
            UserService userService,
            AiUsageService aiUsageService,
            Clock clock) {
        this.mapper = mapper;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.clock = clock;
    }

    /**
     * 질문을 접수한다. {@code conversationId}가 없으면 새 대화(대화 id = 이 질문 id), 있으면 그 대화의 다음 턴 (WP-15 AC8). 대화
     * 검사는 회원 잠금 뒤에 해서 같은 대화에 동시에 보낸 두 질문 중 하나만 접수된다.
     *
     * @throws BusinessException ANALYSIS_404 없는·남의·다른 분석의 대화, DONE 턴 없는 대화 (AC11), QA_409 같은 대화에 답을
     *     기다리는 질문 (AC12), COMMON_400 대화 DONE 턴이 {@value #MAX_TURNS}개 (AC12), LLM_001 비상 스위치·서비스 하루
     *     상한, QA_429 하루 한도
     */
    @Transactional
    public CodeQuestion begin(
            long userId,
            long analysisId,
            String question,
            String presetKey,
            Long fileId,
            Integer startLine,
            Integer endLine,
            QaRoom room,
            QaContext context,
            Long conversationId) {
        // 회원 잠금을 첫 조회로 둔다 (REPEATABLE READ 스냅샷이 앞 요청의 사용 기록을 보도록, SelfExplanationService와 같음)
        User user = userService.lockActiveMember(userId);
        if (conversationId != null) {
            checkThread(mapper.threadState(analysisId, userId, conversationId));
        }
        aiUsageService.checkAvailable(user, AiLimitKind.QA);
        LocalDateTime now = now();
        CodeQuestion q =
                CodeQuestion.pending(
                        analysisId,
                        userId,
                        question,
                        presetKey,
                        fileId,
                        startLine,
                        endLine,
                        room,
                        context,
                        conversationId,
                        now);
        mapper.insert(q);
        if (conversationId == null) {
            mapper.startThread(q.getId());
            q.startThread();
        }
        mapper.insertUsage(userId, q.getId(), now);
        return q;
    }

    /**
     * 내 대화를 지운다 (WP-15 AC14). {@link #begin}과 같은 회원 잠금을 먼저 잡아, 지우는 사이 같은 대화에 새 턴이 접수되지 않는다. DONE 턴이
     * 없으면 404, 답을 기다리는(PENDING) 턴이 있으면 409 QA_409: 지우면 그 턴의 LLM 실패 때 사용 기록을 되돌리지 못하고(question_id
     * SET NULL) 성공한 답이 지운 대화 id로 돌아온다 (PR 리뷰). 하루 사용 기록은 남는다.
     */
    @Transactional
    public void deleteThread(long userId, long analysisId, long conversationId) {
        userService.lockActiveMember(userId);
        ThreadState state = mapper.threadState(analysisId, userId, conversationId);
        if (state.doneTurns() == 0) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
        if (state.pendingTurns() > 0) {
            throw new BusinessException(ErrorCode.QA_409);
        }
        mapper.deleteThread(analysisId, userId, conversationId);
    }

    /** 대화 하나의 최대 DONE 턴 (spec 1.2절 기본값). */
    static final int MAX_TURNS = 10;

    /** 이어 묻기 검사 (AC11·AC12). 모두 하루 한도를 쓰기 전에 거른다. */
    private static void checkThread(ThreadState state) {
        if (state.doneTurns() == 0) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
        if (state.pendingTurns() > 0) {
            throw new BusinessException(ErrorCode.QA_409);
        }
        if (state.doneTurns() >= MAX_TURNS) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("conversationId", "대화가 길어요. 새 대화를 시작해 주세요"));
        }
    }

    /**
     * @return 저장했으면 true. 감시·재시작 정리가 먼저 FAILED로 바꿨으면 0행이라 false (O-1a AC8)
     */
    @Transactional
    public boolean complete(
            CodeQuestion q, boolean found, String answer, List<Citation> citations) {
        q.answered(found, answer, citations);
        if (mapper.complete(q) == 1) {
            return true;
        }
        log.warn("코드 질문 {}: 이미 PENDING이 아니라 답을 저장하지 않음 (멈춘 작업 정리와 겹침)", q.getId());
        return false;
    }

    /** LLM 실패: FAILED로 두고 사용 기록을 지운다 (AC28, 한도에 세지 않음). */
    @Transactional
    public void fail(long questionId) {
        mapper.markFailed(questionId);
        mapper.deleteUsage(questionId);
    }

    /** 서버 재시작: 이어 갈 스레드가 없으므로 PENDING을 모두 FAILED로, 사용 기록을 지운다 (O-1a AC7, #446). */
    @Transactional
    public int failInterrupted() {
        return failInterrupted(null);
    }

    /** 그 시각보다 오래 PENDING인 것만 (멈춘 작업 감시). {@code null}이면 모두. */
    @Transactional
    public int failInterrupted(LocalDateTime before) {
        int failed = mapper.failPending(before);
        mapper.deleteFailedUsages(before);
        return failed;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
