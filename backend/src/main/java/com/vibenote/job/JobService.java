package com.vibenote.job;

import com.vibenote.job.domain.SubClassCount;
import com.vibenote.job.dto.JobResponse;
import com.vibenote.job.dto.JobSearchResponse;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 직무 목록 (WP-8 AC1·AC16). */
@Service
public class JobService {

    private final JobRoles jobRoles;
    private final JobMapper jobMapper;

    public JobService(JobRoles jobRoles, JobMapper jobMapper) {
        this.jobRoles = jobRoles;
        this.jobMapper = jobMapper;
    }

    @Transactional(readOnly = true)
    public List<JobResponse> list() {
        Map<String, Integer> units =
                jobMapper.countUnitsBySubClass().stream()
                        .collect(
                                Collectors.toMap(
                                        SubClassCount::subClass, SubClassCount::unitCount));
        return jobRoles.all().stream()
                .map(
                        def ->
                                new JobResponse(
                                        def.role(),
                                        def.name(),
                                        def.subClass(),
                                        def.description(),
                                        units.getOrDefault(def.subClass(), 0),
                                        def.related().size(),
                                        searchOf(def)))
                .toList();
    }

    JobSearchResponse searchOf(JobDefinition def) {
        return new JobSearchResponse(JobSearchResponse.PROVIDER, jobRoles.searchUrl(def));
    }
}
