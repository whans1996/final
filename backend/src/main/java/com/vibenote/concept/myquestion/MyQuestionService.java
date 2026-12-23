package com.vibenote.concept.myquestion;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.dto.MyQuestionItem;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 내 문항 (WP-7 AC13, I5). 공개 카드마다 회원이 직접 만드는 OX·4지선다 문항이고 본인만 본다. 오늘 복습에서 풀어 보지만 풀이는 저장하지 않는다. */
@Service
public class MyQuestionService {

    /** 카드마다 만들 수 있는 내 문항 수 */
    static final int LIMIT_PER_CONCEPT = 20;

    static final int QUESTION_MIN = 5;

    private final MyQuestionMapper mapper;
    private final ConceptQueryService conceptQueryService;

    public MyQuestionService(MyQuestionMapper mapper, ConceptQueryService conceptQueryService) {
        this.mapper = mapper;
        this.conceptQueryService = conceptQueryService;
    }

    /** 그 카드의 내 문항 (만든 순). 공개 카드가 아니면 CONCEPT_404. */
    @Transactional(readOnly = true)
    public MyQuestionListResponse list(long userId, long conceptId) {
        conceptQueryService.getPublished(conceptId);
        return new MyQuestionListResponse(mapper.findByConcept(userId, conceptId));
    }

    /**
     * 만든다.
     *
     * @throws BusinessException CONCEPT_404 공개 카드가 아님, COMMON_400 유형·선지·정답·질문 길이, CONCEPT_005 카드마다
     *     상한
     */
    @Transactional
    public MyQuestionItem create(long userId, long conceptId, MyQuestionRequest request) {
        conceptQueryService.getPublished(conceptId);
        MyQuestionRequest q = normalized(request);
        mapper.lockUser(userId);
        if (mapper.countByConcept(userId, conceptId) >= LIMIT_PER_CONCEPT) {
            throw new BusinessException(ErrorCode.CONCEPT_005);
        }
        mapper.insert(userId, conceptId, q);
        return mapper.findOwned(userId, conceptId, mapper.lastInsertId()).orElseThrow();
    }

    /**
     * 고친다.
     *
     * @throws BusinessException QUIZ_404 내 문항이 아님(남의 것·다른 카드), COMMON_400 형식
     */
    @Transactional
    public MyQuestionItem update(
            long userId, long conceptId, long questionId, MyQuestionRequest request) {
        MyQuestionRequest q = normalized(request);
        owned(userId, conceptId, questionId);
        mapper.update(userId, questionId, q);
        return owned(userId, conceptId, questionId);
    }

    /** 지운다. 내 문항이 아니면 QUIZ_404. */
    @Transactional
    public void delete(long userId, long conceptId, long questionId) {
        if (mapper.delete(userId, conceptId, questionId) == 0) {
            throw new BusinessException(ErrorCode.QUIZ_404);
        }
    }

    /** 탈퇴 (AC13 "탈퇴하면 지운다"): 회원 행은 soft delete라 FK CASCADE 대신 직접 지운다. 호출자의 트랜잭션에 참여한다. */
    @Transactional
    public void removeAllOf(long userId) {
        mapper.deleteAllOf(userId);
    }

    /** 오늘 복습: 카드 id마다 내 문항 (없으면 빈 목록). */
    @Transactional(readOnly = true)
    public Map<Long, List<MyQuestionItem>> findByConcepts(
            long userId, Collection<Long> conceptIds) {
        if (conceptIds.isEmpty()) {
            return Map.of();
        }
        return mapper.findByConcepts(userId, conceptIds).stream()
                .collect(
                        Collectors.groupingBy(
                                MyQuestionMapper.Row::conceptId,
                                LinkedHashMap::new,
                                Collectors.mapping(
                                        MyQuestionMapper.Row::toItem, Collectors.toList())));
    }

    private MyQuestionItem owned(long userId, long conceptId, long questionId) {
        return mapper.findOwned(userId, conceptId, questionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUIZ_404));
    }

    /** 앞뒤 공백을 지우고 유형별 선지 수·정답 위치·질문 길이를 본다. 어기면 COMMON_400(details). */
    static MyQuestionRequest normalized(MyQuestionRequest request) {
        String question = request.question().strip();
        List<String> choices = request.choices().stream().map(String::strip).toList();
        String explanation =
                request.explanation() == null || request.explanation().isBlank()
                        ? null
                        : request.explanation().strip();
        Map<String, String> details = new LinkedHashMap<>();
        if (question.length() < QUESTION_MIN) {
            details.put("question", "질문은 5자 이상 써 주세요.");
        }
        int expected = request.type().choiceCount();
        if (choices.size() != expected) {
            details.put(
                    "choices",
                    request.type() == MyQuestionType.OX
                            ? "OX 문항은 선지가 2개입니다."
                            : "4지선다 문항은 선지가 4개입니다.");
        } else if (request.answerIndex() < 0 || request.answerIndex() >= expected) {
            details.put("answerIndex", "정답은 선지 중에서 골라 주세요.");
        }
        if (!details.isEmpty()) {
            throw new BusinessException(ErrorCode.COMMON_400, details);
        }
        return new MyQuestionRequest(
                request.type(), question, choices, request.answerIndex(), explanation);
    }
}
