package com.vibenote.analysis.qa;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 코드 질문의 짧은 트랜잭션들 (WP-11 K2). LLM 호출은 {@link CodeQuestionService}가 이 트랜잭션들 밖에서 한다
 * (backend/CLAUDE.md "LLM"). 접수는 회원 행을 잠근 뒤 한도를 보고 PENDING 질문과 사용 기록을 함께 넣어, 같은 회원의 동시 질문이 한도를 함께
 * 넘지 못한다.
 */
@Service
public class CodeQuestionSaveService {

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
     * @throws BusinessException LLM_001 비상 스위치·서비스 하루 상한, QA_429 하루 한도
     */
    @Transactional
    public CodeQuestion begin(
            long userId,
            long analysisId,
            String question,
            String presetKey,
            Long fileId,
            Integer startLine,
            Integer endLine) {
        // 회원 잠금을 첫 조회로 둔다 (REPEATABLE READ 스냅샷이 앞 요청의 사용 기록을 보도록, SelfExplanationService와 같음)
        User user = userService.lockActiveMember(userId);
        aiUsageService.checkAvailable(user, AiLimitKind.QA);
        LocalDateTime now = now();
        CodeQuestion q =
                CodeQuestion.pending(
                        analysisId, userId, question, presetKey, fileId, startLine, endLine, now);
        mapper.insert(q);
        mapper.insertUsage(userId, q.getId(), now);
        return q;
    }

    @Transactional
    public void complete(CodeQuestion q, boolean found, String answer, List<Citation> citations) {
        q.answered(found, answer, citations);
        mapper.complete(q);
    }

    /** LLM 실패: FAILED로 두고 사용 기록을 지운다 (AC28, 한도에 세지 않음). */
    @Transactional
    public void fail(long questionId) {
        mapper.markFailed(questionId);
        mapper.deleteUsage(questionId);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
