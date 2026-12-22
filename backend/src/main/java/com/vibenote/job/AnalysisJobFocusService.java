package com.vibenote.job;

import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.concept.AnalysisConceptItem;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.flow.unit.FlowUnitService;
import com.vibenote.analysis.flow.unit.FlowUnitStep;
import com.vibenote.analysis.flow.unit.dto.FlowUnitListResponse;
import com.vibenote.job.career.CareerReadinessService;
import com.vibenote.job.career.dto.CareerKeywordResponse;
import com.vibenote.job.career.dto.PostingMatchResponse;
import com.vibenote.job.domain.ConceptUnitLink;
import com.vibenote.job.dto.JobFocusConceptResponse;
import com.vibenote.job.dto.JobFocusFileResponse;
import com.vibenote.job.dto.JobFocusResponse;
import com.vibenote.job.dto.JobFocusSkillResponse;
import com.vibenote.job.dto.JobFocusUnitResponse;
import com.vibenote.job.dto.JobRefResponse;
import com.vibenote.job.dto.JobUnitRefResponse;
import com.vibenote.learning.LearningQueryService;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석의 직무별 강조 (WP-8 H3 AC9~AC11). 규칙 기반이고 LLM을 부르지 않는다: 분석 개념({@code GET /concepts}와 같은 범위) → 카드의
 * NCS 연결 → 직무 능력단위 M(J) 안인 것만 남긴다.
 *
 * <p>FR-1f AC70: 보는 회원의 목표 공고가 원하는 스킬(공고 키워드 → 대표 카드, UX-7 AC83)마다 이 분석의 코드 근거와 내 이해도를 붙이고, 빈칸이면
 * 카드와 흐름 단원을 추천한다. 공고·이해도는 모두 보는 회원 것이라 남의 공개 분석에서도 주인의 진행이 섞이지 않는다.
 */
@Service
public class AnalysisJobFocusService {

    private final JobRoles jobRoles;
    private final JobMapper jobMapper;
    private final AnalysisConceptService analysisConceptService;
    private final UserService userService;
    private final CareerReadinessService careerReadinessService;
    private final LearningQueryService learningQueryService;
    private final FlowUnitService flowUnitService;

    /** 빈칸 스킬 하나에 추천할 흐름 단원 수. */
    static final int MAX_SKILL_UNITS = 3;

    public AnalysisJobFocusService(
            JobRoles jobRoles,
            JobMapper jobMapper,
            AnalysisConceptService analysisConceptService,
            UserService userService,
            CareerReadinessService careerReadinessService,
            LearningQueryService learningQueryService,
            FlowUnitService flowUnitService) {
        this.jobRoles = jobRoles;
        this.jobMapper = jobMapper;
        this.analysisConceptService = analysisConceptService;
        this.userService = userService;
        this.careerReadinessService = careerReadinessService;
        this.learningQueryService = learningQueryService;
        this.flowUnitService = flowUnitService;
    }

