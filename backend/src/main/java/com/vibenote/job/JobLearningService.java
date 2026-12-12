package com.vibenote.job;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.job.domain.LearnedLink;
import com.vibenote.job.domain.StationRow;
import com.vibenote.job.dto.JobMapResponse;
import com.vibenote.job.dto.JobMapSummaryResponse;
import com.vibenote.job.dto.JobRecommendationResponse;
import com.vibenote.job.dto.JobRefResponse;
import com.vibenote.job.dto.JobStationResponse;
import com.vibenote.job.dto.JobStationStatus;
import com.vibenote.user.UserService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 직무 역량 지도(H2)·직무 추천(H4) (WP-8 AC5~AC8·AC12·AC13). 학습함·읽음은 L-1c 정의, 카드는 공개 카드만 센다. */
@Service
public class JobLearningService {

    private final JobRoles jobRoles;
    private final JobMapper jobMapper;
    private final UserService userService;

    public JobLearningService(JobRoles jobRoles, JobMapper jobMapper, UserService userService) {
        this.jobRoles = jobRoles;
        this.jobMapper = jobMapper;
        this.userService = userService;
    }

    /** {@code job}이 비어 있으면 희망 직무로 본다. 둘 다 없으면 빈 지도. {@code job}이 6종 밖이면 COMMON_400(details.job). */
    @Transactional(readOnly = true)
    public JobMapResponse getMap(long userId, String job) {
        JobRole requested = parseParam(job, "job");
        String desired = userService.getActiveMember(userId).getDesiredJob();
        JobRole role = requested != null ? requested : JobRole.parse(desired).orElse(null);
        if (role == null) {
            return JobMapResponse.empty();
        }
        JobDefinition def = jobRoles.get(role);
        List<JobStationResponse> stations =
                jobMapper.findStations(userId, def.subClass(), def.related()).stream()
                        .map(row -> station(def, row))
                        .sorted(
                                Comparator.comparingInt(JobStationResponse::level)
                                        .thenComparing(JobStationResponse::related)
                                        .thenComparing(JobStationResponse::code))
                        .toList();
        return new JobMapResponse(
                JobRefResponse.of(def), summary(stations), next(stations), stations);
    }

    /** 6개 직무 점수 = 학습함×2 + 읽음 + 내 코드 개념. 점수 내림차순, 같으면 고정 순서. 가장 높고 0보다 큰 하나만 추천. */
    @Transactional(readOnly = true)
    public List<JobRecommendationResponse> recommend(long userId) {
        userService.getActiveMember(userId);
        List<LearnedLink> learned = jobMapper.findLearnedLinks(userId);
        Map<JobRole, Set<Long>> code =
                JobScopes.conceptsByRole(
                        jobRoles.all(), jobMapper.findMyAnalysisConceptLinks(userId));
        List<JobRecommendationResponse> rows = new ArrayList<>();
        for (JobDefinition def : jobRoles.all()) {
            Set<Long> learnedIds = new HashSet<>();
            Set<Long> readIds = new HashSet<>();
            for (LearnedLink link : learned) {
                if (!def.covers(link.code(), link.subClass())) continue;
                if (link.learned()) learnedIds.add(link.conceptId());
                if (link.readOnly()) readIds.add(link.conceptId());
            }
            long codeCount = code.get(def.role()).size();
            long score = learnedIds.size() * 2L + readIds.size() + codeCount;
            rows.add(
                    new JobRecommendationResponse(
                            def.role(),
                            def.name(),
                            score,
                            learnedIds.size(),
                            readIds.size(),
                            codeCount,
                            false));
        }
        // List.sort는 안정 정렬이라 같은 점수는 고정 순서를 지킨다
        rows.sort(Comparator.comparingLong(JobRecommendationResponse::score).reversed());
        if (!rows.isEmpty() && rows.get(0).score() > 0) {
            JobRecommendationResponse top = rows.get(0);
            rows.set(
                    0,
                    new JobRecommendationResponse(
                            top.code(),
                            top.name(),
                            top.score(),
                            top.learnedCount(),
                            top.readCount(),
                            top.codeConceptCount(),
                            true));
        }
        return List.copyOf(rows);
    }

    /** 직무 파라미터. null·빈 값이면 null, 6종 밖이면 COMMON_400(details.{field}). */
    static JobRole parseParam(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return JobRole.parse(value)
                .orElseThrow(
                        () ->
                                new BusinessException(
                                        ErrorCode.COMMON_400, Map.of(field, JobRole.CODE_MESSAGE)));
    }

    private static JobStationResponse station(JobDefinition def, StationRow row) {
        int progress =
                row.conceptCount() == 0
                        ? 0
                        : (int) Math.round(row.learnedCount() * 100.0 / row.conceptCount());
        JobStationStatus status;
        if (row.conceptCount() == 0) {
            status = JobStationStatus.NO_CARDS;
        } else if (row.learnedCount() >= row.conceptCount()) {
            status = JobStationStatus.DONE;
        } else if (row.metCount() > 0) {
            status = JobStationStatus.IN_PROGRESS;
        } else {
            status = JobStationStatus.NOT_STARTED;
        }
        return new JobStationResponse(
                row.code(),
                row.name(),
                row.subClass(),
                row.level(),
                def.isRelated(row.code(), row.subClass()),
                row.conceptCount(),
                row.learnedCount(),
                row.readCount(),
                row.wrongNoteCount(),
                progress,
                status);
    }

    private static JobMapSummaryResponse summary(List<JobStationResponse> stations) {
        int done = 0, inProgress = 0, notStarted = 0, noCards = 0;
        for (JobStationResponse s : stations) {
            switch (s.status()) {
                case DONE -> done++;
                case IN_PROGRESS -> inProgress++;
                case NOT_STARTED -> notStarted++;
                case NO_CARDS -> noCards++;
            }
        }
        return new JobMapSummaryResponse(
                stations.size(), stations.size() - noCards, done, inProgress, notStarted, noCards);
    }

    private static String next(List<JobStationResponse> stations) {
        return stations.stream()
                .filter(s -> s.status() == JobStationStatus.IN_PROGRESS)
                .findFirst()
                .or(
                        () ->
                                stations.stream()
                                        .filter(s -> s.status() == JobStationStatus.NOT_STARTED)
                                        .findFirst())
                .map(JobStationResponse::code)
                .orElse(null);
    }
}
