package com.vibenote.concept.selfexplain;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 내 말로 설명하기 (WP-7 AC32·AC33, G10). 접수는 회원 행을 잠근 뒤 하루 한도를 보고 PENDING 행을 만들며, 처리는 커밋 뒤 {@link
 * SelfExplanationLauncher}가 실행기에 넘긴다. 내 글은 본인만 보고, 지우면 글·결과를 비우고 하루 한도에는 남긴다.
 */
@Service
public class SelfExplanationService {

    static final int MIN_CHARS = 30;
    static final int MAX_CHARS = 1000;
    static final int LIST_LIMIT = 5;

    private final SelfExplanationMapper mapper;
    private final ConceptQueryService conceptQueryService;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public SelfExplanationService(
            SelfExplanationMapper mapper,
            ConceptQueryService conceptQueryService,
            UserService userService,
            AiUsageService aiUsageService,
            ApplicationEventPublisher events,
            Clock clock) {
        this.mapper = mapper;
        this.conceptQueryService = conceptQueryService;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.events = events;
        this.clock = clock;
    }

    /**
     * @throws BusinessException COMMON_400 글 길이, CONCEPT_404 공개 카드가 아님, LLM_001 서비스 전체 한도,
     *     CONCEPT_004 하루 한도
     */
    @Transactional
    public SelfExplanationAcceptedResponse request(
            long userId, long conceptId, SelfExplanationRequest request) {
        String text = validText(request == null ? null : request.text());
        // 회원 잠금을 첫 조회로 둔다: REPEATABLE READ에서 일반 SELECT가 먼저 스냅샷을 잡으면 잠금을 기다린 뒤에도 앞 요청이 넣은 행을
        // 한도 셈에서 보지 못한다 (Codex 리뷰 P1)
        User user = userService.lockActiveMember(userId);
        conceptQueryService.getPublished(conceptId);
        aiUsageService.checkAvailable(user, AiLimitKind.SELF_EXPLANATION);
        SelfExplanation explanation =
                SelfExplanation.pending(userId, conceptId, user.getLevel(), text, now());
        mapper.insert(explanation);
        events.publishEvent(new SelfExplanationRequestedEvent(explanation.getId()));
        return new SelfExplanationAcceptedResponse(explanation.getId(), explanation.getStatus());
    }

    /** 본인 것만. 남의 것·지운 것·없는 것은 CONCEPT_006. */
    @Transactional(readOnly = true)
    public SelfExplanationResponse get(long userId, long id) {
        return SelfExplanationResponse.from(owned(userId, id));
    }

    /** 그 카드의 내 설명, 지운 것 빼고 최근 순 5개. 카드가 공개가 아니면 CONCEPT_404. */
    @Transactional(readOnly = true)
    public SelfExplanationListResponse list(long userId, long conceptId) {
        conceptQueryService.getPublished(conceptId);
        return new SelfExplanationListResponse(
                mapper.findByConcept(conceptId, userId, LIST_LIMIT).stream()
                        .map(SelfExplanationResponse::from)
                        .toList());
    }

    @Transactional
    public void delete(long userId, long id) {
        if (mapper.softDelete(id, userId, now()) == 0) {
            throw new BusinessException(ErrorCode.CONCEPT_006);
        }
    }

    /**
     * 회원 탈퇴 (WP-7b AC32): 내 말로 쓴 설명은 남에게 보이지 않는 개인 기록이라 지운 것까지 행을 모두 지운다. 탈퇴한 회원은 새로 요청하지 못하므로 하루
     * 한도에 남길 이유가 없다. 처리 중인 요청은 실행기가 행을 찾지 못해 그냥 끝난다.
     */
    @Transactional
    public void removeAllOf(long userId) {
        mapper.deleteAllOf(userId);
    }

    private SelfExplanation owned(long userId, long id) {
        return mapper.findOwned(id, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONCEPT_006));
    }

    /** 앞뒤 공백을 지운 뒤 30~1000자 (AC33). 어기면 COMMON_400(details.text). */
    private static String validText(String raw) {
        String text = raw == null ? "" : raw.strip();
        int length = text.codePointCount(0, text.length());
        if (length < MIN_CHARS) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("text", "설명은 " + MIN_CHARS + "자 이상 써 주세요."));
        }
        if (length > MAX_CHARS) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("text", "설명은 " + MAX_CHARS + "자까지 쓸 수 있어요."));
        }
        return text;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