    /**
     * {@code job}이 있으면 그 직무로, 없으면 보는 회원의 희망 직무로 본다. 둘 다 없으면(비회원 포함) 직무 강조는 빈 목록. 볼 수 없는 분석이면
     * ANALYSIS_404, {@code job}이 6종 밖이면 COMMON_400(details.job). 공고 스킬 대조(skills)는 직무와 따로 채운다.
     */
    @Transactional(readOnly = true)
    public JobFocusResponse getFocus(AnalysisViewer viewer, long analysisId, String job) {
        JobRole role = JobLearningService.parseParam(job, "job");
        Optional<User> me =
                viewer.userId() == null
                        ? Optional.empty()
                        : userService.findById(viewer.userId()).filter(User::isActive);
        if (role == null) {
            role = me.flatMap(u -> JobRole.parse(u.getDesiredJob())).orElse(null);
        }
        // 볼 수 없는 분석이면 여기서 ANALYSIS_404 (공고 유무를 드러내기 전에)
        List<AnalysisConceptItem> items =
                analysisConceptService.getConcepts(viewer, analysisId).items();
        PostingMatchResponse posting =
                me.map(u -> careerReadinessService.get(u.getId()).posting()).orElse(null);
        boolean hasPosting = posting != null && posting.hasPosting();
        List<JobFocusSkillResponse> skills =
                posting == null || posting.keywords().isEmpty()
                        ? List.of()
                        : skills(viewer, analysisId, posting.keywords(), items);
        if (role == null) {
            return new JobFocusResponse(null, List.of(), List.of(), List.of(), hasPosting, skills);
        }
        JobDefinition def = jobRoles.get(role);
        if (items.isEmpty()) {
            return new JobFocusResponse(
                    JobRefResponse.of(def), List.of(), List.of(), List.of(), hasPosting, skills);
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
        return new JobFocusResponse(
                JobRefResponse.of(def), units, files, concepts, hasPosting, skills);
    }

    /** 근거 파일을 지나는 흐름 단원 하나와 보는 회원의 설명 통과 여부. */
    private record UnitFiles(long id, String title, boolean explained, Set<Long> fileIds) {}

    private List<JobFocusSkillResponse> skills(
            AnalysisViewer viewer,
            long analysisId,
            List<CareerKeywordResponse> keywords,
            List<AnalysisConceptItem> items) {
        Map<Long, List<JobFocusSkillResponse.Evidence>> evidenceByConcept = new HashMap<>();
        for (AnalysisConceptItem item : items) {
            if (item.fileId() == null) continue;
            evidenceByConcept
                    .computeIfAbsent(item.concept().id(), k -> new ArrayList<>())
                    .add(
                            new JobFocusSkillResponse.Evidence(
                                    item.fileId(),
                                    item.filePath(),
                                    item.startLine(),
                                    item.endLine()));
        }
        boolean anyEvidence =
                keywords.stream().anyMatch(k -> evidenceByConcept.containsKey(k.conceptId()));
        // 근거가 하나도 없으면 흐름 단원을 읽을 일이 없다
        List<UnitFiles> units = anyEvidence ? unitFiles(viewer, analysisId) : List.of();
        Set<Long> learned = learningQueryService.learnedConceptIds(viewer.userId());

        List<JobFocusSkillResponse> skills = new ArrayList<>();
        for (CareerKeywordResponse k : keywords) {
            List<JobFocusSkillResponse.Evidence> evidence =
                    evidenceByConcept.getOrDefault(k.conceptId(), List.of());
            Set<Long> fileIds =
                    evidence.stream()
                            .map(JobFocusSkillResponse.Evidence::fileId)
                            .collect(Collectors.toSet());
            List<UnitFiles> touching =
                    units.stream()
                            .filter(u -> u.fileIds().stream().anyMatch(fileIds::contains))
                            .toList();
            boolean explained = touching.stream().anyMatch(UnitFiles::explained);
            boolean isLearned = learned.contains(k.conceptId());
            boolean understood = explained || isLearned;
            boolean gap = evidence.isEmpty() || !understood;
            skills.add(
                    new JobFocusSkillResponse(
                            k.keyword(),
                            k.conceptId(),
                            k.name(),
                            List.copyOf(evidence),
                            understood,
                            explained,
                            isLearned,
                            gap,
                            gap
                                    ? List.of(
                                            new JobFocusSkillResponse.Card(k.conceptId(), k.name()))
                                    : List.of(),
                            gap
                                    ? touching.stream()
                                            .filter(u -> !u.explained())
                                            .limit(MAX_SKILL_UNITS)
                                            .map(
                                                    u ->
                                                            new JobFocusSkillResponse.FlowUnit(
                                                                    u.id(), u.title()))
                                            .toList()
                                    : List.of()));
        }
        return skills;
    }

    /** 다 만든 흐름 단원(번호순)마다 단계가 지나는 파일과 보는 회원의 설명 통과 여부. */
    private List<UnitFiles> unitFiles(AnalysisViewer viewer, long analysisId) {
        List<UnitFiles> out = new ArrayList<>();
        for (FlowUnitListResponse.Unit unit : flowUnitService.list(viewer, analysisId).units()) {
            if (!"DONE".equals(unit.status())) continue;
            Set<Long> fileIds =
                    flowUnitService.detail(viewer, analysisId, unit.id()).steps().stream()
                            .map(FlowUnitStep::fileId)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toSet());
            out.add(new UnitFiles(unit.id(), unit.title(), unit.progress().explained(), fileIds));
        }
        return out;
    }
}
