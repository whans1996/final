package com.vibenote.job;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.concept.AnalysisConceptItem;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.job.domain.ConceptUnitLink;
import com.vibenote.job.dto.JobFocusConceptResponse;
import com.vibenote.job.dto.JobFocusFileResponse;
import com.vibenote.job.dto.JobFocusResponse;
import com.vibenote.job.dto.JobFocusUnitResponse;
import com.vibenote.job.dto.JobRefResponse;
import com.vibenote.job.dto.JobUnitRefResponse;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석의 직무별 강조 (WP-8 H3 AC9~AC11). 규칙 기반이고 LLM을 부르지 않는다: 분석 개념({@code GET /concepts}와 같은 범위) → 카드의
 * NCS 연결 → 직무 능력단위 M(J) 안인 것만 남긴다.
 */
@Service
public class AnalysisJobFocusService {

    private final JobRoles jobRoles;
    private final JobMapper jobMapper;
    private final AnalysisService analysisService;
    private final AnalysisConceptService analysisConceptService;
    private final UserService userService;

    public AnalysisJobFocusService(
            JobRoles jobRoles,
            JobMapper jobMapper,
            AnalysisService analysisService,
            AnalysisConceptService analysisConceptService,
            UserService userService) {
        this.jobRoles = jobRoles;
        this.jobMapper = jobMapper;
        this.analysisService = analysisService;
        this.analysisConceptService = analysisConceptService;
        this.userService = userService;
    }

    /**
     * {@code job}이 있으면 그 직무로, 없으면 보는 회원의 희망 직무로 본다. 둘 다 없으면(비회원 포함) 빈 응답. 볼 수 없는 분석이면 ANALYSIS_404,
     * {@code job}이 6종 밖이면 COMMON_400(details.job).
     */
    @Transactional(readOnly = true)
    public JobFocusResponse getFocus(AnalysisViewer viewer, long analysisId, String job) {
        JobRole role = JobLearningService.parseParam(job, "job");
        if (role == null && viewer.userId() != null) {
            role =
                    userService
                            .findById(viewer.userId())
                            .filter(User::isActive)
                            .flatMap(u -> JobRole.parse(u.getDesiredJob()))
                            .orElse(null);
        }
        if (role == null) {
            analysisService.checkViewable(viewer, analysisId);
            return JobFocusResponse.empty();
        }
        JobDefinition def = jobRoles.get(role);
        List<AnalysisConceptItem> items =
                analysisConceptService.getConcepts(viewer, analysisId).items();
        if (items.isEmpty()) {
            return new JobFocusResponse(JobRefResponse.of(def), List.of(), List.of(), List.of());
        }
        Map<Long, List<ConceptUnitLink>> unitsByConcept = new HashMap<>();
        for (ConceptUnitLink link :
                jobMapper.findConceptLinks(
                        items.stream().map(i -> i.concept().id()).distinct().toList())) {
            if (def.covers(link.code(), link.subClass())) {
                unitsByConcept.computeIfAbsent(link.conceptId(), k -> new ArrayList<>()).add(link);
            }
        }

        List<JobFocusConceptResponse> concepts = new ArrayList<>();
        Map<Long, String> filePaths = new HashMap<>();
        Map<Long, Set<Long>> conceptsByFile = new HashMap<>();
        Map<String, String> unitNames = new HashMap<>();
        Map<String, Set<Long>> conceptsByUnit = new HashMap<>();
        for (AnalysisConceptItem item : items) {
            long conceptId = item.concept().id();
            List<ConceptUnitLink> links = unitsByConcept.get(conceptId);
            if (links == null) continue;
            concepts.add(
                    new JobFocusConceptResponse(
                            conceptId,
                            item.concept().name(),
                            item.fileId(),
                            item.filePath(),
                            item.lineHint(),
                            links.stream()
                                    .sorted(Comparator.comparing(ConceptUnitLink::code))
                                    .map(l -> new JobUnitRefResponse(l.code(), l.name()))
                                    .toList()));
            if (item.fileId() != null) {
                filePaths.put(item.fileId(), item.filePath());
                conceptsByFile.computeIfAbsent(item.fileId(), k -> new HashSet<>()).add(conceptId);
            }
            for (ConceptUnitLink l : links) {
                unitNames.put(l.code(), l.name());
                conceptsByUnit.computeIfAbsent(l.code(), k -> new HashSet<>()).add(conceptId);
            }
        }
        concepts.sort(
                Comparator.comparing(
                                JobFocusConceptResponse::filePath,
                                Comparator.nullsLast(Comparator.<String>naturalOrder()))
                        .thenComparing(JobFocusConceptResponse::name)
                        .thenComparingLong(JobFocusConceptResponse::conceptId));
        List<JobFocusFileResponse> files =
                conceptsByFile.entrySet().stream()
                        .map(
                                e ->
                                        new JobFocusFileResponse(
                                                e.getKey(),
                                                filePaths.get(e.getKey()),
                                                e.getValue().size()))
                        .sorted(
                                Comparator.comparingInt(JobFocusFileResponse::conceptCount)
                                        .reversed()
                                        .thenComparing(
                                                JobFocusFileResponse::path,
                                                Comparator.nullsLast(
                                                        Comparator.<String>naturalOrder())))
                        .toList();
        Map<String, Integer> unitCounts = new LinkedHashMap<>();
        conceptsByUnit.forEach((code, ids) -> unitCounts.put(code, ids.size()));
        List<JobFocusUnitResponse> units =
                unitCounts.entrySet().stream()
                        .map(
                                e ->
                                        new JobFocusUnitResponse(
                                                e.getKey(),
                                                unitNames.get(e.getKey()),
                                                e.getValue()))
                        .sorted(
                                Comparator.comparingInt(JobFocusUnitResponse::conceptCount)
                                        .reversed()
                                        .thenComparing(JobFocusUnitResponse::code))
                        .toList();
        return new JobFocusResponse(JobRefResponse.of(def), units, files, concepts);
    }
}
