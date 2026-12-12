package com.vibenote.job;

import com.vibenote.job.dto.TeamJobResponse;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 팀 프로젝트 직무 분포 (WP-8 AC14). 팀 서비스가 팀 합계 범위(HIDDEN 제외)를 정해 넘긴다. */
@Service
public class JobTeamService {

    private final JobRoles jobRoles;
    private final JobMapper jobMapper;

    public JobTeamService(JobRoles jobRoles, JobMapper jobMapper) {
        this.jobRoles = jobRoles;
        this.jobMapper = jobMapper;
    }

    /**
     * 6개 직무마다 희망 멤버 수와 코드 개념 수. 정렬은 코드 개념 내림차순, 같으면 고정 순서.
     *
     * @param desiredJobs 팀 합계에 드는 멤버들의 희망 직무 (null·모르는 값은 무시)
     * @param analysisIds 팀 합계에 드는 기준 분석 id
     */
    @Transactional(readOnly = true)
    public List<TeamJobResponse> distribution(
            Collection<String> desiredJobs, Collection<Long> analysisIds) {
        Map<JobRole, Integer> members = new EnumMap<>(JobRole.class);
        for (String job : desiredJobs) {
            JobRole.parse(job).ifPresent(r -> members.merge(r, 1, Integer::sum));
        }
        Map<JobRole, Set<Long>> concepts =
                JobScopes.conceptsByRole(
                        jobRoles.all(),
                        analysisIds.isEmpty()
                                ? List.of()
                                : jobMapper.findAnalysisConceptLinks(analysisIds));
        return jobRoles.all().stream()
                .map(
                        def ->
                                new TeamJobResponse(
                                        def.role(),
                                        def.name(),
                                        members.getOrDefault(def.role(), 0),
                                        concepts.get(def.role()).size()))
                .sorted(Comparator.comparingInt(TeamJobResponse::conceptCount).reversed())
                .toList();
    }
}
