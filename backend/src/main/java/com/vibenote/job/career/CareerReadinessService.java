package com.vibenote.job.career;

import com.vibenote.job.career.dto.CareerCardResponse;
import com.vibenote.job.career.dto.CareerCardStatus;
import com.vibenote.job.career.dto.CareerKeywordResponse;
import com.vibenote.job.career.dto.CareerReadinessResponse;
import com.vibenote.job.career.dto.CareerTrackResponse;
import com.vibenote.job.career.dto.PostingMatchResponse;
import com.vibenote.learning.LearningQueryService;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 목표 직무 준비도 (UX-7 AC83·AC86). 공고 키워드는 {@link PostingKeywords}가 카드 이름·별칭 사전으로 뽑고(AI 없음), 직무 트랙은
 * {@link CareerJobRole#trackKeys}의 개념 카드 트랙이다. 카드 상태는 내 코드에 있음(삭제하지 않은 내 완료 분석에 숨기지 않은 개념 근거) →
 * 공부함(학습함 또는 읽음) → 아직 순으로 정한다.
 */
@Service
public class CareerReadinessService {

    private final CareerGoalService careerGoalService;
    private final CareerGoalMapper mapper;
    private final UserService userService;
    private final LearningQueryService learningQueryService;

    public CareerReadinessService(
            CareerGoalService careerGoalService,
            CareerGoalMapper mapper,
            UserService userService,
            LearningQueryService learningQueryService) {
        this.careerGoalService = careerGoalService;
        this.mapper = mapper;
        this.userService = userService;
        this.learningQueryService = learningQueryService;
    }

    /**
     * 목표 공고에서 찾은 키워드만 돌려준다 (FR-1f AC70). 트랙·근거·읽음 상태를 계산하지 않아 지도 방을 열 때마다 불러도 가볍다. 목표나 공고 글이 없으면 비어
     * 있다.
     */
    @Transactional(readOnly = true)
    public Optional<List<PostingKeyword>> postingKeywords(long userId) {
        Optional<CareerGoal> found = careerGoalService.find(userId);
        if (found.isEmpty() || found.get().postingText() == null) {
            return Optional.empty();
        }
        Map<String, Long> published = new LinkedHashMap<>();
        for (ConceptNameRow row : mapper.findPublishedConceptNames()) {
            published.put(row.name(), row.id());
        }
        return Optional.of(
                PostingKeywords.extract(found.get().postingText(), published).stream()
                        .map(m -> new PostingKeyword(m.keyword(), m.conceptId(), m.name()))
                        .toList());
    }

    @Transactional(readOnly = true)
    public CareerReadinessResponse get(long userId) {
        User me = userService.getActiveMember(userId);
        Optional<CareerGoal> found = careerGoalService.find(userId);
        if (found.isEmpty()) {
            return new CareerReadinessResponse(
                    false,
                    null,
                    null,
                    null,
                    me.getTargetDate(),
                    new PostingMatchResponse(false, 0, 0, 0, List.of(), List.of()),
                    List.of());
        }
        CareerGoal goal = found.get();
        CareerJobRole role = CareerJobRole.parse(goal.jobRole()).orElse(CareerJobRole.UNDECIDED);

        Map<String, Long> published = new LinkedHashMap<>();
        for (ConceptNameRow row : mapper.findPublishedConceptNames()) {
            published.put(row.name(), row.id());
        }
        List<PostingKeywords.Match> matches =
                PostingKeywords.extract(goal.postingText(), published);
        List<TrackCardRow> trackRows = mapper.findTrackCards(role.trackKeys());

        Set<Long> ids = new LinkedHashSet<>();
        matches.forEach(m -> ids.add(m.conceptId()));
        trackRows.forEach(r -> ids.add(r.conceptId()));
        Set<Long> proven = new HashSet<>();
        Set<Long> studied = new HashSet<>();
        if (!ids.isEmpty()) {
            proven.addAll(mapper.findProvenConceptIds(userId, ids));
            studied.addAll(mapper.findReadConceptIds(userId, ids));
            studied.addAll(learningQueryService.learnedConceptIds(userId));
        }

        List<CareerKeywordResponse> keywords =
                matches.stream()
                        .map(
                                m ->
                                        new CareerKeywordResponse(
                                                m.keyword(),
                                                m.conceptId(),
                                                m.name(),
                                                status(m.conceptId(), proven, studied)))
                        .toList();
        int provenKeywords =
                count(
                        keywords.stream().map(CareerKeywordResponse::status).toList(),
                        CareerCardStatus.PROVEN);
        int studiedKeywords =
                count(
                        keywords.stream().map(CareerKeywordResponse::status).toList(),
                        CareerCardStatus.STUDIED);
        PostingMatchResponse posting =
                new PostingMatchResponse(
                        goal.postingText() != null,
                        keywords.size(),
                        provenKeywords + studiedKeywords,
                        provenKeywords,
                        keywords,
                        PostingKeywords.uncovered(goal.postingText(), published));

        return new CareerReadinessResponse(
                true,
                role.name(),
                role.label(),
                goal.company(),
                me.getTargetDate(),
                posting,
                tracks(role, trackRows, proven, studied));
    }

    private static List<CareerTrackResponse> tracks(
            CareerJobRole role, List<TrackCardRow> rows, Set<Long> proven, Set<Long> studied) {
        List<CareerTrackResponse> tracks = new ArrayList<>();
        for (String key : role.trackKeys()) {
            List<TrackCardRow> mine = rows.stream().filter(r -> r.trackKey().equals(key)).toList();
            if (mine.isEmpty()) {
                continue;
            }
            List<CareerCardResponse> cards =
                    mine.stream()
                            .map(
                                    r ->
                                            new CareerCardResponse(
                                                    r.conceptId(),
                                                    r.name(),
                                                    status(r.conceptId(), proven, studied)))
                            .toList();
            List<CareerCardStatus> statuses =
                    cards.stream().map(CareerCardResponse::status).toList();
            tracks.add(
                    new CareerTrackResponse(
                            key,
                            mine.get(0).trackName(),
                            cards.size(),
                            count(statuses, CareerCardStatus.PROVEN),
                            count(statuses, CareerCardStatus.STUDIED),
                            cards));
        }
        return tracks;
    }

    private static CareerCardStatus status(long conceptId, Set<Long> proven, Set<Long> studied) {
        if (proven.contains(conceptId)) {
            return CareerCardStatus.PROVEN;
        }
        return studied.contains(conceptId) ? CareerCardStatus.STUDIED : CareerCardStatus.TODO;
    }

    private static int count(List<CareerCardStatus> statuses, CareerCardStatus target) {
        return (int) statuses.stream().filter(s -> s == target).count();
    }
}
