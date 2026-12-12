package com.vibenote.learning;

import com.vibenote.learning.domain.ConceptLearningState;
import com.vibenote.learning.domain.ConceptLearningTime;
import com.vibenote.learning.domain.LearningCounts;
import com.vibenote.learning.dto.MyLearningResponse;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * "학습함" 정의 (L-1c 2절). 회원 U, 개념 C에 대해 지금 열 수 있는 퀴즈에 C의 문항이 있으면(퀴즈 필요) 푼 문항의 마지막 답이 모두 정답일 때, 없으면 복습을
 * 완료했거나 맞힌 기록이 있을 때 학습함이다. 퀴즈 필요인데 체크만 했으면 읽음이다. 호출자의 트랜잭션에 참여한다.
 */
@Service
public class LearningQueryService {

    private final LearningMapper mapper;

    public LearningQueryService(LearningMapper mapper) {
        this.mapper = mapper;
    }

    /** 요청한 개념 id마다 상태. 손대지 않은 개념은 모두 false(퀴즈 필요 아님, 학습함·읽음 아님)다. */
    @Transactional(readOnly = true)
    public Map<Long, ConceptLearningState> states(long userId, Collection<Long> conceptIds) {
        if (conceptIds.isEmpty()) {
            return Map.of();
        }
        Set<Long> ids = Set.copyOf(conceptIds);
        Map<Long, ConceptLearningState> found =
                mapper.findStates(userId, ids).stream()
                        .collect(
                                Collectors.toMap(
                                        ConceptLearningState::conceptId, Function.identity()));
        return ids.stream()
                .collect(
                        Collectors.toMap(
                                Function.identity(),
                                id ->
                                        found.getOrDefault(
                                                id,
                                                new ConceptLearningState(
                                                        id, false, false, false))));
    }

    /** 요청한 개념 id마다 학습함 시각·TODO 날짜 (WP-7 AC8). 기록이 없으면 {@link MyLearningResponse#NONE}. */
    @Transactional(readOnly = true)
    public Map<Long, MyLearningResponse> myLearning(long userId, Collection<Long> conceptIds) {
        if (conceptIds.isEmpty()) {
            return Map.of();
        }
        Set<Long> ids = Set.copyOf(conceptIds);
        Map<Long, MyLearningResponse> found =
                mapper.findLearningTimes(userId, ids).stream()
                        .collect(
                                Collectors.toMap(
                                        ConceptLearningTime::conceptId, MyLearningResponse::from));
        return ids.stream()
                .collect(
                        Collectors.toMap(
                                Function.identity(),
                                id -> found.getOrDefault(id, MyLearningResponse.NONE)));
    }

    /** 학습함인 개념 id (카드 상태 무관). */
    @Transactional(readOnly = true)
    public Set<Long> learnedConceptIds(long userId) {
        return new HashSet<>(mapper.findLearnedConceptIds(userId));
    }

    /** 공개 카드 중 학습함·읽음 수. */
    @Transactional(readOnly = true)
    public LearningCounts countPublished(long userId) {
        return mapper.countPublished(userId);
    }

    /** 그 개념들 중 퀴즈 필요인 것. */
    @Transactional(readOnly = true)
    public Set<Long> quizRequired(long userId, Collection<Long> conceptIds) {
        if (conceptIds.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(mapper.findQuizRequiredConceptIds(userId, Set.copyOf(conceptIds)));
    }
}
